package gtnhqol.justenoughcalculation.gui.guis.pickers;

import static gtnhqol.justenoughcalculation.gui.Resource.*;

import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.label.labels.LItemStack;
import gtnhqol.justenoughcalculation.gui.guis.IGui;
import gtnhqol.justenoughcalculation.gui.widgets.WButton;
import gtnhqol.justenoughcalculation.gui.widgets.WButtonIcon;
import gtnhqol.justenoughcalculation.gui.widgets.WLabel;

/**
 * Author: Towdium
 * Date: 18-9-18
 */
public class PickerItemStack extends IPicker.Impl implements IGui {

    WLabel label = new WLabel(7, 7, 20, 20, true).setLsnrUpdate((i, v) -> update(v));
    WButton bConfirm = new WButtonIcon(149, 7, 20, 20, BTN_YES, "item_stack.confirm")
        .setListener(i -> callback.accept(label.getLabel()));
    WButton bNbtN = new WButtonIcon(49, 7, 20, 20, BTN_NBT_N, "item_stack.nbt_normal").setListener(i -> setFNbt(true));
    WButton bNbtF = new WButtonIcon(49, 7, 20, 20, BTN_NBT_F, "item_stack.nbt_fuzzy").setListener(i -> setFNbt(false));
    WButton bMetaN = new WButtonIcon(30, 7, 20, 20, BTN_META_N, "item_stack.meta_normal")
        .setListener(i -> setFMeta(true));
    WButton bMetaF = new WButtonIcon(30, 7, 20, 20, BTN_META_F, "item_stack.meta_fuzzy")
        .setListener(i -> setFMeta(false));
    ILabel raw = ILabel.EMPTY;
    boolean fMeta, fNbt, fCap = false;

    public PickerItemStack() {
        add(label, bConfirm);
        update(ILabel.EMPTY);
    }

    @Override
    public boolean acceptsLabel() {
        return true;
    }

    public void update(ILabel l) {
        raw = l;
        setFMeta(false);
        setFNbt(false);
        boolean b = l == ILabel.EMPTY;
        bNbtN.setDisabled(b);
        bMetaN.setDisabled(b);
        bConfirm.setDisabled(b);
    }

    private void setFNbt(boolean b) {
        setF(b, bNbtN, bNbtF, () -> fNbt = b);
    }

    private void setFMeta(boolean b) {
        setF(b, bMetaN, bMetaF, () -> fMeta = b);
    }

    private void setF(boolean b, WButton be, WButton bd, Runnable r) {
        remove(be, bd);
        if (b) add(bd);
        else add(be);
        r.run();
        if (raw instanceof LItemStack) {
            LItemStack lis = (LItemStack) raw;
            label.setLabel(
                lis.copy()
                    .setFMeta(fMeta)
                    .setFNbt(fNbt));
        }
    }
}
