package gtnhqol.justenoughcalculation.mc;

import com.google.gson.JsonElement;
import java.nio.file.Path;

import net.minecraft.world.level.material.Fluid;
//#if <=1.21.1
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//#endif

/** What only the loader knows. Each loader module sets {@link #instance} before anything else runs. */
public abstract class Platform {

    public static Platform instance;

    public abstract Path configDir();

    public abstract boolean isLoaded(String modId);

    /** The mod's display name, or the id when no such mod is there. */
    public abstract String modName(String modId);

    public abstract String fluidName(Fluid fluid);

    /** The extra data of the recipe viewer's fluid ingredient (NBT, or data components), or null. */
    public abstract JsonElement fluidData(Object ingredient);

    //#if <=1.21.1
    /** The flowing texture of a fluid (the still one if it has none) and its tint. The sprite may be null. */
    public abstract FluidSprite fluidSprite(Fluid fluid);

    public record FluidSprite(TextureAtlasSprite sprite, int color) {
    }
    //#endif
}
