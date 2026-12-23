package gtnhqol.justenoughcalculation.data.label.labels;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.google.gson.JsonElement;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.nbt.NBTTagCompound;
import gtnhqol.justenoughcalculation.utils.Utilities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of JEC's LItemStack. Metadata is the damage value and NBT is the stack's other data.
 */
public class LItemStack extends ILabel.Impl {

    public static final String IDENTIFIER = "itemStack";

    private static final String KEY_ITEM = "item";
    private static final String KEY_META = "meta";
    private static final String KEY_NBT = "tag"; // don't modify it
    private static final String KEY_F_META = "fMeta";
    private static final String KEY_F_NBT = "fNbt";

    Item item;
    int meta;
    JsonElement nbt;
    boolean fMeta;
    boolean fNbt;
    transient ItemStack rep;

    // Convert from itemStack
    public LItemStack(ItemStack is) {
        super(is.getCount(), false);
        init(is.getItem(), Mc.meta(is), Mc.data(is), false, false);
    }

    public LItemStack(NBTTagCompound tag) {
        super(tag);
        final String strId = tag.getString(KEY_ITEM);
        Item i = Mc.item(strId);
        if (i == null) throw new Serializer.SerializationException("Item " + strId + " cannot be resolved, ignoring");
        init(
            i,
            tag.getInteger(KEY_META),
            tag.hasKey(KEY_NBT) ? tag.json().get(KEY_NBT) : null,
            tag.getBoolean(KEY_F_META),
            tag.getBoolean(KEY_F_NBT));
    }

    private LItemStack(LItemStack lis) {
        super(lis);
        item = lis.item;
        meta = lis.meta;
        nbt = lis.nbt;
        fMeta = lis.fMeta;
        fNbt = lis.fNbt;
        rep = lis.rep;
    }

    private void init(Item item, int meta, JsonElement nbt, boolean fMeta, boolean fNbt) {
        Objects.requireNonNull(item);
        this.item = item;
        this.meta = fMeta ? 0 : meta;
        this.nbt = fNbt ? null : nbt;
        this.fMeta = fMeta;
        this.fNbt = fNbt;
        rep = Mc.stack(item, this.meta, this.nbt);
    }

    public static boolean merge(ILabel a, ILabel b) {
        if (a instanceof LItemStack lisA && b instanceof LItemStack lisB) {
            if (lisA.meta != lisB.meta && !lisA.fMeta && !lisB.fMeta) return false;
            if (!lisA.fNbt && !lisB.fNbt) {
                if (lisA.nbt == null) {
                    if (lisB.nbt != null) return false;
                } else if (lisB.nbt == null || !lisA.nbt.equals(lisB.nbt)) return false;
            }
            return lisA.item == lisB.item;
        }
        return false;
    }

    public static List<ILabel> suggest(List<ILabel> iss, Class<?> context) {
        if (iss.size() == 0) return new ArrayList<>();
        for (ILabel i : iss) if (!(i instanceof LItemStack)) return new ArrayList<>();
        LItemStack lis = (LItemStack) iss.get(0);
        boolean fMeta = false;
        boolean fNbt = false;
        for (ILabel i : iss) {
            LItemStack ii = (LItemStack) i;
            if (ii.item != lis.item) return new ArrayList<>();
            if (ii.meta != lis.meta || ii.fMeta) fMeta = true;
            if (!Objects.equals(ii.nbt, lis.nbt)) fNbt = true;
        }
        if (fMeta || fNbt) return Collections.singletonList(
            lis.copy()
                .setFMeta(fMeta)
                .setFNbt(fNbt));
        else return new ArrayList<>();
    }

    public static List<ILabel> fallback(List<ILabel> iss, Class<?> context) {
        List<ILabel> ret = new ArrayList<>();
        if (iss.size() == 1) {
            ILabel label = iss.get(0);
            if (!(label instanceof LItemStack lis)) return ret;
            if (lis.fNbt || lis.fMeta) return new ArrayList<>();
            ret.add(
                lis.copy()
                    .setFMeta(true));
            ret.add(
                lis.copy()
                    .setFNbt(true));
            ret.add(
                lis.copy()
                    .setFMeta(true)
                    .setFNbt(true));
        }
        return ret;
    }

    public LItemStack setFMeta(boolean f) {
        fMeta = f;
        if (f) meta = 0;
        rep = Mc.stack(item, meta, nbt);
        return this;
    }

    public LItemStack setFNbt(boolean f) {
        fNbt = f;
        if (f) nbt = null;
        rep = Mc.stack(item, meta, nbt);
        return this;
    }

    public ItemStack getRep() {
        return rep;
    }

    @Override
    public void getToolTip(List<String> existing, boolean detailed) {
        super.getToolTip(existing, detailed);
        if (fMeta) existing.add(FORMAT_GREY + Utilities.I18n.get("label.item_stack.fuzzy_meta"));
        if (fNbt) existing.add(FORMAT_GREY + Utilities.I18n.get("label.item_stack.fuzzy_nbt"));
        existing.add(FORMAT_BLUE + FORMAT_ITALIC + Utilities.getModName(item));
    }

    @Override
    public ItemStack getRepresentation() {
        return rep;
    }

    @Override
    public String getDisplayName() {
        return rep.isEmpty() ? "" : rep.getHoverName().getString();
    }

    @Override
    public String getIdentifier() {
        return IDENTIFIER;
    }

    @Override
    public boolean matches(Object l) {
        if (l instanceof LItemStack lis) {
            return (Objects.equals(nbt, lis.nbt)) && meta == lis.meta
                && item == lis.item
                && fNbt == lis.fNbt
                && super.matches(l)
                && fMeta == lis.fMeta;
        } else return false;
    }

    @Override
    public LItemStack copy() {
        return new LItemStack(this);
    }

    @Override
    public NBTTagCompound toNbt() {
        NBTTagCompound ret = super.toNbt();
        if (meta != 0) ret.setInteger(KEY_META, meta);
        ret.setString(KEY_ITEM, Mc.id(item));
        if (nbt != null) ret.json().add(KEY_NBT, nbt);
        if (fMeta) ret.setBoolean(KEY_F_META, true);
        if (fNbt) ret.setBoolean(KEY_F_NBT, true);
        return ret;
    }

    @Override
    public void drawLabel(JecaGui gui) {
        gui.drawItemStack(0, 0, rep, false);
    }

    @Override
    public int hashCode() { // TODO all labels use super hashcode
        return (nbt == null ? 0 : nbt.hashCode()) ^ meta
            ^ Mc.id(item)
                .hashCode()
            ^ (int) amount;
    }
}
