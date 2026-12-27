package gtnhqol.justenoughcalculation.data.label;

import gtnhqol.justenoughcalculation.mc.FluidRef;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.nbt.NBTTagCompound;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.data.label.labels.LFluidStack;
import gtnhqol.justenoughcalculation.data.label.labels.LItemStack;
import gtnhqol.justenoughcalculation.data.label.labels.LOreDict;
import gtnhqol.justenoughcalculation.data.label.labels.LPlaceholder;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.guis.pickers.IPicker;
import gtnhqol.justenoughcalculation.gui.guis.pickers.PickerItemStack;
import gtnhqol.justenoughcalculation.gui.guis.pickers.PickerPlaceholder;
import gtnhqol.justenoughcalculation.gui.guis.pickers.PickerSimple;
import gtnhqol.justenoughcalculation.utils.Utilities;
import gtnhqol.justenoughcalculation.utils.Utilities.ReversedIterator;
import gtnhqol.justenoughcalculation.utils.wrappers.Pair;

/**
 * Author: towdium
 * Date: 8/11/17.
 */
public interface ILabel {

    Merger MERGER = new Merger();
    Serializer SERIALIZER = new Serializer();
    Converter CONVERTER = new Converter();
    RegistryEditor EDITOR = new RegistryEditor();
    ILabel EMPTY = new LEmpty();

    String FORMAT_BLUE = "\u00A79";
    String FORMAT_GREY = "\u00A78";
    String FORMAT_ITALIC = "\u00A7o";

    Object getRepresentation();

    ILabel increaseAmount();

    ILabel decreaseAmount();

    static void initClient() {
        CONVERTER.register(LItemStack::suggest, Converter.Priority.SUGGEST);
        CONVERTER.register(LOreDict::suggest, Converter.Priority.SUGGEST);
        CONVERTER.register(LFluidStack::suggest, Converter.Priority.SUGGEST);
        CONVERTER.register(LItemStack::fallback, Converter.Priority.FALLBACK);
        CONVERTER.register(LOreDict::fallback, Converter.Priority.FALLBACK);
        MERGER.register("itemStack", "itemStack", Impl.form(LItemStack.class, LItemStack.class, LItemStack::merge));
        MERGER.register("oreDict", "oreDict", Impl.form(LOreDict.class, LOreDict.class, LOreDict::mergeSame));
        MERGER.register("oreDict", "itemStack", Impl.form(LOreDict.class, LItemStack.class, LOreDict::mergeFuzzy));
        MERGER
            .register("fluidStack", "fluidStack", Impl.form(LFluidStack.class, LFluidStack.class, LFluidStack::merge));
        MERGER.register(
            "placeholder",
            "placeholder",
            Impl.form(LPlaceholder.class, LPlaceholder.class, LPlaceholder::merge));
    }

    /**
     * The picker's tabs. Called once items have their components, which on 26.x is only inside a world, so it runs when
     * the picker first opens rather than at start-up.
     */
    static void initEditor() {
        if (!EDITOR.getRecords()
            .isEmpty()) return;
        EDITOR.register(PickerSimple.FluidStack::new, "fluid", new LFluidStack(1000, Fluids.WATER));
        EDITOR.register(PickerSimple.OreDict::new, "ore", new LOreDict(ironIngots()));
        EDITOR.register(PickerPlaceholder::new, "placeholder", new LPlaceholder("example", 1, true));
        EDITOR.register(PickerItemStack::new, "item", new LItemStack(new ItemStack(Items.IRON_PICKAXE)).setFMeta(true));
    }

    /** GTNH's ingotIron: c:ingots/iron, except on 1.20.1 (forge:ingots/iron on Forge, c:iron_ingots on Fabric). */
    private static String ironIngots() {
        for (String tag : new String[] { "c:ingots/iron", "forge:ingots/iron" })
            if (!Mc.tagEntries(tag)
                .isEmpty()) return tag;
        return "c:iron_ingots";
    }

    long getAmount();

    ILabel multiply(float i);

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    boolean acceptPercent();

    @SuppressWarnings("UnusedReturnValue")
    ILabel setPercent(boolean p);

    boolean isPercent();

    static void initServer() {
        SERIALIZER.register(LFluidStack.IDENTIFIER, LFluidStack::new);
        SERIALIZER.register(LItemStack.IDENTIFIER, LItemStack::new);
        SERIALIZER.register(LOreDict.IDENTIFIER, LOreDict::new);
        SERIALIZER.register(LPlaceholder.IDENTIFIER, LPlaceholder::new);
        SERIALIZER.register(LEmpty.IDENTIFIER, i -> EMPTY);
    }

    String getAmountString(boolean round);

    String getDisplayName();

    void getToolTip(List<String> existing, boolean detailed);

    ILabel copy();

    NBTTagCompound toNbt();

    String getIdentifier();

    ILabel setAmount(long amount);

    // test two labels are exactly same except amount
    boolean matches(Object l);

    void drawLabel(JecaGui gui, int xPos, int yPos, boolean center);

    /**
     * Since {@link ILabel} merging is bidirectional, it is redundant to
     * implement on both side. So this class is created for merging
     * {@link ILabel label(s)}.
     * It uses singleton mode. First register merge functions, then use
     * {@link #merge(ILabel, ILabel)} to operate the {@link ILabel}.
     * For registering, see {@link Serializer}.
     */
    class Merger {

        private final Utilities.Relation<String, MergerFunction> functions = new Utilities.Relation<>();

        private Merger() {}

        public void register(String a, String b, MergerFunction func) {
            functions.put(a, b, func);
        }

        /**
         * @param a one label
         * @param b another label
         * @return merge result or empty
         *         This function will try to merge two labels.
         *         If both label has same type, just sum up amount
         *         For different type, the framework will try reversing the order for MergeFunctions to work
         *         So generally speaking, a and b has no priority in this function
         */
        public Optional<ILabel> merge(ILabel a, ILabel b) {
            MergerFunction mf = functions.get(a.getIdentifier(), b.getIdentifier());
            if (mf == null) return Optional.empty();
            return Optional.ofNullable(mf.merge(a, b));
        }

        @FunctionalInterface
        public interface MergerFunction {

            /**
             * @param a requested label
             * @param b supplied label
             * @return merge result or empty
             *         This function ensures to generate same type if a and b are from same type
             *         If a is fuzzy, b is explicit, generates a is amount is negative, else generates b
             *         Normally, explicit type cannot request fuzzy type
             */
            ILabel merge(ILabel a, ILabel b);
        }
    }

    /**
     * This class is used to registerGuess an {@link ILabel} type.
     * Here you can find the identifier and deserializer of one type.
     * For {@link ILabel} operations, see {@link Merger}
     */
    class Serializer {

        public static final String KEY_IDENTIFIER = "type";
        public static final String KEY_CONTENT = "content";

        private final HashMap<String, Function<NBTTagCompound, ILabel>> idToData = new HashMap<>();

        private Serializer() {}

        public void register(String identifier, Function<NBTTagCompound, ILabel> deserializer) {
            idToData.put(identifier, deserializer);
        }

        /**
         * @param nbt NBT to deserialize
         * @return the recovered label
         *         A typical NBT structure of an {@link ILabel} is as follows:
         *
         *         <pre>
         * {@code
         * {
         *     KEY_IDENTIFIER: entry_id
         *     KEY_CONTENT: {
         *         entry_content
         *     }
         * }
         * }
         *         </pre>
         */
        public ILabel deserialize(NBTTagCompound nbt) {
            String s = nbt.getString(KEY_IDENTIFIER);
            Function<NBTTagCompound, ILabel> func = idToData.get(s);
            if (func == null) JustEnoughCalculation.LOGGER.warn("Unrecognized identifier \"" + s + "\", abort");
            else try {
                return func.apply(nbt.getCompoundTag(KEY_CONTENT));
            } catch (SerializationException ignored) {}
            return EMPTY;
        }

        public NBTTagCompound serialize(ILabel label) {
            NBTTagCompound ret = new NBTTagCompound();
            ret.setString(KEY_IDENTIFIER, label.getIdentifier());
            ret.setTag(KEY_CONTENT, label.toNbt());
            return ret;
        }

        public static class SerializationException extends RuntimeException {

            public SerializationException(String s) {
                super(s);
                JustEnoughCalculation.LOGGER.warn(s);
            }
        }
    }

    /**
     * Provides support to convert between different types of labels.
     * For example, guess oreDict from list of labels.
     * It can also convert ItemStack or FluidStack to ILabel
     */
    class Converter {

        static EnumMap<Priority, ArrayList<ConverterFunction>> handlers;

        /**
         * Suggest: the suggested type is a very reasonable representation
         * Fallback: the suggestion is related, like suggest to tag label
         * while input does not contain all entries recorded in tag
         * Fallback is also used with one input label to guess possible conventions
         */
        public enum Priority {
            SUGGEST,
            FALLBACK
        }

        static {
            handlers = new EnumMap<>(Priority.class);
            handlers.put(Priority.SUGGEST, new ArrayList<>());
            handlers.put(Priority.FALLBACK, new ArrayList<>());
        }

        /**
         * Converts an item stack or a fluid to its label; anything else becomes a placeholder, and null the empty label.
         */
        public static ILabel from(Object item) {
            if (item == null) {
                return ILabel.EMPTY;
            }
            if (item instanceof ItemStack stack) {
                return stack.isEmpty() ? ILabel.EMPTY : new LItemStack(stack);
            }
            if (item instanceof FluidRef fluid) {
                return new LFluidStack(fluid);
            }
            JustEnoughCalculation.LOGGER.warn("Unrecognized ingredient type: {}", item.getClass());
            return LPlaceholder.Converter.from(item);
        }

        public void register(ConverterFunction handler, Priority priority) {
            handlers.get(priority)
                .add(handler);
        }

        // get most possible guess from labels
        public ILabel first(List<ILabel> labels, Class<?> context) {
            List<ILabel> guess = guess(labels, context).one;
            return guess.isEmpty() ? labels.get(0) : guess.get(0);
        }

        // to test if the labels can be converted to other labels (like oreDict)
        public Pair<List<ILabel>, List<ILabel>> guess(List<ILabel> labels, Class<?> context) {
            List<ILabel> suggest = new ReversedIterator<>(handlers.get(Priority.SUGGEST)).stream()
                .flatMap(
                    h -> h.convert(labels, context)
                        .stream())
                .collect(Collectors.toList());
            List<ILabel> fallback = new ReversedIterator<>(handlers.get(Priority.FALLBACK)).stream()
                .flatMap(
                    h -> h.convert(labels, context)
                        .stream())
                .collect(Collectors.toList());
            return new Pair<>(suggest, fallback);
        }

        @FunctionalInterface
        public interface ConverterFunction {

            List<ILabel> convert(List<ILabel> a, Class<?> context);
        }
    }

    class RegistryEditor {

        private final ArrayList<Record> records = new ArrayList<>();

        private RegistryEditor() {}

        public void register(Supplier<IPicker> editor, String unlocalizedName, ILabel representation) {
            records.add(new Record(editor, "common.label." + unlocalizedName, representation));
        }

        public List<Record> getRecords() {
            return records;
        }

        public static class Record {

            public Supplier<IPicker> editor;
            public String localizeKey;
            public ILabel representation;

            public Record(Supplier<IPicker> editor, String localizeKey, ILabel representation) {
                this.editor = editor;
                this.localizeKey = localizeKey;
                this.representation = representation;
            }
        }
    }

    class LEmpty implements ILabel {

        public static final String IDENTIFIER = "empty";

        @Override
        public boolean matches(Object l) {
            return l == this;
        }

        @Override
        public void drawLabel(JecaGui gui, int xPos, int yPos, boolean center) {}

        private LEmpty() {}

        @Override
        public Object getRepresentation() {
            return null;
        }

        @Override
        public ILabel increaseAmount() {
            return this;
        }

        @Override
        public ILabel decreaseAmount() {
            return this;
        }

        @Override
        public ILabel multiply(float i) {
            return this;
        }

        @Override
        public boolean acceptPercent() {
            return false;
        }

        @Override
        public ILabel setPercent(boolean p) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isPercent() {
            return false;
        }

        @Override
        public long getAmount() {
            return 0;
        }

        @Override
        public ILabel setAmount(long amount) {
            return this;
        }

        @Override
        public String getAmountString(boolean round) {
            return "";
        }

        @Override
        public String getDisplayName() {
            return "";
        }

        @Override
        public void getToolTip(List<String> existing, boolean detailed) {}

        @Override
        public ILabel copy() {
            return this;
        }

        @Override
        public NBTTagCompound toNbt() {
            return new NBTTagCompound();
        }

        @Override
        public String getIdentifier() {
            return IDENTIFIER;
        }
    }

    abstract class Impl implements ILabel {

        public static final String KEY_AMOUNT = "amount";
        public static final String KEY_PERCENT = "percent";
        protected long amount;
        protected boolean percent;

        @Override
        public String toString() {
            return getDisplayName() + 'x' + getAmount();
        }

        public Impl(long amount, boolean percent) {
            this.amount = amount;
            this.percent = percent;
        }

        public Impl(Impl lsa) {
            amount = lsa.amount;
            percent = lsa.percent;
        }

        public Impl(NBTTagCompound nbt) {
            amount = nbt.getLong(KEY_AMOUNT);
            percent = nbt.getBoolean(KEY_PERCENT);
        }

        protected int getMultiplier() {
            return 1;
        }

        /**
         * A copy with no amount, which the calculator lists and never counts: GTNH gets these from the stacks of size 0
         * that GregTech's recipes give a circuit or a mold.
         */
        public static ILabel noAmount(ILabel label) {
            if (!(label instanceof Impl impl)) return label;
            Impl ret = impl.copy();
            ret.amount = 0;
            ret.percent = false;
            return ret;
        }

        @Override
        public void drawLabel(JecaGui gui, int xPos, int yPos, boolean center) {
            gui.push();
            gui.translate(center ? xPos - 8 : xPos, center ? yPos - 8 : yPos);
            drawLabel(gui);
            gui.pop();
        }

        protected abstract void drawLabel(JecaGui gui);

        @Override
        public ILabel increaseAmount() {
            int mul = getMultiplier();
            if (getAmount() == 1 && mul != 1) return setAmount(mul);
            else return setAmount(getAmount() + mul);
        }

        @Override
        public ILabel decreaseAmount() {
            if (getAmount() <= 0) {
                return ILabel.EMPTY;
            }
            if (getAmount() <= getMultiplier()) {
                return setAmount(1);
            } else {
                return setAmount(getAmount() - getMultiplier());
            }
        }

        @Override
        public int hashCode() {
            return (int) (amount ^ (percent ? 1 : 0));
        }

        protected static Merger.MergerFunction form(Class<?> a, Class<?> b, BiPredicate<ILabel, ILabel> p) {
            return (c, d) -> {
                if (a.isInstance(d) && b.isInstance(c)) {
                    ILabel tmp = c;
                    c = d;
                    d = tmp;
                }
                if (a.isInstance(c) && b.isInstance(d) && p.test(c, d)) {
                    long amountC = c.isPercent() ? c.getAmount() : Math.multiplyExact(c.getAmount(), 100);
                    long amountD = d.isPercent() ? d.getAmount() : Math.multiplyExact(d.getAmount(), 100);
                    long amount = Math.addExact(amountC, amountD);
                    long amountI = (amount > 0 ? Math.addExact(amount, 99) : Math.subtractExact(amount, 99)) / 100;
                    if (amount == 0) return EMPTY;
                    else if (amount > 0) return d.copy()
                        .setAmount(d.isPercent() ? amount : amountI);
                    else return c.copy()
                        .setAmount(c.isPercent() ? amount : amountI);
                } else return null;
            };
        }

        @Override
        public ILabel multiply(float i) {
            float amount = i * getAmount();
            if (amount > Long.MAX_VALUE) throw new ArithmeticException("Multiply overflow");
            return setAmount((long) amount);
        }

        @Override
        public void getToolTip(List<String> existing, boolean detailed) {
            if (detailed) {
                long amount = percent ? (getAmount() + 99) / 100 : getAmount();
                long stack = amount / 64;
                long remainder = amount % 64;
                boolean showStack = stack != 0;
                boolean showReminder = stack < 1000 && remainder != 0;
                String tip = "";
                if (showStack) tip += Utilities.cutNumber(stack, 5) + "x64";
                if (showStack && showReminder) tip += "+";
                if (showReminder) tip += Long.toString(remainder);
                existing.add(FORMAT_GREY + Utilities.I18n.get("label.common.amount", tip));
            }
        }

        @Override
        public long getAmount() {
            return amount;
        }

        @Override
        public ILabel setAmount(long amount) {
            if (amount == 0) return ILabel.EMPTY;
            this.amount = amount;
            return this;
        }

        @Override
        public NBTTagCompound toNbt() {
            NBTTagCompound nbt = new NBTTagCompound();
            nbt.setLong(KEY_AMOUNT, amount);
            if (percent) nbt.setBoolean(KEY_PERCENT, true);
            return nbt;
        }

        @Override
        public boolean acceptPercent() {
            return true;
        }

        public ILabel setPercent(boolean p) {
            if (p && !acceptPercent()) throw new UnsupportedOperationException();
            if (p && !percent) {
                amount *= 100;
                percent = true;
            } else if (!p && percent) {
                amount = (amount + 99) / 100;
                percent = false;
            }
            return this;
        }

        @Override
        public boolean isPercent() {
            return percent;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Impl && amount == ((Impl) obj).amount && matches(obj);
        }

        @Override
        @SuppressWarnings("IntegerDivisionInFloatingPointContext")
        public String getAmountString(boolean round) {
            if (getAmount() == 0) return "";
            else if (!percent) return Utilities.cutNumber(getAmount(), 5);
            else if (round) return Utilities.cutNumber((getAmount() + 99) / 100, 5);
            else return Utilities.cutNumber(getAmount(), 4) + "%";
        }

        @Override
        public abstract Impl copy();

        @Override
        public boolean matches(Object l) {
            return l instanceof Impl && percent == ((Impl) l).percent;
        }
    }
}
