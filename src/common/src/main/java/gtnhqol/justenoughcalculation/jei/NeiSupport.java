package gtnhqol.justenoughcalculation.jei;

import java.util.Comparator;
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
import gtnhqol.justenoughcalculation.mc.FluidRef;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.utils.wrappers.Trio;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * What the calculator needs of NEI Rewrite itself: its "+" for every recipe as in GTNH (NEI's own furnace, stonecutter and
 * smithing views are no JEI recipes, so JEI's transfer handler never gets them), and whether its tree or a window is open.
 * Only load this class when NEI is there.
 */
final class NeiSupport implements RecipeTransferHandler {

    static void register() {
        API.registerRecipeTransferHandler(JecaGui.ContainerTransfer.class, new NeiSupport());
    }

    /** NEI Rewrite 1.4.2 as released has neither call: its tree and windows then go unnoticed. */
    private static boolean noHovered, noWindows;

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

    /** The presets window, the enchantment or potion creator or the subsets menu. */
    static boolean windowOpen() {
        if (noWindows) return false;
        try {
            return API.isWindowOpen();
        } catch (LinkageError e) {
            noWindows = true;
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
            List<List<ILabel>> kept = view.slots().stream()
                    .filter(slot -> !slot.output() && !consumed(slot))
                    .map(slot -> labels(slot.options()))
                    .collect(Collectors.toList());
            return RecipeTransfer.keeping(kept, () -> view.drawn().transfer(menu, player, max));
        }
        RecipeTransfer.send((JecaGui.ContainerTransfer) menu, () -> convert(view), RecipeView.class);
        return null;
    }

    private static EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> convert(RecipeView view) {
        EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> merged = new EnumMap<>(Recipe.IO.class);
        List<RecipeView.SlotView> slots = columns(view);
        for (RecipeView.SlotView slot : slots) {
            // the slot NEI leaves out of an item's uses is the furnace's fuel, which GTNH does not send either
            if (!slot.output() && slot.indexed()) {
                if (consumed(slot)) {
                    RecipeTransfer.merge(merged, labels(slot.options()), RecipeView.class, Recipe.IO.INPUT);
                } else {
                    RecipeTransfer.keep(merged, labels(slot.options()), RecipeView.class);
                }
            }
        }
        for (RecipeView.SlotView slot : slots) {
            if (slot.output()) RecipeTransfer.merge(merged, labels(slot.options()), RecipeView.class, Recipe.IO.OUTPUT);
        }
        if (!view.station().isEmpty()) {
            RecipeTransfer.merge(merged, labels(List.of(view.station())), RecipeView.class, Recipe.IO.CATALYST);
        }
        return merged;
    }

    /** A shaped recipe's inputs column by column, as GTNH's NEI lists them; NEI Rewrite lists them row by row. */
    private static List<RecipeView.SlotView> columns(RecipeView view) {
        try {
            if (view.crafting() == RecipeView.Crafting.SHAPED) {
                return view.slots().stream()
                        .sorted(Comparator.comparingInt((RecipeView.SlotView slot) -> slot.gx())
                                .thenComparingInt(slot -> slot.gy()))
                        .collect(Collectors.toList());
            }
        } catch (LinkageError e) {
            // a NEI Rewrite too old to say what is shaped
        }
        return view.slots();
    }

    /** Whether a craft uses the input up. NEI Rewrite 1.4.2 as released cannot say: every input counts. */
    private static boolean consumed(RecipeView.SlotView slot) {
        try {
            return slot.consumed();
        } catch (LinkageError e) {
            return true;
        }
    }

    private static List<ILabel> labels(List<ItemStack> stacks) {
        return stacks.stream().map(NeiSupport::label).collect(Collectors.toList());
    }

    /**
     * A stack of a recipe view as a label: NEI's display stack for a fluid as that fluid, its count in mB. NEI Rewrite
     * 1.4.2 as released cannot tell which fluid it is.
     */
    private static ILabel label(ItemStack stack) {
        try {
            Fluid fluid = API.fluidId(stack).map(Mc::fluid).orElse(null);
            if (fluid != null) return ILabel.Converter.from(new FluidRef(fluid, stack.getCount(), null));
        } catch (LinkageError e) {
            // an item label then, as for any other stack
        }
        return ILabel.Converter.from(stack);
    }
}
