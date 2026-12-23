package gtnhqol.justenoughcalculation.gui.guis.pickers;

import static gtnhqol.justenoughcalculation.gui.JecaGui.COLOR_TEXT_RED;
import static gtnhqol.justenoughcalculation.gui.JecaGui.COLOR_TEXT_WHITE;
import static gtnhqol.justenoughcalculation.gui.Resource.BTN_YES;
import static gtnhqol.justenoughcalculation.gui.Resource.ICN_TEXT;

import gtnhqol.justenoughcalculation.data.label.labels.LPlaceholder;
import gtnhqol.justenoughcalculation.gui.guis.IGui;
import gtnhqol.justenoughcalculation.gui.widgets.WButtonIcon;
import gtnhqol.justenoughcalculation.gui.widgets.WIcon;
import gtnhqol.justenoughcalculation.gui.widgets.WLabelScroll;
import gtnhqol.justenoughcalculation.gui.widgets.WLine;
import gtnhqol.justenoughcalculation.gui.widgets.WSearch;
import gtnhqol.justenoughcalculation.gui.widgets.WTextField;

/**
 * Author: towdium
 * Date: 17-9-29.
 */
public class PickerPlaceholder extends IPicker.Impl implements IGui {

    public PickerPlaceholder() {
        WLabelScroll scroll = new WLabelScroll(7, 69, 8, 5, false).setLabels(LPlaceholder.getRecent())
            .setLsnrLeftClick(
                (i, v) -> notifyLsnr(
                    i.get(v)
                        .getLabel()));
        WTextField create = new WTextField(26, 7, 69).setListener(
            i -> i.setColor(
                i.getText()
                    .equals("") ? COLOR_TEXT_RED : COLOR_TEXT_WHITE));
        add(new WIcon(7, 45, 20, 20, ICN_TEXT, "common.search"));
        add(new WIcon(7, 7, 20, 20, ICN_TEXT, "placeholder.create"));
        add(new WSearch(26, 45, 90, scroll));
        add(new WLine(36));
        add(
            new WButtonIcon(95, 7, 20, 20, BTN_YES, "common.confirm").setListener(
                i -> {
                    if (!create.getText()
                        .equals("")) callback.accept(new LPlaceholder(create.getText(), 1));
                }));
        add(scroll, create);
    }
}
