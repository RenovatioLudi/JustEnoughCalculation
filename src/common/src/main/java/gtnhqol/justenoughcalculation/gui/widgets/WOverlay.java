package gtnhqol.justenoughcalculation.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;

import gtnhqol.justenoughcalculation.gui.JecaGui;

/**
 * Author: Towdium
 * Date: 16/02/19
 */
public class WOverlay extends WContainer {

    @Override
    public boolean onKeyPressed(JecaGui gui, char ch, int code) {
        if (super.onKeyPressed(gui, ch, code)) return true;
        if (code == InputConstants.KEY_ESCAPE) {
            gui.root.setOverlay(null);
            return true;
        } else return false;
    }

    @Override
    public boolean onMouseClicked(JecaGui gui, int xMouse, int yMouse, int button) {
        if (!super.onMouseClicked(gui, xMouse, yMouse, button)) gui.root.setOverlay(null);
        return true;
    }

    @Override
    public boolean onMouseScroll(JecaGui gui, int xMouse, int yMouse, int diff) {
        if (!super.onMouseScroll(gui, xMouse, yMouse, diff)) gui.root.setOverlay(null);
        return true;
    }

    @Override
    public boolean onDraw(JecaGui gui, int mouseX, int mouseY) {
        gui.push();
        gui.above();
        super.onDraw(gui, mouseX, mouseY);
        gui.pop();
        return false;
    }
}
