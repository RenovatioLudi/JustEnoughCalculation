package gtnhqol.justenoughcalculation.gui.widgets;

import static gtnhqol.justenoughcalculation.gui.Resource.WGT_PAGER_F;
import static gtnhqol.justenoughcalculation.gui.Resource.WGT_PANEL_N;

import java.util.List;

import gtnhqol.justenoughcalculation.data.label.ILabel.RegistryEditor.Record;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.Resource;

/**
 * Author: towdium
 * Date: 17-9-16.
 */
public class WPage extends WTooltip {

    protected int index;
    protected Record record;
    protected boolean focused;
    protected ListenerAction<? super WPage> listener;

    public WPage(int index, Record record, boolean focused) {
        super(record.localizeKey);
        this.index = index;
        this.record = record;
        this.focused = focused;
    }

    @Override
    public boolean onDraw(JecaGui gui, int xMouse, int yMouse) {
        Resource resource = focused ? WGT_PAGER_F : WGT_PANEL_N;
        gui.drawResourceContinuous(resource, index * 24 + 3, -21, 24, 25, 4, 4, 4, 4);
        record.representation.drawLabel(gui, index * 24 + 7, -17, false);
        super.onDraw(gui, xMouse, yMouse);
        return false;
    }

    @Override
    public boolean onTooltip(JecaGui gui, int xMouse, int yMouse, List<String> tooltip) {
        return super.onTooltip(gui, xMouse, yMouse, tooltip) || mouseIn(xMouse, yMouse);
    }

    @Override
    public boolean onMouseClicked(JecaGui gui, int xMouse, int yMouse, int button) {
        if (mouseIn(xMouse, yMouse) && listener != null && !focused) {
            listener.invoke(this);
            return true;
        } else return false;
    }

    @Override
    public boolean mouseIn(int xMouse, int yMouse) {
        return JecaGui.mouseIn(index * 24, -21, 24, 21, xMouse, yMouse);
    }

    public WPage setListener(ListenerAction<? super WPage> r) {
        listener = r;
        return this;
    }
}
