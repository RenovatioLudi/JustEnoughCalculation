package gtnhqol.justenoughcalculation.gui;

import gtnhqol.justenoughcalculation.JustEnoughCalculation;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
//#if >=26.4
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
//#elif >=26.1.2
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
import gtnhqol.justenoughcalculation.mc.Platform;
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** The screen's drawing primitives over the three GUI renderers: GuiGraphics, and 26.x's extractor. */
public final class Draw {

    //#if >=26.1.2
    private final GuiGraphicsExtractor g;

    public Draw(GuiGraphicsExtractor g) {
        this.g = g;
    }
    //#else
    private final GuiGraphics g;

    public Draw(GuiGraphics g) {
        this.g = g;
    }
    //#endif

    //#if >=26.1.2
    private static final Style RAW_STYLE = Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(JustEnoughCalculation.MODID, "raw")));
    //#elif >=1.21.1
    private static final Style RAW_STYLE = Style.EMPTY.withFont(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(JustEnoughCalculation.MODID, "raw"));
    //#else
    private static final Style RAW_STYLE = Style.EMPTY.withFont(
            new net.minecraft.resources.ResourceLocation(JustEnoughCalculation.MODID, "raw"));
    //#endif

    private static net.minecraft.client.gui.Font font() {
        return Minecraft.getInstance().font;
    }

    /** The width of a text in the font {@link #text} or {@link #rawText} draws it with. */
    static int width(String s, boolean raw) {
        if (!raw || !Minecraft.getInstance().options.forceUnicodeFont().get()) return font().width(s);
        return font().width(Component.literal(s).withStyle(RAW_STYLE));
    }

    /** The start of a text that fits in a width, measured like {@link #width}. */
    static String trim(String s, int width, boolean raw) {
        if (!raw || !Minecraft.getInstance().options.forceUnicodeFont().get()) return font().plainSubstrByWidth(s, width);
        int end = s.length();
        while (end > 0 && width(s.substring(0, end), true) > width) end--;
        return s.substring(0, end);
    }

    public void push() {
        //#if >=26.1.2
        g.pose().pushMatrix();
        //#else
        g.pose().pushPose();
        //#endif
    }

    public void pop() {
        //#if >=26.1.2
        g.pose().popMatrix();
        //#else
        g.pose().popPose();
        //#endif
    }

    public void translate(float x, float y) {
        //#if >=26.1.2
        g.pose().translate(x, y);
        //#else
        g.pose().translate(x, y, 0);
        //#endif
    }

    public void scale(float s) {
        //#if >=26.1.2
        g.pose().scale(s, s);
        //#else
        g.pose().scale(s, s, 1);
        //#endif
    }

    /** Everything drawn after this lies above everything drawn before, items included. */
    public void above() {
        //#if >=26.1.2
        g.nextStratum();
        //#else
        g.flush();
        // the depth too: vanilla draws a shadowed text a little nearer than a panel of the same layer
        RenderSystem.clear(256, Minecraft.ON_OSX);
        g.pose().translate(0, 0, 200);
        //#endif
    }

    /** A rectangle of the two corners, in ARGB. */
    public void fill(int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y1, color);
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int top, int bottom) {
        g.fillGradient(x0, y0, x1, y1, top, bottom);
    }

    /** The inverted box over selected text. */
    public void highlight(int x0, int y0, int x1, int y1) {
        //#if >=26.1.2
        g.textHighlight(x0, y0, x1, y1, true);
        //#else
        g.fill(net.minecraft.client.renderer.RenderType.guiTextHighlight(), x0, y0, x1, y1, 0xFF0000FF);
        //#endif
    }

    /** A region of the sprite sheet, tinted by an ARGB colour. */
    public void sprite(int x, int y, int u, int v, int w, int h, int argb) {
        if (w <= 0 || h <= 0) return;
        //#if >=26.4
        g.blit(GuiPipeline.TEXTURED, Resource.location, x, y, u, v, w, h, 256, 256, argb);
        //#elif >=26.1.2
        g.blit(RenderPipelines.GUI_TEXTURED, Resource.location, x, y, u, v, w, h, 256, 256, argb);
        //#else
        RenderSystem.enableBlend();
        g.setColor((argb >> 16 & 0xFF) / 255f, (argb >> 8 & 0xFF) / 255f, (argb & 0xFF) / 255f, (argb >>> 24) / 255f);
        g.blit(Resource.location, x, y, u, v, w, h);
        g.setColor(1, 1, 1, 1);
        //#endif
    }

    public void text(String s, int x, int y, int color, boolean shadow) {
        if (!Minecraft.getInstance().options.forceUnicodeFont().get()
                && SmoothText.draw(g, s, x, y, color, shadow, font().width(s))) {
            return;
        }
        //#if >=26.1.2
        g.text(font(), s, x, y, color | 0xFF000000, shadow);
        //#else
        g.drawString(font(), s, x, y, color | 0xFF000000, shadow);
        //#endif
    }

    /**
     * Text that GTNH always draws in the normal font: with "Force Unicode Font" on, it goes through the mod's own copy of
     * the default font, which that option does not touch.
     */
    public void rawText(String s, int x, int y, int color, boolean shadow) {
        if (!Minecraft.getInstance().options.forceUnicodeFont().get()) {
            text(s, x, y, color, shadow);
            return;
        }
        if (SmoothText.draw(g, s, x, y, color, shadow, width(s, true))) return;
        Component c = Component.literal(s).withStyle(RAW_STYLE);
        //#if >=26.1.2
        g.text(font(), c, x, y, color | 0xFF000000, shadow);
        //#else
        g.drawString(font(), c, x, y, color | 0xFF000000, shadow);
        //#endif
    }

    public void item(ItemStack stack, int x, int y) {
        //#if >=26.1.2
        g.item(stack, x, y);
        g.itemDecorations(font(), stack, x, y);
        //#else
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font(), stack, x, y);
        // the item wrote depth; without this, panels drawn later would not cover it (1.7.10 drew in paint order)
        g.flush();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        //#endif
    }

    /** False for a fluid with no texture to draw, which the fluid picker leaves out. */
    public static boolean hasPicture(Fluid fluid) {
        //#if >=26.1.2
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(fluid.defaultFluidState()).flowingMaterial().sprite();
        //#else
        TextureAtlasSprite sprite = Platform.instance.fluidSprite(fluid).sprite();
        //#endif
        return sprite != null && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    /** The fluid's flowing texture (still when there is none) with its tint, as GTNH's JEC draws it. */
    public void fluid(Fluid fluid, int x, int y, int w, int h) {
        //#if >=26.1.2
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        TextureAtlasSprite sprite = model.flowingMaterial().sprite();
        int color = model.tintSource() == null ? -1
                : model.tintSource().color(fluid.defaultFluidState().createLegacyBlock());
        blitSprite(sprite, x, y, w, h, color | 0xFF000000);
        //#else
        Platform.FluidSprite f = Platform.instance.fluidSprite(fluid);
        TextureAtlasSprite sprite = f.sprite();
        if (sprite == null) return;
        int color = f.color();
        RenderSystem.enableBlend();
        g.blit(x, y, 0, w, h, sprite, (color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f, 1);
        //#endif
    }

    //#if >=26.4
    private void blitSprite(TextureAtlasSprite sprite, int x, int y, int w, int h, int color) {
        g.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, w, h, color);
    }
    //#elif >=26.1.2
    private void blitSprite(TextureAtlasSprite sprite, int x, int y, int w, int h, int color) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, color);
    }
    //#endif
}
