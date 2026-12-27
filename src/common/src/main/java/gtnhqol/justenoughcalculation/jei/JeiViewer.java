package gtnhqol.justenoughcalculation.jei;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.label.labels.LPlaceholder;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.FluidRef;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.mc.Platform;
import net.minecraft.client.gui.screens.Screen;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.IIngredientTypeWithSubtypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiKeyMappings;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** GTNH's NEIPlugin over JEI's runtime. */
final class JeiViewer implements JecaGui.Viewer {

    private static final List<String> RECIPE_KEYS =
            Arrays.asList("key.jei.showRecipe", "key.jei.showRecipe2", "key.notenoughitems.recipe");
    private static final List<String> USAGE_KEYS =
            Arrays.asList("key.jei.showUses", "key.jei.showUses2", "key.notenoughitems.usage");
    private static final List<String> NEI_RECIPE_KEY = Arrays.asList("key.notenoughitems.recipe");
    private static final List<String> NEI_USAGE_KEY = Arrays.asList("key.notenoughitems.usage");

    final IJeiRuntime runtime;

    JeiViewer(IJeiRuntime runtime) {
        this.runtime = runtime;
    }

    @SuppressWarnings("unchecked")
    private IPlatformFluidHelper<Object> fluids() {
        return (IPlatformFluidHelper<Object>) runtime.getJeiHelpers().getPlatformFluidHelper();
    }

    /** An ingredient as a label: an item, a fluid in mB, else a placeholder with its name. */
    ILabel label(ITypedIngredient<?> ingredient) {
        Optional<ItemStack> item = ingredient.getItemStack();
        if (item.isPresent()) return ILabel.Converter.from(item.get());
        return other(ingredient.getType(), ingredient.getIngredient());
    }

    @SuppressWarnings("unchecked")
    private <T> ILabel other(IIngredientType<T> type, Object value) {
        T ingredient = (T) value;
        IIngredientHelper<T> helper = runtime.getIngredientManager().getIngredientHelper(type);
        IIngredientTypeWithSubtypes<Fluid, Object> fluid = fluids().getFluidIngredientType();
        if (type == (Object) fluid) {
            long amount = helper.getAmount(ingredient) * 1000 / fluids().bucketVolume();
            return ILabel.Converter.from(new FluidRef(fluid.getBase(value), amount, Platform.instance.fluidData(value)));
        }
        return new LPlaceholder(helper.getDisplayName(ingredient), Math.max(1, helper.getAmount(ingredient)));
    }

    @Override
    public ILabel labelUnderMouse() {
        Optional<ITypedIngredient<?>> over = runtime.getIngredientListOverlay().getIngredientUnderMouse();
        if (!over.isPresent()) over = runtime.getBookmarkOverlay().getIngredientUnderMouse();
        return over.map(this::label).orElse(ILabel.EMPTY);
    }

    private Object fluidIngredient(FluidRef fluid) {
        //#if 1.20.1
        return fluids().create(fluid.fluid(), fluids().bucketVolume(), Mc.fluidTag(fluid.data()));
        //#else
        return fluids().create(fluid.fluid().builtInRegistryHolder(), fluids().bucketVolume(),
                Mc.fluidPatch(fluid.data()));
        //#endif
    }

    @Override
    public boolean show(Object representation, boolean usage) {
        RecipeIngredientRole role = usage ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT;
        if (representation instanceof ItemStack stack && !stack.isEmpty()) {
            runtime.getRecipesGui()
                    .show(runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack));
            return true;
        }
        if (representation instanceof FluidRef fluid) {
            IIngredientType<Object> type = fluids().getFluidIngredientType();
            runtime.getRecipesGui()
                    .show(runtime.getJeiHelpers().getFocusFactory().createFocus(role, type, fluidIngredient(fluid)));
            return true;
        }
        return false;
    }

    Optional<? extends IClickableIngredient<?>> clickable(IClickableIngredientFactory factory, JecaGui gui, double x,
            double y) {
        ILabel label = gui.labelAt(x, y);
        Object representation = label == null ? null : label.getRepresentation();
        Rect2i area = new Rect2i((int) x, (int) y, 1, 1);
        if (representation instanceof ItemStack stack && !stack.isEmpty()) {
            return factory.createBuilder(VanillaTypes.ITEM_STACK, stack).buildWithArea(area);
        }
        if (representation instanceof FluidRef fluid) {
            IIngredientType<Object> type = fluids().getFluidIngredientType();
            return factory.createBuilder(type, fluidIngredient(fluid)).buildWithArea(area);
        }
        return Optional.empty();
    }

    @Override
    public boolean onLabelKey(InputConstants.Key key, boolean shift, Object representation) {
        IJeiKeyMappings keys = runtime.getKeyMappings();
        // as GTNH: the use key, or Shift with the recipe key, shows uses. Viewers refuse their keys while Shift is
        // held, so then the bindings themselves are compared. NEI Rewrite's JEI API has no bindings of its own, so its
        // keys are compared too.
        if (keys.getShowUses().isActiveAndMatches(key) || bound(NEI_USAGE_KEY, key)
                || shift && (bound(USAGE_KEYS, key) || bound(RECIPE_KEYS, key)))
            return show(representation, true);
        if (keys.getShowRecipe().isActiveAndMatches(key) || bound(NEI_RECIPE_KEY, key)) return show(representation, shift);
        return false;
    }

    private static boolean bound(List<String> names, InputConstants.Key key) {
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            //#if >=26.4
            // NeoForge 26.4 saves a modifier with the key's name, as "key.keyboard.r:CONTROL"
            if (names.contains(mapping.getName()) && key.equals(InputConstants.getKey(mapping.saveString().split(":")[0])))
            //#else
            if (names.contains(mapping.getName()) && key.equals(InputConstants.getKey(mapping.saveString())))
            //#endif
                return true;
        }
        return false;
    }

    @Override
    public boolean covers(Screen screen) {
        if (!Platform.instance.isLoaded("notenoughitems")) return false;
        // NEI Rewrite's recipes are a window over the screen (JEI's are a screen of their own), its crafting tree another
        return runtime.getRecipesGui().getParentScreen().filter(under -> under == screen).isPresent() || NeiSupport.treeOpen();
    }

    @Override
    public boolean windowOpen() {
        return Platform.instance.isLoaded("notenoughitems") && NeiSupport.windowOpen();
    }

    @Override
    public boolean isTyping() {
        return runtime.getIngredientListOverlay().hasKeyboardFocus();
    }
}
