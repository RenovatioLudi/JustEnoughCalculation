package gtnhqol.justenoughcalculation.data.label.labels;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.nbt.NBTTagCompound;
import gtnhqol.justenoughcalculation.utils.Utilities;
import gtnhqol.justenoughcalculation.utils.wrappers.Wrapper;
import net.minecraft.world.item.ItemStack;

/**
 * Port of JEC's LOreDict: the ore name is an item tag id.
 */
public class LOreDict extends ILabel.Impl {

    public static final String IDENTIFIER = "oreDict";
    public static final String KEY_NAME = "name";
    public static final boolean MODE_FORCE = false;

    protected String name;

    public LOreDict(String name) {
        this(name, 1);
    }

    public LOreDict(String name, long amount) {
        super(amount, false);
        this.name = name;
    }

    public LOreDict(LOreDict lod) {
        super(lod);
        this.name = lod.name;
    }

    public LOreDict(NBTTagCompound nbt) {
        super(nbt);
        name = nbt.getString(KEY_NAME);
    }

    public static boolean mergeSame(ILabel a, ILabel b) {
        if (a instanceof LOreDict lodA && b instanceof LOreDict lodB) {
            return lodA.getName()
                .equals(lodB.getName());
        } else return false;
    }

    public static boolean mergeFuzzy(ILabel a, ILabel b) {
        if (a instanceof LOreDict lod && b instanceof LItemStack lis) {
            if (lod.getAmount() * lis.getAmount() < 0) {
                for (ItemStack ore : Mc.tagEntries(lod.name)) {
                    // a tag has every damage value of its items, as the ore dictionary's wildcard entries did
                    if (Converter.from(ore) instanceof LItemStack entry && LItemStack.merge(entry.setFMeta(true), lis)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static List<ILabel> suggest(List<ILabel> iss, Class<?> context) {
        ILabel l = iss.get(0);
        if (!(l instanceof LItemStack lis)) return new ArrayList<>();
        HashSet<String> ids = new HashSet<>();
        long amount = lis.getAmount();
        for (String i : Mc.tags(lis.getRep())) if (check(i, iss, true)) ids.add(i);
        return ids.stream()
            .sorted()
            .map(i -> new LOreDict(i, amount))
            .collect(Collectors.toList());
    }

    public static List<ILabel> fallback(List<ILabel> iss, Class<?> context) {
        ILabel l = iss.get(0);
        if (!(l instanceof LItemStack lis)) return new ArrayList<>();
        HashSet<String> ids = new HashSet<>();
        long amount = lis.getAmount();
        for (String i : Mc.tags(lis.getRep())) if (check(i, iss, false)) ids.add(i);
        return ids.stream()
            .sorted()
            .map(i -> new LOreDict(i, amount))
            .collect(Collectors.toList());
    }

    // check if the labels suit the oreDict (bidirectional)
    private static boolean check(String id, List<ILabel> labels, boolean biDir) {
        List<ItemStack> ores = Mc.tagEntries(id);
        if (labels.size() == 1 && ores.size() == 1 && biDir && !MODE_FORCE) return false;

        Wrapper<Boolean> acceptable = new Wrapper<>(true);
        if (biDir) {
            for (ItemStack ore : ores) {
                boolean noneMatch = true;
                for (ILabel label : labels) {
                    if (checkMatch(label, ore)) {
                        noneMatch = false;
                        break;
                    }
                }
                if (noneMatch) {
                    acceptable.value = false;
                    break;
                }
            }
        }
        for (ILabel label : labels) {
            boolean noneMatch = true;
            for (ItemStack ore : ores) {
                if (checkMatch(label, ore)) {
                    noneMatch = false;
                    break;
                }
            }
            if (noneMatch) {
                acceptable.value = false;
                break;
            }
        }
        return acceptable.value;
    }

    private static boolean checkMatch(ILabel l, ItemStack o) {
        return l instanceof LItemStack lis && o.getItem() == lis.getRep()
            .getItem();
    }

    @Override
    public ItemStack getRepresentation() {
        List<ItemStack> list = Mc.tagEntries(name);
        if (list.isEmpty()) return ItemStack.EMPTY;
        long index = System.currentTimeMillis() / 1500;
        return list.get((int) (index % list.size()));
    }

    @Override
    public String getDisplayName() {
        return Utilities.I18n.get("label.ore_dict.name", name);
    }

    @Override
    public String getIdentifier() {
        return IDENTIFIER;
    }

    @Override
    public boolean matches(Object l) {
        return l instanceof LOreDict && name.equals(((LOreDict) l).name) && super.matches(l);
    }

    @Override
    public LOreDict copy() {
        return new LOreDict(this);
    }

    @Override
    public void drawLabel(JecaGui gui) {
        gui.drawItemStack(0, 0, getRepresentation(), false);
    }

    @Override
    public NBTTagCompound toNbt() {
        NBTTagCompound ret = super.toNbt();
        ret.setString(KEY_NAME, name);
        return ret;
    }

    @Override
    public void getToolTip(List<String> existing, boolean detailed) {
        super.getToolTip(existing, detailed);
        existing.add(FORMAT_BLUE + FORMAT_ITALIC + JustEnoughCalculation.NAME);
    }

    @Override
    public int hashCode() {
        return name.hashCode() ^ super.hashCode();
    }

    public String getName() {
        return name;
    }
}
