package gtnhqol.justenoughcalculation.data.label.labels;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.google.gson.JsonElement;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.Resource;
import gtnhqol.justenoughcalculation.mc.FluidRef;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.nbt.NBTTagCompound;
import gtnhqol.justenoughcalculation.utils.Utilities;
import net.minecraft.world.level.material.Fluid;

/** Port of JEC's LFluidStack. Amounts are mB. */
public class LFluidStack extends ILabel.Impl {

    public static final String IDENTIFIER = "fluidStack";
    public static final String KEY_FLUID = "fluid";
    public static final String KEY_NBT = "nbt";

    /**
     * should not be null
     */
    Fluid fluid;

    /**
     * nullable
     */
    JsonElement nbt;

    /**
     * cached, what {@link #getRepresentation()} returns
     */
    FluidRef temp;

    @Override
    public FluidRef getRepresentation() {
        return temp;
    }

    @Override
    public boolean acceptPercent() {
        return false;
    }

    public LFluidStack(FluidRef fs) {
        this(fs.amount(), fs.fluid(), fs.data());
    }

    public LFluidStack(long amount, Fluid fluid) {
        this(amount, fluid, null);
    }

    public LFluidStack(long amount, Fluid fluid, JsonElement nbt) {
        super(amount, false);
        init(fluid, nbt);
    }

    public LFluidStack(NBTTagCompound nbt) {
        super(nbt);
        String id = nbt.getString(KEY_FLUID);
        Fluid f = Mc.fluid(id);
        if (f == null) throw new Serializer.SerializationException("Fluid " + id + " cannot be resolved, ignoring");
        init(f, nbt.hasKey(KEY_NBT) ? nbt.json().get(KEY_NBT) : null);
    }

    private void init(Fluid fluid, JsonElement nbt) {
        this.fluid = fluid;
        this.nbt = nbt;
        temp = new FluidRef(fluid, 1, nbt);
    }

    public LFluidStack(LFluidStack lfs) {
        super(lfs);
        fluid = lfs.fluid;
        nbt = lfs.nbt;
        temp = lfs.temp;
    }

    @Override
    protected int getMultiplier() {
        return 100;
    }

    @Override
    public String getAmountString(boolean round) {
        return amount >= 1000 ? Utilities.cutNumber(amount / 1000f, 4) + "B" : amount + "mB";
    }

    @Override
    public String getDisplayName() {
        return Platform.instance.fluidName(fluid);
    }

    @Override
    public String getIdentifier() {
        return IDENTIFIER;
    }

    @Override
    public boolean matches(Object l) {
        if (l instanceof LFluidStack lfs) {
            return (Objects.equals(nbt, lfs.nbt)) && fluid == lfs.fluid;
        } else return false;
    }

    @Override
    public LFluidStack copy() {
        return new LFluidStack(this);
    }

    @Override
    public NBTTagCompound toNbt() {
        NBTTagCompound ret = super.toNbt();
        ret.setString(KEY_FLUID, Mc.id(fluid));
        if (nbt != null) ret.json().add(KEY_NBT, nbt);
        return ret;
    }

    @Override
    public void getToolTip(List<String> existing, boolean detailed) {
        if (detailed)
            existing.add(FORMAT_GREY + Utilities.I18n.get("label.common.amount", Long.toString(getAmount())) + "mB");
        existing.add(FORMAT_BLUE + FORMAT_ITALIC + Utilities.getModName(fluid));
    }

    @Override
    public void drawLabel(JecaGui gui) {
        gui.drawResource(Resource.LBL_FLUID, 0, 0);
        gui.drawFluid(fluid, 2, 2, 12, 12);
    }

    @Override
    public int hashCode() {
        return super.hashCode() ^ Mc.id(fluid)
            .hashCode() ^ (nbt == null ? 0 : nbt.hashCode());
    }

    public static List<ILabel> suggest(List<ILabel> iss, Class<?> context) {
        return new ArrayList<>();
    }

    public static boolean merge(ILabel a, ILabel b) {
        if (a instanceof LFluidStack && b instanceof LFluidStack) return a.matches(b);
        else return false;
    }
}
