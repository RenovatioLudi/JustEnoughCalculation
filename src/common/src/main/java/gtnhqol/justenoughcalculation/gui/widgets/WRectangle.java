package gtnhqol.justenoughcalculation.gui.widgets;

import gtnhqol.justenoughcalculation.gui.JecaGui;

/**
 * Author: towdium
 * Date: 17-8-22.
 */
public class WRectangle implements IWidget {

    public int xPos, yPos, xSize, ySize, color;

    public WRectangle(int xPos, int yPos, int xSize, int ySize, int color) {
        this.xPos = xPos;
        this.yPos = yPos;
        this.xSize = xSize;
        this.ySize = ySize;
        this.color = color;
    }

    @Override
    public boolean onDraw(JecaGui gui, int xMouse, int yMouse) {
        gui.drawRectangle(xPos, yPos, xSize, ySize, color);
        return false;
    }
}
