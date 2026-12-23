package gtnhqol.justenoughcalculation.jei;

import java.util.ArrayList;
import java.util.List;

import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.guis.GuiLabel;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.renderer.Rect2i;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * The calculator's side of the recipe viewer (JEI's API, which NEI Rewrite serves too): GTNH's NEI tooltip, key and
 * overlay handlers. Only the viewer loads this class.
 */
@JeiPlugin
public class JecaJeiPlugin implements IModPlugin {

    private static JeiViewer viewer;

    //#if >=26.1.2
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "jei");
    }
    //#elif >=1.21.1
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(JustEnoughCalculation.MODID, "jei");
    }
    //#else
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(JustEnoughCalculation.MODID, "jei");
    }
    //#endif

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(JecaGui.class, new IGuiContainerHandler<JecaGui>() {

            /** The tabs outside the panel: help on the left, the picker's pages on top; the craft panel is taller. */
            @Override
            public List<Rect2i> getGuiExtraAreas(JecaGui gui) {
                int left = gui.panelLeft(), top = gui.panelTop();
                List<Rect2i> areas = new ArrayList<>();
                areas.add(new Rect2i(left - 21, top, 25, 24));
                areas.add(new Rect2i(left, top + 166, 176, 20));
                if (gui.root instanceof GuiLabel) areas.add(new Rect2i(left, top - 21, 124, 25));
                return areas;
            }

            /** The label under the mouse, so that the viewer's keys (and FindIt's) work on it. */
            @Override
            public java.util.Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                    IClickableIngredientFactory factory, JecaGui gui, double x, double y) {
                return viewer == null ? java.util.Optional.empty() : viewer.clickable(factory, gui, x, y);
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // every category: there is no universal handler on 1.20.1
        registration.getJeiHelpers().getAllRecipeTypes()
                .forEach(type -> RecipeTransfer.register(registration, type));
        if (Platform.instance.isLoaded("notenoughitems")) NeiSupport.register();
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        viewer = new JeiViewer(runtime);
        JecaGui.viewer = viewer;
    }

    @Override
    public void onRuntimeUnavailable() {
        viewer = null;
        JecaGui.viewer = null;
    }

    static JeiViewer viewer() {
        return viewer;
    }
}
