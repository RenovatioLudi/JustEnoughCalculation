package gtnhqol.justenoughcalculation.gui.widgets;

import static java.lang.String.join;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.utils.Utilities;
import gtnhqol.justenoughcalculation.utils.Utilities.I18n;
import gtnhqol.justenoughcalculation.utils.wrappers.Pair;

/**
 * Author: towdium
 * Date: 17-9-16.
 */
public abstract class WTooltip implements IWidget {

    public String name;
    protected Utilities.Timer timer = new Utilities.Timer();

    public WTooltip(String name) {
        this.name = name;
    }

    @Override
    public boolean onDraw(JecaGui gui, int xMouse, int yMouse) {
        if (name != null) timer.setState(mouseIn(xMouse, yMouse));
        return false;
    }

    @Override
    public boolean onTooltip(JecaGui gui, int xMouse, int yMouse, List<String> tooltip) {
        if (timer.getTime() > 500) {
            List<Pair<String, Boolean>> suffix = getSuffix().stream()
                .map(s -> I18n.search(s.isEmpty() ? join(".", "gui", name) : join(".", "gui", name, s)))
                .collect(Collectors.toList());
            String str = suffix.stream()
                .filter(p -> p.two)
                .findFirst()
                .map(p -> p.one)
                .orElse(JecaGui.ALWAYS_TOOLTIP ? suffix.get(0).one : null);
            if (str != null) Collections.addAll(tooltip, str.split("\n"));
        }
        return false;
    }

    protected List<String> getSuffix() {
        return Collections.singletonList("");
    }

    public abstract boolean mouseIn(int xMouse, int yMouse);
}
