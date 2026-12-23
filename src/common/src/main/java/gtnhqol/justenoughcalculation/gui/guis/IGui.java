package gtnhqol.justenoughcalculation.gui.guis;

import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.gui.widgets.IContainer;
import gtnhqol.justenoughcalculation.gui.widgets.IWidget;

/**
 * Author: Towdium
 * Date: 18-9-25
 */
public interface IGui extends IContainer {

    default void onVisible(JecaGui gui) {}

    default boolean acceptsTransfer() {
        return false;
    }

    default boolean acceptsLabel() {
        return false;
    }

    void setOverlay(IWidget w);
}
