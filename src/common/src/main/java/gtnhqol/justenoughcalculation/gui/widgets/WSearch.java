package gtnhqol.justenoughcalculation.gui.widgets;

import static gtnhqol.justenoughcalculation.gui.JecaGui.COLOR_TEXT_RED;
import static gtnhqol.justenoughcalculation.gui.JecaGui.COLOR_TEXT_WHITE;

/**
 * Author: towdium
 * Date: 17-9-28.
 */
public class WSearch extends WTextField {

    ISearchable[] lss;

    public WSearch(int xPos, int yPos, int xSize, ISearchable... lss) {
        super(xPos, yPos, xSize);
        this.lss = lss;
    }

    @Override
    protected void notifyLsnr() {
        super.notifyLsnr();
        refresh();
    }

    public void refresh() {
        boolean b = false;
        for (ISearchable i : lss) if (i.setFilter(getText())) b = true;
        setColor(b ? COLOR_TEXT_WHITE : COLOR_TEXT_RED);
    }
}
