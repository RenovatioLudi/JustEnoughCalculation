package gtnhqol.justenoughcalculation.gui.widgets;

import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.Resource;

/**
 * Author: towdium
 * Date: 17-9-16.
 */
public class WButtonIcon extends WButton {

    protected Resource rNormal, rFocused, rDisabled;

    public WButtonIcon(int xPos, int yPos, int xSize, int ySize, Resource.ResourceGroup res, String name) {
        this(xPos, yPos, xSize, ySize, res.normal, res.focused, res.disabled, name);
    }

    public WButtonIcon(int xPos, int yPos, int xSize, int ySize, Resource.ResourceGroup res) {
        this(xPos, yPos, xSize, ySize, res.normal, res.focused, res.disabled, null);
    }

    private WButtonIcon(int xPos, int yPos, int xSize, int ySize, Resource normal, Resource focused,
        Resource disabled, String name) {
        super(xPos, yPos, xSize, ySize, name);
        this.rNormal = normal;
        this.rFocused = focused;
        this.rDisabled = disabled;
    }

    @Override
    public boolean onDraw(JecaGui gui, int xMouse, int yMouse) {
        boolean ret = super.onDraw(gui, xMouse, yMouse);
        Resource r = disabled ? rDisabled : (mouseIn(xMouse, yMouse) ? rFocused : rNormal);
        if (r != null) {
            int x = xPos + (xSize - r.getXSize() + 1) / 2;
            int y = yPos + (ySize - r.getYSize() + 1) / 2;
            gui.drawResource(r, x, y);
        }
        return ret;
    }
}
