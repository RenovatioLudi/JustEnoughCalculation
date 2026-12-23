package gtnhqol.justenoughcalculation.gui;

import java.util.ArrayList;
import java.util.List;

/**
 * GTNH's text smoothing, worked out per screen pixel. GTNH draws all text through Angelica's {@code fontFilter.fsh}:
 * 16 samples around each pixel, a brightness curve, then normal blending, with Angelica's defaults in the pack
 * ({@code fontAAMode=2}, {@code fontAAStrength=6}, {@code fontBrightness=0.6}). The method is the one of the owner's
 * DuraDisplay port, with 1.7.10's formatting codes and italic shear added. No Minecraft classes.
 */
final class TextRaster {

    /** Sample offsets of aaMode 2, in units of the sample spacing. */
    private static final int[][] SAMPLES = {
            {1, 1}, {-1, -3}, {-3, 2}, {4, -1}, {-5, -2}, {2, 5}, {5, 3}, {3, -5},
            {-2, 6}, {0, -7}, {-4, -6}, {-6, 4}, {-8, 0}, {7, -4}, {6, 7}, {-7, -8}};
    /** fontAAStrength / 120, in screen pixels. */
    private static final double SPACING = 6 / 120.0;
    /** 0.625 * fontBrightness + 0.1875. */
    private static final double BRIGHTNESS = 0.625 * 0.6 + 0.1875;
    private static final double ALPHA_TEST = 0.1;
    /** Font pixels. Settles samples near a texel's side edge as GTNH's screenshots do. */
    private static final double TIE = 0.02;
    /** 1.7.10's colours for the codes 0 to f. */
    private static final int[] COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    /** Pixels of the font's {@code ascii.png}, 16 by 16 cells. */
    static final class Sheet {

        private final float[] alpha;
        private final int width;
        private final int cellWidth;
        private final int cellHeight;
        private final int[] advance = new int[128];

        Sheet(float[] alpha, int width, int height) {
            this.alpha = alpha;
            this.width = width;
            this.cellWidth = width / 16;
            this.cellHeight = height / 16;
            for (int c = 33; c < 127; c++) {
                int ink = cellWidth;
                while (ink > 0 && emptyColumn(c, ink - 1)) ink--;
                advance[c] = (int) (0.5F + ink * (8.0F / cellHeight)) + 1;
            }
            advance[' '] = 4;
        }

        private boolean emptyColumn(int c, int x) {
            for (int y = 0; y < cellHeight; y++) {
                if (texel(c, x, y) != 0) return false;
            }
            return true;
        }

        private float texel(int c, int x, int y) {
            return alpha[(c / 16 * cellHeight + y) * width + c % 16 * cellWidth + x];
        }
    }

    /** One character at its place in the line, in font pixels. */
    record Glyph(char c, int x, int rgb, boolean italic) {
    }

    record Line(List<Glyph> glyphs, int width) {
    }

    private TextRaster() {
    }

    /** The line's glyphs, or null if it has a character or a formatting code this class does not draw. */
    static Line parse(Sheet sheet, String text, int rgb) {
        List<Glyph> glyphs = new ArrayList<>();
        int x = 0;
        int color = rgb;
        boolean italic = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(++i));
                int index = "0123456789abcdef".indexOf(code);
                if (index >= 0) {
                    color = COLORS[index];
                    italic = false;
                } else if (code == 'o') {
                    italic = true;
                } else if (code == 'r') {
                    color = rgb;
                    italic = false;
                } else {
                    return null;
                }
                continue;
            }
            if (c < 32 || c > 126) return null;
            if (c != ' ') glyphs.add(new Glyph(c, x, color, italic));
            x += sheet.advance[c];
        }
        return new Line(glyphs, x);
    }

    /**
     * Rasterizes a line, its shadow first.
     *
     * @param f      screen pixels per font pixel (1.5 for half size text at GUI scale 3)
     * @param phaseX fraction of a screen pixel by which the text starts right of a pixel edge, 0 to 1
     * @param phaseY the same downwards
     * @return runs of equal colour as {x, y, length, argb} quadruples, in screen pixels from the pixel holding the
     *         text's origin
     */
    static int[] rasterize(Sheet sheet, Line line, boolean shadow, double f, double phaseX, double phaseY) {
        int left = (int) Math.floor(phaseX - 2 * f) - 1;
        int top = (int) Math.floor(phaseY - f) - 1;
        int columns = (int) Math.ceil(phaseX + (line.width + 3) * f) + 1 - left;
        int rows = (int) Math.ceil(phaseY + 10 * f) + 1 - top;

        // the layers, blended with their colours already multiplied by their alpha
        double[] a = new double[columns * rows];
        double[] r = new double[columns * rows];
        double[] g = new double[columns * rows];
        double[] b = new double[columns * rows];

        for (int pass = shadow ? 1 : 0; pass >= 0; pass--) {
            for (Glyph glyph : line.glyphs) {
                int rgb = pass == 1 ? (glyph.rgb & 0xFCFCFC) >> 2 : glyph.rgb;
                int from = Math.max(0, (int) Math.floor(phaseX + (glyph.x - 2) * f) - left);
                int to = Math.min(columns,
                        (int) Math.ceil(phaseX + (glyph.x + sheet.advance[glyph.c] + 3) * f) - left);
                for (int row = 0; row < rows; row++) {
                    for (int column = from; column < to; column++) {
                        double cover = alpha(sheet, glyph, left + column + 0.5 - phaseX, top + row + 0.5 - phaseY, pass, f);
                        if (cover == 0) continue;
                        int p = row * columns + column;
                        a[p] = cover + a[p] * (1 - cover);
                        r[p] = (rgb >> 16 & 0xFF) * cover + r[p] * (1 - cover);
                        g[p] = (rgb >> 8 & 0xFF) * cover + g[p] * (1 - cover);
                        b[p] = (rgb & 0xFF) * cover + b[p] * (1 - cover);
                    }
                }
            }
        }

        List<int[]> runs = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            int[] run = null;
            for (int column = 0; column < columns; column++) {
                int p = row * columns + column;
                if (a[p] == 0) {
                    run = null;
                    continue;
                }
                int argb = (int) Math.round(a[p] * 255) << 24 | (int) Math.round(r[p] / a[p]) << 16
                        | (int) Math.round(g[p] / a[p]) << 8 | (int) Math.round(b[p] / a[p]);
                if (run != null && run[3] == argb) {
                    run[2]++;
                } else {
                    run = new int[] {left + column, top + row, 1, argb};
                    runs.add(run);
                }
            }
        }
        int[] out = new int[runs.size() * 4];
        for (int i = 0; i < runs.size(); i++) System.arraycopy(runs.get(i), 0, out, i * 4, 4);
        return out;
    }

    /** The shader's alpha for one glyph at one pixel centre, given in screen pixels from the text's origin. */
    private static double alpha(Sheet sheet, Glyph glyph, double x, double y, int offset, double f) {
        int c = glyph.c;
        // Angelica's glyph: advance - 1.01 wide and 8 high, showing 7.99 font pixels of the sheet's row. Its quad is
        // padded, so a pixel just outside the glyph still samples it.
        double right = sheet.advance[c] - 1.01;
        double texelsPerUnit = sheet.cellHeight / 8.0;
        // 1.7.10's italic moves the top of the glyph one font pixel to the right and its bottom one to the left. The
        // shader takes that slant at the pixel's centre, steps its samples along the sheet's own axes, and widens the
        // sideways steps by the slant (1/4 pixel a row).
        double shear = glyph.italic ? 1 - 2 * (y / f - offset) / 8 : 0;
        double across = glyph.italic ? 1.25 * SPACING : SPACING;
        double sum = 0;
        for (int[] sample : SAMPLES) {
            double v = (y + SPACING * sample[1]) / f - offset;
            if (v < 0 || v > 8) continue;
            double u = (x + across * sample[0]) / f - glyph.x - offset - shear - TIE;
            if (u < 0 || u > right) continue;
            // The 1e-6 settles samples that fall exactly on a texel edge the way GTNH's screenshots mostly do.
            int tx = Math.min(sheet.cellWidth - 1, (int) (u * texelsPerUnit + 1e-6));
            int ty = Math.min(sheet.cellHeight - 1, (int) (v * 7.99 / 8 * texelsPerUnit + 1e-6));
            sum += sheet.texel(c, tx, ty);
        }
        if (sum == 0) return 0;
        double mean = sum / SAMPLES.length;
        double a = BRIGHTNESS * mean / (BRIGHTNESS * mean + (1 - BRIGHTNESS) * (1 - mean));
        return a <= ALPHA_TEST ? 0 : a;
    }
}
