package gtnhqol.justenoughcalculation.utils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.text.BreakIterator;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import gtnhqol.justenoughcalculation.mc.Mc;
import gtnhqol.justenoughcalculation.mc.Platform;
import gtnhqol.justenoughcalculation.nbt.NBTTagCompound;
import gtnhqol.justenoughcalculation.utils.wrappers.Pair;
import org.apache.commons.lang3.StringEscapeUtils;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

/** Port of JEC's Utilities. */
public class Utilities {

    public static char[] suffix = new char[] { 'K', 'M', 'B', 'G', 'T', 'P' };
    public static DecimalFormat[] format = new DecimalFormat[] { new DecimalFormat("#."), new DecimalFormat("#.#"),
        new DecimalFormat("#.##"), new DecimalFormat("#.###"), new DecimalFormat("#.####") };

    public static String cutNumber(float f, int size) {
        BiFunction<Float, Integer, String> form = (fl, len) -> format[len - 1 - (int) Math.log10(fl)].format(fl);
        int scale = (int) Math.log10(f) / 3;
        if (scale == 0) return form.apply(f, size);
        else return form.apply(f / (float) Math.pow(1000, scale), size - 1) + suffix[scale - 1];
    }

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static <T> Stream<T> stream(Optional<T> o) {
        return o.map(Stream::of)
            .orElse(Stream.empty());
    }

    public static <T> Supplier<T> fake(Runnable r) {
        return () -> {
            r.run();
            return null;
        };
    }

    public static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    // MOD NAME

    public static String getModName(Item item) {
        return getModName(Mc.namespace(Mc.id(item)));
    }

    public static String getModName(Fluid fluid) {
        return getModName(Mc.namespace(Mc.id(fluid)));
    }

    private static String getModName(String id) {
        return id.equals("minecraft") ? "Minecraft" : Platform.instance.modName(id);
    }

    public static boolean hasPlayer() {
        return ClientUtils.mc().player != null;
    }

    /** A chat line of the mod's own lang file, shown only to this player. */
    public static void addChatMessage(String key, Object... args) {
        LocalPlayer player = ClientUtils.mc().player;
        if (player != null) say(player, Component.translatable(JustEnoughCalculation.MODID + "." + key, args));
    }

    public static void say(LocalPlayer player, Component line) {
        //#if <=1.21.1
        player.displayClientMessage(line, false);
        //#else
        player.sendSystemMessage(line);
        //#endif
    }

    public static void addChatMessage(ChatMessage cm) {
        addChatMessage(cm.key);
    }

    public enum ChatMessage {

        MAX_LOOP("chat.max_loop"),
        RECIPE_TRANSFER_ERROR("chat.recipe_transfer_error");

        final String key;

        ChatMessage(String key) {
            this.key = key;
        }
    }

    public static class Relation<K, V> {

        public HashMap<Pair<K, K>, V> data = new HashMap<>();

        public void put(K a, K b, V v) {
            Pair<K, K> pair = new Pair<>(a, b);
            V tmp = data.get(pair);
            data.put(tmp == null ? new Pair<>(b, a) : pair, v);
        }

        public V get(K a, K b) {
            V ret = data.get(new Pair<>(a, b));
            if (ret == null) ret = data.get(new Pair<>(b, a));
            return ret;
        }
    }

    public static class Timer {

        long time = System.currentTimeMillis();
        boolean running = false;

        public void setState(boolean b) {
            if (!b && running) running = false;
            if (b && !running) {
                running = true;
                time = System.currentTimeMillis();
            }
        }

        public long getTime() {
            return running ? System.currentTimeMillis() - time : 0;
        }
    }

    @SuppressWarnings("UnusedReturnValue")
    public static class Circulator {

        int total, current;

        public Circulator(int total) {
            this(total, 0);
        }

        public Circulator(int total, int current) {
            this.total = total;
            this.current = current;
        }

        public int next() {
            return current + 1 == total ? 0 : current + 1;
        }

        public int prev() {
            return current == 0 ? total - 1 : current - 1;
        }

        public Circulator move(int steps) {
            current += steps;
            if (current < 0) current += (total - current - 1) / total * total;
            else current = current % total;
            return this;
        }

        public int current() {
            return current;
        }

        public Circulator set(int index) {
            if (index >= 0 && index < total) current = index;
            else throw new RuntimeException(String.format("Expected: [0, %d), given: %d.", total, index));
            return this;
        }

        public Circulator copy() {
            return new Circulator(total).set(current);
        }
    }

    public static class ReversedIterator<T> implements Iterator<T> {

        ListIterator<T> i;

        public ReversedIterator(List<T> l) {
            i = l.listIterator(l.size());
        }

        public ReversedIterator(ListIterator<T> i) {
            while (i.hasNext()) i.next();
            this.i = i;
        }

        @Override
        public boolean hasNext() {
            return i.hasPrevious();
        }

        @Override
        public T next() {
            return i.previous();
        }

        public Stream<T> stream() {
            return StreamSupport.stream(Spliterators.spliteratorUnknownSize(this, Spliterator.ORDERED), false);
        }
    }

    public static class I18n {

        public static boolean contains(String s1, String s2) {
            return s1.contains(s2);
        }

        public static Pair<String, Boolean> search(String translateKey, Object... parameters) {
            Pair<String, Boolean> ret = new Pair<>(null, null);
            translateKey = JustEnoughCalculation.MODID + "." + translateKey;
            ret.two = Language.getInstance()
                .has(translateKey);
            String buffer = net.minecraft.client.resources.language.I18n.get(translateKey, parameters);
            ret.one = StringEscapeUtils.unescapeJava(buffer)
                .replace("\t", "    ");
            return ret;
        }

        public static String get(String translateKey, Object... parameters) {
            return search(translateKey, parameters).one;
        }

        public static List<String> wrap(String s, int width) {
            return new TextWrapper().wrap(
                s,
                ClientUtils.mc()
                    .getLanguageManager()
                    .getSelected(),
                i -> ClientUtils.mc().font.width(String.valueOf(i)),
                width);
        }

        static class TextWrapper {

            

            String str;
            BreakIterator it;
            List<String> temp = new ArrayList<>();
            Function<Character, Integer> func;
            int start, end, section, space, cursor, width;

            private void cut() {
                char c = str.charAt(cursor);
                if (c == '\f') cursor++;
                temp.add(str.substring(start, cursor));
                if (c == ' ' || c == '　' || c == '\n') cursor++;
                start = cursor;
                end = cursor;
                space = width;
                section = func.apply(str.charAt(cursor));
            }

            private void move() {
                temp.add(str.substring(start, end));
                start = end;
                space = width;
            }

            private List<String> wrap(String s, String languageCode, Function<Character, Integer> func, int width) {
                Locale l = getLocaleFromString(languageCode);
                temp.clear();
                start = 0;
                end = 0;
                cursor = 0;
                space = width;
                str = s;
                it = BreakIterator.getLineInstance(l);
                it.setText(s);
                this.width = width;
                this.func = func;
                for (int i = it.next(); i != BreakIterator.DONE; i = it.next()) {
                    for (cursor = end; cursor < i; cursor++) {
                        char ch = str.charAt(cursor);
                        section += func.apply(str.charAt(cursor));
                        if (ch == '\n' || ch == '\f') cut();
                        else if (section > space) {
                            if (start == end) cut();
                            else move();
                        }
                    }
                    space -= section;
                    section = 0;
                    end = cursor;
                }
                move();
                return temp;
            }
        }
    }

    public static class Recent<T> {

        LinkedList<T> data = new LinkedList<>();
        BiPredicate<T, T> tester;
        int limit;

        public Recent(BiPredicate<T, T> tester, int limit) {
            this.tester = tester;
            this.limit = limit;
        }

        public Recent(int limit) {
            this.limit = limit;
        }

        public boolean push(T obj, boolean replace) {
            if (replace) data.pop();
            boolean ret = data.removeIf(t -> tester != null ? tester.test(t, obj) : t.equals(obj));
            data.addFirst(obj);
            if (data.size() > limit) data.removeLast();
            return ret;
        }

        public List<T> toList() {
            return new ArrayList<>(data);
        }

        public void clear() {
            data.clear();
        }

        public int size() {
            return data.size();
        }
    }

    public static class Json {

        public static NBTTagCompound read(File f) {
            if (!f.isFile()) return null;
            try {
                return read(Files.readString(f.toPath(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                JustEnoughCalculation.LOGGER.error("Failed to read " + f, e);
                return null;
            }
        }

        public static NBTTagCompound read(String s) {
            try {
                JsonElement element = JsonParser.parseString(s);
                if (element.isJsonObject()) return new NBTTagCompound(element.getAsJsonObject());
            } catch (JsonParseException e) {
                JustEnoughCalculation.LOGGER.error("Failed to load json to nbt", e);
            }
            return null;
        }

        public static void write(NBTTagCompound nbt, File f) {
            try {
                Files.createDirectories(f.toPath()
                    .getParent());
                Files.writeString(f.toPath(), write(nbt), StandardCharsets.UTF_8);
            } catch (IOException | InvalidPathException e) { // a group name Windows cannot use as a file name
                JustEnoughCalculation.LOGGER.error("Failed to write " + f, e);
            }
        }

        public static String write(NBTTagCompound nbt) {
            return nbt.json()
                .toString();
        }
    }

    public static Locale getLocaleFromString(String languageCode) {
        String[] parts = languageCode.split("_", -1);
        if (parts.length == 1) return new Locale(parts[0]);
        else if (parts.length == 2 || (parts.length == 3 && parts[2].startsWith("#")))
            return new Locale(parts[0], parts[1]);
        else return new Locale(parts[0], parts[1], parts[2]);
    }
}
