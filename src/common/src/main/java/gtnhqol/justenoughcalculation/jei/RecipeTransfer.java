package gtnhqol.justenoughcalculation.jei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.structure.CostList;
import gtnhqol.justenoughcalculation.data.structure.MainCostListService;
import gtnhqol.justenoughcalculation.data.structure.Recipe;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.guis.GuiRecipe;
import gtnhqol.justenoughcalculation.utils.Utilities;
import gtnhqol.justenoughcalculation.utils.wrappers.Trio;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
//#if >=26.1.2
import mezz.jei.api.recipe.types.IRecipeType;
//#else
import mezz.jei.api.recipe.RecipeType;
//#endif

/**
 * The viewer's "+" button on a calculator screen: GTNH's JecaOverlayHandler, with the recipe read from the viewer's
 * slots.
 */
final class RecipeTransfer<R> implements IRecipeTransferHandler<JecaGui.ContainerTransfer, R> {

    //#if >=26.1.2
    private final IRecipeType<R> type;

    private RecipeTransfer(IRecipeType<R> type) {
        this.type = type;
    }

    static <R> void register(IRecipeTransferRegistration registration, IRecipeType<R> type) {
        registration.addRecipeTransferHandler(new RecipeTransfer<>(type), type);
    }

    @Override
    public IRecipeType<R> getRecipeType() {
        return type;
    }
    //#else
    private final RecipeType<R> type;

    private RecipeTransfer(RecipeType<R> type) {
        this.type = type;
    }

    static <R> void register(IRecipeTransferRegistration registration, RecipeType<R> type) {
        registration.addRecipeTransferHandler(new RecipeTransfer<>(type), type);
    }

    @Override
    public RecipeType<R> getRecipeType() {
        return type;
    }
    //#endif

    @Override
    public Class<? extends JecaGui.ContainerTransfer> getContainerClass() {
        return JecaGui.ContainerTransfer.class;
    }

    @Override
    public Optional<MenuType<JecaGui.ContainerTransfer>> getMenuType() {
        return Optional.empty();
    }

    @Override
    public IRecipeTransferError transferRecipe(JecaGui.ContainerTransfer container, R recipe, IRecipeSlotsView slots,
            Player player, boolean maxTransfer, boolean doTransfer) {
        if (doTransfer) send(container, () -> convert(recipe, slots), recipe.getClass());
        return null;
    }

    /** Puts a converted recipe into the editor, opening it first when another calculator screen is up. */
    static void send(JecaGui.ContainerTransfer container,
            Supplier<EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>>> converted, Class<?> context) {
        try {
            JecaGui gui = container.getGui();
            if (gui.root instanceof GuiRecipe root) {
                root.transfer(converted.get(), context);
            } else {
                GuiRecipe next = new GuiRecipe();
                next.transfer(converted.get(), context);
                // on the next tick: the viewer first closes its own screen back to the calculator
                JecaGui.displayGui(true, true, true, next);
            }
        } catch (RuntimeException e) {
            Utilities.addChatMessage(Utilities.ChatMessage.RECIPE_TRANSFER_ERROR);
            JustEnoughCalculation.LOGGER.error("Exception when handling recipe: {}", context.getName(), e);
        }
    }

    private EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> convert(R recipe, IRecipeSlotsView slots) {
        JeiViewer viewer = JecaJeiPlugin.viewer();
        Class<?> context = recipe.getClass();
        // item disamb raw
        EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> merged = new EnumMap<>(Recipe.IO.class);
        for (IRecipeSlotView slot : slots.getSlotViews(RecipeIngredientRole.INPUT))
            merge(merged, labels(viewer, slot), context, Recipe.IO.INPUT);
        for (IRecipeSlotView slot : slots.getSlotViews(RecipeIngredientRole.OUTPUT))
            merge(merged, labels(viewer, slot), context, Recipe.IO.OUTPUT);
        catalyst(viewer).ifPresent(i -> merge(merged, Collections.singletonList(viewer.label(i)), context,
                Recipe.IO.CATALYST));
        return merged;
    }

    /** The machine the viewer lists first for the category. */
    private Optional<ITypedIngredient<?>> catalyst(JeiViewer viewer) {
        //#if >=26.1.2
        return viewer.runtime.getRecipeManager().createCraftingStationLookup(type).get().findFirst();
        //#else
        return viewer.runtime.getRecipeManager().createRecipeCatalystLookup(type).get().findFirst();
        //#endif
    }

    private static List<ILabel> labels(JeiViewer viewer, IRecipeSlotView slot) {
        return slot.getAllIngredients()
                .map(viewer::label)
                .collect(Collectors.toList());
    }

    static void merge(EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> dst, List<ILabel> list,
            Class<?> context, Recipe.IO type) {
        if (list.isEmpty()) return;
        ILabel rep = list.get(0)
                .copy();
        if (type == Recipe.IO.INPUT && list.size() != 1) rep = ILabel.CONVERTER.first(list, context);
        ILabel fin = rep;

        dst.computeIfAbsent(type, i -> new ArrayList<>())
                .stream()
                .filter(p -> {
                    CostList cl = MainCostListService.INSTANCE.newNegatedCostList(list);
                    if (p.three.equals(cl)) {
                        ILabel.MERGER.merge(p.one, fin)
                                .ifPresent(i -> p.one = i);
                        p.two = MainCostListService.INSTANCE.strictMergeCostList(p.two, cl);
                        return true;
                    } else return false;
                })
                .findAny()
                .orElseGet(() -> {
                    Trio<ILabel, CostList, CostList> ret = new Trio<>(
                            fin,
                            MainCostListService.INSTANCE.newNegatedCostList(list),
                            MainCostListService.INSTANCE.newNegatedCostList(list));
                    dst.get(type)
                            .add(ret);
                    return ret;
                });
    }
}
