package gtnhqol.justenoughcalculation.utils;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Port of JEC's ClientUtils, and the client calls that differ between Minecraft versions. */
public class ClientUtils {

    // the number pad keys 1.20.1 to 26.4 have no constant for (GLFW codes before 26.3, SDL scancodes after)
    //#if >=26.3
    public static final int KEY_NUMPAD_DIVIDE = 84;
    public static final int KEY_NUMPAD_SUBTRACT = 86;
    public static final int KEY_NUMPAD_DECIMAL = 99;
    //#else
    public static final int KEY_NUMPAD_DECIMAL = 330;
    public static final int KEY_NUMPAD_DIVIDE = 331;
    public static final int KEY_NUMPAD_SUBTRACT = 333;
    //#endif

    public static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static void playClickSound(float pitchIn) {
        //#if >=26.4
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitchIn, 0.25f));
        //#else
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitchIn));
        //#endif
    }

    public static Screen screen() {
        //#if >=26.2
        return mc().gui.screen();
        //#else
        return mc().screen;
        //#endif
    }

    public static void setScreen(Screen screen) {
        //#if >=26.2
        mc().gui.setScreen(screen);
        //#else
        mc().setScreen(screen);
        //#endif
    }

    /** The mouse in GUI coordinates. */
    public static double mouseX() {
        Window window = mc().getWindow();
        //#if >=26.1.2
        return mc().mouseHandler.getScaledXPos(window);
        //#else
        return mc().mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        //#endif
    }

    public static double mouseY() {
        Window window = mc().getWindow();
        //#if >=26.1.2
        return mc().mouseHandler.getScaledYPos(window);
        //#else
        return mc().mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        //#endif
    }

    public static boolean isKeyDown(int code) {
        //#if >=26.3
        return InputConstants.isKeyDown(code);
        //#elif >=26.1.2
        return InputConstants.isKeyDown(mc().getWindow(), code);
        //#else
        return InputConstants.isKeyDown(mc().getWindow().getWindow(), code);
        //#endif
    }

    public static boolean shiftDown() {
        return isKeyDown(InputConstants.KEY_LSHIFT) || isKeyDown(InputConstants.KEY_RSHIFT);
    }

    public static boolean ctrlDown() {
        return isKeyDown(InputConstants.KEY_LCONTROL) || isKeyDown(InputConstants.KEY_RCONTROL);
    }

    public static String getClipboard() {
        return mc().keyboardHandler.getClipboard();
    }

    public static void setClipboard(String s) {
        mc().keyboardHandler.setClipboard(s);
    }

    /** A mouse button as 1.7.10 numbered it: 0 left, 1 right, 2 middle. SDL, from 26.3, numbers them 1, 3, 2. */
    public static int button(int raw) {
        if (raw == InputConstants.MOUSE_BUTTON_LEFT) return 0;
        if (raw == InputConstants.MOUSE_BUTTON_RIGHT) return 1;
        if (raw == InputConstants.MOUSE_BUTTON_MIDDLE) return 2;
        return raw;
    }
}
