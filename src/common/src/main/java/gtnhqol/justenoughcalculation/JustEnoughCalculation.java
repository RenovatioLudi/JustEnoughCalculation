package gtnhqol.justenoughcalculation;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import gtnhqol.justenoughcalculation.data.Controller;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.label.labels.LPlaceholder;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import gtnhqol.justenoughcalculation.utils.Utilities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

/**
 * The shared part of the mod. The loader modules (fabric/, neoforge/, and forge/ for 1.20.1) set
 * {@link gtnhqol.justenoughcalculation.mc.Platform#instance}, call these hooks and pass the screen's input to
 * {@link JecaGui}.
 */
public final class JustEnoughCalculation {

    public static final String MODID = "justenoughcalculation";
    public static final String NAME = "Just Enough Calculation";
    public static final Logger LOGGER = LogUtils.getLogger();

    private JustEnoughCalculation() {
    }

    /** Called once from the loader's client entry point. */
    public static void init() {
        ILabel.initServer();
        ILabel.initClient();
    }

    /** GTNH's two keys, unbound by default; the loader registers them. */
    //#if >=26.1.2
    public static void createKeys(KeyMapping.Category category) {
    //#else
    public static void createKeys(String category) {
    //#endif
        JecaGui.keyOpenGuiCraft = key(MODID + ".key.gui_craft", category);
        JecaGui.keyOpenGuiMath = key(MODID + ".key.gui_math", category);
    }

    //#if >=26.3
    private static KeyMapping key(String name, KeyMapping.Category category) {
        return new KeyMapping(name, InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category);
    }
    //#elif >=26.1.2
    private static KeyMapping key(String name, KeyMapping.Category category) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category);
    }
    //#else
    private static KeyMapping key(String name, String category) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category);
    }
    //#endif

    public static void onClientTick() {
        JecaGui.onTick();
    }

    /** A world or server was joined: the records hold items, which need its registries. */
    public static void onJoin() {
        Controller.loadFromLocal();
    }

    public static void onLeave() {
        Controller.writeToLocal();
        LPlaceholder.onLogOut();
    }

    /** {@code /jeca}, a client command. */
    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("jeca")
                .executes(c -> help())
                .then(LiteralArgumentBuilder.<S>literal("craft").executes(c -> {
                    JecaGui.openGuiCraft(true);
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("help").executes(c -> help()))
                .then(LiteralArgumentBuilder.<S>literal("math").executes(c -> {
                    JecaGui.openGuiMath(true);
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("state").executes(c -> {
                    say(Component.translatable(MODID + ".command.state.inactive"));
                    return 1;
                }));
    }

    private static int help() {
        say(Component.translatable(MODID + ".command.help.list"));
        for (String usage : new String[] { "/jeca craft", "/jeca [help]", "/jeca math", "/jeca state" })
            say(Component.literal(usage));
        return 1;
    }

    private static void say(Component line) {
        LocalPlayer player = ClientUtils.mc().player;
        if (player != null) Utilities.say(player, line);
    }
}
