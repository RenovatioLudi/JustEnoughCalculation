package gtnhqol.justenoughcalculation.gui.guis;

import java.util.function.Consumer;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.guis.pickers.IPicker;
import gtnhqol.justenoughcalculation.gui.widgets.WContainer;
import gtnhqol.justenoughcalculation.gui.widgets.WHelp;
import gtnhqol.justenoughcalculation.gui.widgets.WPage;
import gtnhqol.justenoughcalculation.gui.widgets.WPanel;
import gtnhqol.justenoughcalculation.utils.wrappers.Wrapper;

/**
 * Author: towdium
 * Date: 17-9-14.
 */
@SuppressWarnings("UnstableApiUsage")
public class GuiLabel extends Gui {

    WContainer container = new WContainer();
    IPicker current;
    Consumer<ILabel> callback;
    LoadingCache<Integer, IPicker> cache = CacheBuilder.newBuilder()
        .build(new CacheLoader<Integer, IPicker>() {

            @Override
            public IPicker load(Integer i) {
                ILabel.RegistryEditor.Record record = ILabel.EDITOR.getRecords()
                    .get(i);
                return record.editor.get()
                    .setCallback(callback);
            }
        });

    public GuiLabel(Consumer<ILabel> callback) {
        this.callback = callback;
        ILabel.initEditor();
        Wrapper<Integer> index = new Wrapper<>(0);
        ILabel.EDITOR.getRecords()
            .forEach(r -> {
                int i = index.value;
                add(new WPage(i, r, false).setListener(j -> refresh(i)));
                index.value += 1;
            });
        add(new WHelp("label"), new WPanel());
        add(container);
        refresh(0);
    }

    @Override
    public boolean acceptsLabel() {
        return current.acceptsLabel();
    }

    protected void refresh(int index) {
        container.clear();
        current = cache.getUnchecked(index);
        container.add(current);
        container.add(
            new WPage(
                index,
                ILabel.EDITOR.getRecords()
                    .get(index),
                true));
    }
}
