package gtnhqol.justenoughcalculation.gui.guis.pickers;

import static gtnhqol.justenoughcalculation.gui.Resource.ICN_TEXT;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluids;

import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.data.label.labels.LFluidStack;
import gtnhqol.justenoughcalculation.data.label.labels.LOreDict;
import gtnhqol.justenoughcalculation.gui.Draw;
import gtnhqol.justenoughcalculation.gui.guis.IGui;
import gtnhqol.justenoughcalculation.gui.widgets.WIcon;
import gtnhqol.justenoughcalculation.gui.widgets.WLabelScroll;
import gtnhqol.justenoughcalculation.gui.widgets.WSearch;
import gtnhqol.justenoughcalculation.mc.Mc;

/**
 * Author: towdium
 * Date: 17-9-28.
 */
public class PickerSimple extends IPicker.Impl implements IGui {

    /**
     * @param labels label to be displayed for selection
     */
    public PickerSimple(List<ILabel> labels) {
        WLabelScroll ls = new WLabelScroll(7, 33, 8, 7, false).setLabels(labels)
            .setLsnrLeftClick(
                (i, v) -> notifyLsnr(
                    i.get(v)
                        .getLabel()));
        add(new WIcon(7, 7, 20, 20, ICN_TEXT, "common.search"));
        add(new WSearch(26, 7, 90, ls));
        add(ls);
    }

    public static class FluidStack extends PickerSimple {

        public FluidStack() {
            super(
                BuiltInRegistries.FLUID.stream()
                    // one entry a fluid: the flowing forms are registered too
                    .filter(fluid -> fluid != Fluids.EMPTY && fluid.defaultFluidState().isSource())
                    .filter(Draw::hasPicture)
                    // GTNH lists lava before water; vanilla registers them the other way round
                    .sorted(Comparator.comparingInt(fluid -> fluid == Fluids.LAVA ? 0 : 1))
                    .map(fluid -> new LFluidStack(1000, fluid))
                    .collect(Collectors.toList()));
        }
    }

    public static class OreDict extends PickerSimple {

        public OreDict() {
            super(generate());
        }

        static List<ILabel> generate() {
            return Mc.tagNames()
                .stream()
                .filter(
                    i -> !Mc.tagEntries(i)
                        .isEmpty())
                .map(LOreDict::new)
                .collect(Collectors.toList());
        }
    }
}
