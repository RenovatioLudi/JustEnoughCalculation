package gtnhqol.justenoughcalculation.gui;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//#if >=26.1.2
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * Draws text smoothed as GTNH draws it (see {@link TextRaster}). Where the font's pixels land exactly on screen pixels,
 * upright text looks the same either way and the game's own drawing is used; italic text, and text that starts between
 * two pixels, goes through here. So does nothing this class cannot read: another alphabet, the unicode font, or a pack
 * with other glyph widths.
 */
public final class SmoothText {

    //#if >=26.1.2
    private static final Identifier FONT = Identifier.withDefaultNamespace("textures/font/ascii.png");
    //#elif >=1.21.1
    private static final ResourceLocation FONT = ResourceLocation.withDefaultNamespace("textures/font/ascii.png");
    //#else
    private static final ResourceLocation FONT = new ResourceLocation("minecraft", "textures/font/ascii.png");
    //#endif

    private record Key(String text, int rgb, boolean shadow, double scale, double phaseX, double phaseY) {
    }

    private static final Map<Key, int[]> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, int[]> eldest) {
            return size() > 512;
        }
    };

    private static TextRaster.Sheet sheet;
    private static boolean loaded;

    private SmoothText() {
    }

    /** Drops the font sheet and everything drawn from it: resource packs may have changed. */
    public static void forget() {
        loaded = false;
        sheet = null;
        CACHE.clear();
    }

    /**
     * Draws the text at {@code x, y} of the current pose, or returns false to leave it to the game.
     *
     * @param width the width the game measures for it, which must match the font sheet's
     */
    //#if >=26.1.2
    static boolean draw(GuiGraphicsExtractor graphics, String value, int x, int y, int rgb, boolean shadow, int width) {
        var matrix = graphics.pose();
        double sx = matrix.m00();
        double sy = matrix.m11();
        double tx = matrix.m20();
        double ty = matrix.m21();
        boolean turned = matrix.m01() != 0 || matrix.m10() != 0;
    //#else
    static boolean draw(GuiGraphics graphics, String value, int x, int y, int rgb, boolean shadow, int width) {
        var matrix = graphics.pose().last().pose();
        double sx = matrix.m00();
        double sy = matrix.m11();
        double tx = matrix.m30();
        double ty = matrix.m31();
        boolean turned = matrix.m01() != 0 || matrix.m10() != 0;
    //#endif
        if (value.isEmpty() || turned || sx <= 0 || Math.abs(sx - sy) > 1.0E-4) return false;

        Minecraft minecraft = Minecraft.getInstance();
        double guiScale = minecraft.getWindow().getGuiScale();
        // to eighths of a pixel, which drops the small shift that settles ties for the game's own drawing
        double scale = snap(sx * guiScale);
        double originX = snap((tx + sx * x) * guiScale);
        double originY = snap((ty + sy * y) * guiScale);
        boolean italic = value.contains("§o");
        if (!italic && whole(scale) && whole(originX) && whole(originY)) return false;

        TextRaster.Sheet glyphs = sheet(minecraft);
        if (glyphs == null) return false;
        TextRaster.Line line = TextRaster.parse(glyphs, value, rgb & 0xFFFFFF);
        if (line == null || line.width() != width) return false;

        double pixelX = Math.floor(originX);
        double pixelY = Math.floor(originY);
        Key key = new Key(value, rgb & 0xFFFFFF, shadow, scale, originX - pixelX, originY - pixelY);
        int[] runs = CACHE.computeIfAbsent(key,
                k -> TextRaster.rasterize(glyphs, line, k.shadow, k.scale, k.phaseX, k.phaseY));

        // One unit of the pose becomes one screen pixel, starting at the pixel that holds the text's origin.
        float moveX = (float) (x + (pixelX - originX) / scale);
        float moveY = (float) (y + (pixelY - originY) / scale);
        float shrink = (float) (1 / scale);
        var pose = graphics.pose();
        //#if >=26.1.2
        pose.pushMatrix();
        pose.translate(moveX, moveY);
        pose.scale(shrink, shrink);
        // one element for the whole string: a fill per run would make 26.x compare every run with every other
        TextElement.submit(graphics, runs);
        pose.popMatrix();
        //#else
        pose.pushPose();
        pose.translate(moveX, moveY, 0.0F);
        pose.scale(shrink, shrink, 1.0F);
        graphics.drawManaged(() -> {
            for (int i = 0; i < runs.length; i += 4) {
                graphics.fill(runs[i], runs[i + 1], runs[i] + runs[i + 2], runs[i + 1] + 1, runs[i + 3]);
            }
        });
        pose.popPose();
        //#endif
        return true;
    }

    private static boolean whole(double value) {
        return value == Math.rint(value);
    }

    private static double snap(double value) {
        return Math.round(value * 8) / 8.0;
    }

    private static TextRaster.Sheet sheet(Minecraft minecraft) {
        if (loaded) return sheet;
        loaded = true;
        try (InputStream in = minecraft.getResourceManager().getResourceOrThrow(FONT).open();
                NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int height = image.getHeight();
            float[] alpha = new float[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    //#if >=26.1.2
                    alpha[y * width + x] = (image.getPixel(x, y) >>> 24) / 255.0F;
                    //#else
                    alpha[y * width + x] = (image.getPixelRGBA(x, y) >>> 24) / 255.0F;
                    //#endif
                }
            }
            sheet = new TextRaster.Sheet(alpha, width, height);
        } catch (Exception e) {
            // no readable font sheet: the game's own text drawing takes over
            sheet = null;
        }
        return sheet;
    }
}
