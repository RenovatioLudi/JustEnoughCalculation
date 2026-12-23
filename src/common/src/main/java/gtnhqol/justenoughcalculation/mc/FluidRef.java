package gtnhqol.justenoughcalculation.mc;

import com.google.gson.JsonElement;
import net.minecraft.world.level.material.Fluid;

/** A fluid, an amount in mB and its data, standing in for Forge's FluidStack. */
public record FluidRef(Fluid fluid, long amount, JsonElement data) {
}
