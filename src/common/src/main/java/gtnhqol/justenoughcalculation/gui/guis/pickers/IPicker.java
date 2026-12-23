package gtnhqol.justenoughcalculation.gui.guis.pickers;

import java.util.function.Consumer;

import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.guis.Gui;
import gtnhqol.justenoughcalculation.gui.guis.IGui;

/**
 * Author: towdium
 * Date: 17-9-28.
 */
public interface IPicker extends IGui {

    IPicker setCallback(Consumer<ILabel> callback);

    class Impl extends Gui implements IPicker {

        protected Consumer<ILabel> callback;

        @Override
        public Impl setCallback(Consumer<ILabel> callback) {
            this.callback = callback;
            return this;
        }

        protected void notifyLsnr(ILabel l) {
            if (callback != null && l != ILabel.EMPTY) callback.accept(l);
        }
    }
}
