package gtnhqol.justenoughcalculation.jei;

import java.util.EnumMap;
import java.util.List;
import java.util.stream.Collectors;

import codechicken.nei.api.API;
import codechicken.nei.api.Hovered;
import codechicken.nei.api.RecipeTransferHandler;
import codechicken.nei.recipe.RecipeView;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.structure.CostList;
import gtnhqol.justenoughcalculation.data.structure.Recipe;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.utils.wrappers.Trio;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * What the calculator needs of NEI Rewrite itself: its "+" for every recipe as in GTNH (NEI's own furnace, stonecutter and
 * smithing views are no JEI recipes, so JEI's transfer handler never gets them), and whether its crafting tree is open.
 * Only load this class when NEI is there.
 */
final class NeiSupport implements RecipeTransferHandler {

    static void register() {
        API.registerRecipeTransferHandler(JecaGui.ContainerTransfer.class, new NeiSupport());
    }

    /** NEI Rewrite 1.4.2 as released cannot say what is hovered: its tree then goes unnoticed. */
    private static boolean noHovered;

    /** While the tree is open NEI reports it wherever the mouse is: it covers the screen. */
    static boolean treeOpen() {
        if (noHovered) return false;
        try {
            return API.getHovered().where() == Hovered.Where.CRAFTING_TREE;
        } catch (LinkageError e) {
            noHovered = true;
            return false;
        }
    }

    @Override
    public boolean canTransfer(AbstractContainerMenu menu, RecipeView view) {
        return true;
    }

    @Override
    public String transfer(AbstractContainerMenu menu, Player player, RecipeView view, boolean max) {
        // a recipe NEI shows through JEI goes to RecipeTransfer, which reads its slots and fluids
        if (view.drawn() != null && view.drawn().transferState(menu) == RecipeView.Drawn.Transfer.OK) {
            return view.drawn().transfer(menu, player, max);
        }
        RecipeTransfer.send((JecaGui.ContainerTransfer) menu, () -> convert(view), RecipeView.class);
        return null;
    }

    private static EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> convert(RecipeView view) {
        EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> merged = new EnumMap<>(Recipe.IO.class);
        for (RecipeView.SlotView slot : view.slots()) {
            // the slot NEI leaves out of an item's uses is the furnace's fuel, which GTNH does not send either
            if (!slot.output() && slot.indexed()) {
                RecipeTransfer.merge(merged, labels(slot.options()), RecipeView.class, Recipe.IO.INPUT);
            }
        }
        for (RecipeView.SlotView slot : view.slots()) {
            if (slot.output()) RecipeTransfer.merge(merged, labels(slot.options()), RecipeView.class, Recipe.IO.OUTPUT);
        }
        if (!view.station().isEmpty()) {
            RecipeTransfer.merge(merged, labels(List.of(view.station())), RecipeView.class, Recipe.IO.CATALYST);
        }
        return merged;
    }

    private static List<ILabel> labels(List<ItemStack> stacks) {
        return stacks.stream().map(ILabel.Converter::from).collect(Collectors.toList());
    }
}
