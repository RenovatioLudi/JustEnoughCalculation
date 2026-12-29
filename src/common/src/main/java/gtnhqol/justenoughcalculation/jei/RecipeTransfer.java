package gtnhqol.justenoughcalculation.jei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.structure.CostList;
import gtnhqol.justenoughcalculation.data.structure.MainCostListService;
import gtnhqol.justenoughcalculation.data.structure.Recipe;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.guis.GuiRecipe;
import gtnhqol.justenoughcalculation.mc.Mc;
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
import net.minecraft.world.item.crafting.ShapedRecipe;
//#if >=1.21.1
import net.minecraft.world.item.crafting.RecipeHolder;
//#endif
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

    /** The inputs NEI says a craft keeps, while its "+" runs this handler: none for the viewer's own "+". */
    private static final List<List<ILabel>> KEPT = new ArrayList<>();

    static <T> T keeping(List<List<ILabel>> inputs, Supplier<T> transfer) {
        KEPT.addAll(inputs);
        try {
            return transfer.get();
        } finally {
            KEPT.clear();
        }
    }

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
        List<List<ILabel>> kept = new ArrayList<>(KEPT);
        String page = type.getUid().toString();
        for (IRecipeSlotView slot : neiOrder(recipe, slots.getSlotViews())) {
            boolean input = slot.getRole() == RecipeIngredientRole.INPUT;
            // GregTech draws a circuit or a mold in a catalyst slot, as it may the machine: only what NEI names counts
            //#if >=26.1.2
            if (!input && slot.getRole() != RecipeIngredientRole.CRAFTING_STATION) continue;
            //#else
            if (!input && slot.getRole() != RecipeIngredientRole.CATALYST) continue;
            //#endif
            List<ILabel> list = labels(viewer, slot);
            if (takeKept(kept, list) || ntmKeeps(page, slot)) keep(merged, list, context);
            else if (input) merge(merged, list, context, Recipe.IO.INPUT);
        }
        for (IRecipeSlotView slot : slots.getSlotViews(RecipeIngredientRole.OUTPUT))
            merge(merged, labels(viewer, slot), context, Recipe.IO.OUTPUT);
        catalyst(viewer).ifPresent(i -> merge(merged, Collections.singletonList(viewer.label(i)), context,
                Recipe.IO.CATALYST));
        return merged;
    }

    /**
     * NEI lists a shaped recipe's inputs column by column, the viewer's 3x3 grid row by row; the order shows in the
     * editor.
     */
    private static List<IRecipeSlotView> neiOrder(Object recipe, List<IRecipeSlotView> slots) {
        //#if >=1.21.1
        if (recipe instanceof RecipeHolder<?> holder) recipe = holder.value();
        //#endif
        List<IRecipeSlotView> grid = slots.stream()
                .filter(slot -> slot.getRole() == RecipeIngredientRole.INPUT)
                .collect(Collectors.toList());
        if (!(recipe instanceof ShapedRecipe) || grid.size() != 9) return slots;
        List<IRecipeSlotView> ordered = new ArrayList<>(slots);
        ordered.removeAll(grid);
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) ordered.add(grid.get(y * 3 + x));
        return ordered;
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

    /**
     * NTM keeps the stamp in its press and the mold and basin in its casting, but its recipe pages list them as ordinary
     * inputs. The page ids are NTM Continuum's and NTM NEXT's; no NTM class is touched.
     */
    private static boolean ntmKeeps(String page, IRecipeSlotView slot) {
        boolean press = page.equals("hbm:press");
        if (!press && !page.equals("hbm:crucible_casting") && !page.equals("hbm:casting")) return false;
        List<String> ids = slot.getItemStacks().map(stack -> Mc.id(stack.getItem())).collect(Collectors.toList());
        return !ids.isEmpty() && ids.stream().allMatch(id -> press ? id.startsWith("hbm:stamp_")
                : id.startsWith("hbm:mold_") || NTM_CASTERS.contains(id));
    }

    private static final Set<String> NTM_CASTERS =
            Set.of("hbm:foundry_mold", "hbm:foundry_basin", "hbm:machine_strand_caster");

    /** Whether NEI named this slot as one a craft keeps; each name is used once. */
    private static boolean takeKept(List<List<ILabel>> kept, List<ILabel> slot) {
        if (slot.isEmpty()) return false;
        for (Iterator<List<ILabel>> i = kept.iterator(); i.hasNext();) {
            // the amount too: a recipe may use up four of an item and keep a fifth
            if (i.next().stream().anyMatch(o -> o.matches(slot.get(0)) && o.getAmount() == slot.get(0).getAmount())) {
                i.remove();
                return true;
            }
        }
        return false;
    }

    /**
     * An input a craft keeps: listed as GTNH lists its stacks of size 0, with no amount. The editor still offers the
     * slot's other choices.
     */
    static void keep(EnumMap<Recipe.IO, List<Trio<ILabel, CostList, CostList>>> dst, List<ILabel> list,
            Class<?> context) {
        if (list.isEmpty()) return;
        ILabel rep = list.size() == 1 ? list.get(0).copy() : ILabel.CONVERTER.first(list, context);
        ILabel kept = ILabel.Impl.noAmount(rep);
        CostList options = MainCostListService.INSTANCE.newNegatedCostList(list);
        List<Trio<ILabel, CostList, CostList>> inputs = dst.computeIfAbsent(Recipe.IO.INPUT, i -> new ArrayList<>());
        if (inputs.stream().noneMatch(p -> p.one.equals(kept))) inputs.add(new Trio<>(kept, options, options));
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
