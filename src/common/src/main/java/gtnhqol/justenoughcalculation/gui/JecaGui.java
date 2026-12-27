package gtnhqol.justenoughcalculation.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.justenoughcalculation.data.label.ILabel;
import gtnhqol.justenoughcalculation.gui.guis.GuiCraft;
import gtnhqol.justenoughcalculation.gui.guis.GuiMath;
import gtnhqol.justenoughcalculation.gui.guis.IGui;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import gtnhqol.justenoughcalculation.utils.Utilities;
import gtnhqol.justenoughcalculation.utils.wrappers.Wrapper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
//#if >=26.1.2
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * The calculator screen, GTNH's JecaGui. Widgets work in coordinates relative to the 176x166 panel and draw through
 * the methods here. Mouse presses and keys reach {@link #screenPressed} and {@link #keyPressedByWidgets} from the
 * loader's screen events, ahead of the recipe viewer, as NEI's input handlers ran ahead of its panels.
 */
public class JecaGui extends AbstractContainerScreen<JecaGui.JecaContainer> {

    /** Set by the loader module before key registration. */
    public static KeyMapping keyOpenGuiCraft;
    public static KeyMapping keyOpenGuiMath;

    public static final int COLOR_GUI_GREY = 0xFFA1A1A1;
    public static final int COLOR_TEXT_RED = 0xFF0000;
    public static final int COLOR_TEXT_GREY = 0x404040;
    public static final int COLOR_TEXT_WHITE = 0xFFFFFF;
    public static final boolean ALWAYS_TOOLTIP = false;

    @SuppressWarnings("StringOperationCanBeSimplified")
    public static final String SEPARATOR = new String();

    /** The recipe viewer (JEI, or NEI through JEI's API); null without one. */
    public static Viewer viewer;

    public ILabel hand = ILabel.EMPTY;
    protected static JecaGui last;
    protected static Runnable scheduled;
    // 1.7.10's two colour states, which decide what colour drawRectangle comes out in. Both outlive screens, as in GTNH.
    /** The colour GTNH's GlStateManager believes is set: the last one an icon or rectangle asked for. */
    private static int cachedColor;
    /** The colour really set: also changed by text, boxes and other drawing that goes around the cache. */
    private static int rawColor = 0xFFFFFFFF;
    protected static int timeout;
    protected JecaGui parent;
    public IGui root;

    private static boolean leftDown;
    /** The position of the mouse event being handled, in screen coordinates; NaN outside one. */
    private static double eventX = Double.NaN, eventY = Double.NaN;
    private Draw draw;
    private boolean textWanted;
    private EditBox typingBox;

    public JecaGui(JecaGui parent, IGui root) {
        this(parent, false, root);
    }

    public JecaGui(JecaGui parent, boolean acceptsTransfer, IGui root) {
        super(acceptsTransfer ? new ContainerTransfer() : new ContainerNonTransfer(),
                Objects.requireNonNull(Minecraft.getInstance().player).getInventory(), Component.empty());
        this.parent = parent;
        this.root = root;
        menu.setGui(this);
        SmoothText.forget(); // a resource reload since the last screen may have changed the font
    }

    public static int getMouseX() {
        JecaGui gui = getCurrent();
        double x = Double.isNaN(eventX) ? ClientUtils.mouseX() : eventX;
        return (int) x - gui.leftPos;
    }

    public static int getMouseY() {
        JecaGui gui = getCurrent();
        double y = Double.isNaN(eventY) ? ClientUtils.mouseY() : eventY;
        return (int) y - gui.topPos;
    }

    public static boolean isLeftDown() {
        return leftDown;
    }

    // ---- mouse, button 0 left, 1 right, 2 middle ----

    /**
     * A press on the current calculator screen.
     *
     * @return true to terminate further processing of this event.
     */
    public static boolean screenPressed(double x, double y, int button) {
        Optional<JecaGui> optionalJecaGui = currentJecaGui();
        if (!optionalJecaGui.isPresent() || optionalJecaGui.get().covered()) return false;
        JecaGui gui = optionalJecaGui.get();
        if (button == 0) leftDown = true;
        eventX = x;
        eventY = y;
        try {
            int xMouse = getMouseX();
            int yMouse = getMouseY();
            gui.root.onMouseFocused(gui, xMouse, yMouse, button);
            if (gui.root.onMouseClicked(gui, xMouse, yMouse, button)) {
                return true;
            } else if (gui.hand != ILabel.EMPTY) {
                gui.hand = button == 0 ? viewerLabel() : ILabel.EMPTY;
                return true;
            } else if (button == 0 && gui.root.acceptsLabel()) {
                ILabel e = viewerLabel();
                if (e != ILabel.EMPTY) {
                    gui.hand = e;
                    return true;
                }
            }
            // a press on a label of the calculator is not for the viewer, which would open its recipes
            return gui.getLabelUnderMouse() != null;
        } finally {
            eventX = eventY = Double.NaN;
        }
    }

    /**
     * The presses the calculator takes ahead of NEI Rewrite: the one that picks up a label from its lists, and one on the
     * help tab. Every other press waits for NEI, so that a menu or window of NEI's over the calculator gets its own clicks.
     * NEI Rewrite 1.4.2 as released cannot say that a window lies on the tab or on its item list: it loses that press.
     */
    public static boolean screenPickUp(double x, double y, int button) {
        Optional<JecaGui> optionalJecaGui = currentJecaGui();
        if (!optionalJecaGui.isPresent()) return false;
        JecaGui gui = optionalJecaGui.get();
        eventX = x;
        eventY = y;
        try {
            // NEI's bookmark panel takes every press in its rectangle, which reaches under the help tab
            int mx = getMouseX(), my = getMouseY();
            boolean helpTab = mx >= -21 && mx < 4 && my >= 0 && my < 24;
            if (!helpTab && (viewerLabel() == ILabel.EMPTY
                    || gui.hand == ILabel.EMPTY && (button != 0 || !gui.root.acceptsLabel())))
                return false;
        } finally {
            eventX = eventY = Double.NaN;
        }
        return screenPressed(x, y, button);
    }

    public static void screenReleased(double x, double y, int button) {
        if (button == 0) leftDown = false;
        Optional<JecaGui> optionalJecaGui = currentJecaGui();
        if (!optionalJecaGui.isPresent()) return;
        JecaGui gui = optionalJecaGui.get();
        eventX = x;
        eventY = y;
        try {
            gui.root.onMouseReleased(gui, getMouseX(), getMouseY(), button);
        } finally {
            eventX = eventY = Double.NaN;
        }
    }

    /** @return true when a widget took the wheel. */
    public static boolean screenWheel(double x, double y, double amount) {
        Optional<JecaGui> optionalJecaGui = currentJecaGui();
        if (!optionalJecaGui.isPresent() || amount == 0 || optionalJecaGui.get().covered()) return false;
        JecaGui gui = optionalJecaGui.get();
        eventX = x;
        eventY = y;
        try {
            int diff = amount > 0 ? (int) Math.ceil(amount) : (int) Math.floor(amount);
            return gui.root.onMouseScroll(gui, getMouseX(), getMouseY(), diff);
        } finally {
            eventX = eventY = Double.NaN;
        }
    }

    /** Opens the viewer's recipes, or uses, of a label's representation. */
    public static void openRecipes(Object representation, boolean usage) {
        if (viewer != null) viewer.show(representation, usage);
    }

    private static ILabel viewerLabel() {
        return viewer == null ? ILabel.EMPTY : viewer.labelUnderMouse();
    }

    // ---- keys ----

    /**
     * A key on the current calculator screen, before the viewer sees it: Escape drops the label in the hand, else the
     * widgets get the key.
     *
     * @return true when the key was used.
     */
    public static boolean keyPressedByWidgets(int code) {
        Optional<JecaGui> optionalJecaGui = currentJecaGui();
        if (!optionalJecaGui.isPresent() || optionalJecaGui.get().covered()) return false;
        return optionalJecaGui.get().widgetKey(code);
    }

    private boolean widgetKey(int code) {
        if (viewer != null && viewer.isTyping()) return false;
        if (code == InputConstants.KEY_ESCAPE && hand != ILabel.EMPTY) {
            hand = ILabel.EMPTY;
            return true;
        }
        return root.onKeyPressed(this, (char) 0, code);
    }

    /** The keys neither the widgets nor the viewer used. True when this screen used it. */
    private boolean unusedKey(InputConstants.Key key) {
        if (underViewer()) return false;
        // NEI's windows take every key before it gets here, but its subsets menu takes none: the widgets, which were
        // skipped above, still get theirs
        boolean window = viewer != null && viewer.windowOpen();
        if (window && widgetKey(key.getValue())) return true;
        ILabel label = window ? null : getLabelUnderMouse();
        if (label != null && viewer != null && viewer.onLabelKey(key, ClientUtils.shiftDown(), label.getRepresentation()))
            return true;
        if (key.getValue() == InputConstants.KEY_ESCAPE && parent != null) {
            displayParent();
            return true;
        }
        return false;
    }

    //#if >=26.1.2
    @Override
    public boolean keyPressed(KeyEvent event) {
        return unusedKey(InputConstants.getKey(event)) || super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int c = event.codepoint();
        return c <= Character.MAX_VALUE && !underViewer() && root.onKeyPressed(this, (char) c, 0);
    }
    //#else
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return unusedKey(InputConstants.getKey(keyCode, scanCode)) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return !underViewer() && root.onKeyPressed(this, c, 0);
    }
    //#endif

    // the screen has no slots: vanilla's mouse handling would send clicks on a container the server does not have

    //#if >=26.1.2
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return false;
    }
    //#else
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return false;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return false;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return false;
    }
    //#endif

    //#if 1.20.1
    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return false;
    }
    //#else
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return false;
    }
    //#endif

    /** The player has no container open, so there is none to close. */
    @Override
    public void onClose() {
        ClientUtils.setScreen(null);
    }

    public static boolean mouseIn(int xPos, int yPos, int xSize, int ySize, int xMouse, int yMouse) {
        return xMouse > xPos && yMouse > yPos && xMouse <= xPos + xSize && yMouse <= yPos + ySize;
    }

    public static void displayGui(IGui root) {
        displayGui(true, false, root);
    }

    public static void displayGui(boolean updateParent, boolean acceptsTransfer, IGui root) {
        displayGui(updateParent, acceptsTransfer, false, root);
    }

    public static void displayGui(boolean updateParent, boolean acceptsTransfer, boolean scheduled, IGui root) {
        Runnable r = () -> {
            if (Minecraft.getInstance().isSameThread()) displayGuiUnsafe(updateParent, acceptsTransfer, root);
        };
        if (scheduled) {
            JecaGui.scheduled = r;
            JecaGui.timeout = 1;
        } else r.run();
    }

    public static Optional<JecaGui> currentJecaGui() {
        Screen gui = ClientUtils.screen();
        if (gui instanceof JecaGui) {
            return Optional.of((JecaGui) gui);
        } else {
            return Optional.empty();
        }
    }

    /**
     * @return The currently displayed {@link JecaGui}
     *         Make sure the method is called when a {@link JecaGui} is displayed!
     *         Otherwise it will throw a {@link NullPointerException}
     */
    public static JecaGui getCurrent() {
        Screen gui = ClientUtils.screen();
        JecaGui ret = gui instanceof JecaGui ? (JecaGui) gui : null;
        return Objects.requireNonNull(ret);
    }

    private static void displayGuiUnsafe(boolean updateParent, boolean acceptsTransfer, IGui root) {
        Screen current = ClientUtils.screen();
        JecaGui parent;
        if (current == null) parent = null;
        else if (!(current instanceof JecaGui)) parent = last;
        else if (updateParent) parent = (JecaGui) current;
        else parent = ((JecaGui) current).parent;
        JecaGui toShow = new JecaGui(parent, acceptsTransfer, root);
        root.onVisible(toShow);
        last = toShow;
        ClientUtils.setScreen(toShow);
    }

    public static void displayParent() {
        JecaGui gui = getCurrent().parent;
        gui.root.onVisible(gui);
        last = gui;
        ClientUtils.setScreen(gui);
    }

    public ILabel getLabelUnderMouse() {
        Wrapper<ILabel> l = new Wrapper<>(null);
        root.getLabelUnderMouse(getMouseX(), getMouseY(), l);
        return l.value;
    }

    /** The label at a point of the screen, for the viewer. */
    public ILabel labelAt(double x, double y) {
        Wrapper<ILabel> l = new Wrapper<>(null);
        root.getLabelUnderMouse((int) x - leftPos, (int) y - topPos, l);
        return l.value;
    }

    public int panelLeft() {
        return leftPos;
    }

    public int panelTop() {
        return topPos;
    }

    /** Called at the end of every client tick. The keys only count while no screen is open, as in 1.7.10. */
    public static void onTick() {
        if (keyOpenGuiCraft != null) while (keyOpenGuiCraft.consumeClick()) openGuiCraft(false);
        if (keyOpenGuiMath != null) while (keyOpenGuiMath.consumeClick()) openGuiMath(false);
        if (scheduled != null && Minecraft.getInstance().player != null) {
            if (timeout <= 0) {
                Runnable r = scheduled;
                scheduled = null;
                r.run();
            } else timeout--;
        }
    }

    public static void openGuiCraft(boolean scheduled) {
        JecaGui.displayGui(true, true, scheduled, new GuiCraft());
    }

    public static void openGuiMath(boolean scheduled) {
        JecaGui.displayGui(true, true, scheduled, new GuiMath());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- drawing ----

    //#if >=26.4
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        drawContents(new Draw(g));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
    }
    //#elif >=26.1.2
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        drawContents(new Draw(g));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    }
    //#elif >=1.21.1
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        drawContents(new Draw(g));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
    //#else
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 1.20.1 leaves the darkening of the world to the screen
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        drawContents(new Draw(g));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
    //#endif

    /** A focused text field, while being drawn: from 26.3 the keyboard only types when the screen asks for text. */
    public void wantTextInput() {
        textWanted = true;
    }

    /** Something of the viewer's is over this screen: the mouse, and keys ahead of NEI, are not for the calculator. */
    private boolean covered() {
        return viewer != null && (viewer.covers(this) || viewer.windowOpen());
    }

    /** NEI Rewrite shows its recipes and crafting tree as windows over this screen: keys and typing are theirs then. */
    private boolean underViewer() {
        return viewer != null && viewer.covers(this);
    }

    /**
     * NEI and other mods leave the keys alone while a screen's focused element is a text box. The calculator's fields are
     * drawn by its widgets, so a box that is never shown stands in for the one that has the cursor.
     */
    @Override
    public GuiEventListener getFocused() {
        if (!textWanted || underViewer()) return super.getFocused();
        if (typingBox == null) {
            typingBox = new EditBox(Minecraft.getInstance().font, 0, 0, 0, 0, Component.empty());
            typingBox.setVisible(false); // else Tab and the arrow keys would give it vanilla's focus, which would stay
        }
        return typingBox;
    }

    private void textInput(boolean wanted) {
        //#if >=26.3
        if (wanted) Minecraft.getInstance().textInputManager().startTextInput(this);
        else Minecraft.getInstance().textInputManager().stopTextInput(this);
        //#endif
    }

    @Override
    public void removed() {
        textInput(false);
        super.removed();
    }

    private void drawContents(Draw d) {
        draw = d;
        textWanted = false;
        // NEI takes a press on its search box before the calculator sees it: the field that had the cursor loses it here
        if (viewer != null && viewer.isTyping()) root.onMouseFocused(this, Short.MIN_VALUE, Short.MIN_VALUE, 0);
        // under a window of the viewer's the mouse is not on the calculator: no highlight and no tooltip
        boolean covered = covered();
        int mouseX = covered ? Short.MIN_VALUE : getMouseX(), mouseY = covered ? Short.MIN_VALUE : getMouseY();
        d.push();
        d.translate(leftPos, topPos);
        root.onDraw(this, mouseX, mouseY);
        d.pop();
        textInput(textWanted);
        d.push();
        d.above();
        // the label in the hand stays with the mouse while NEI's subsets menu or one of its windows is open
        boolean under = underViewer();
        hand.drawLabel(this, (under ? Short.MIN_VALUE : getMouseX()) + leftPos,
                (under ? Short.MIN_VALUE : getMouseY()) + topPos, true);
        d.pop();
        List<String> tooltip = new ArrayList<>();
        root.onTooltip(this, mouseX, mouseY, tooltip);
        d.push();
        d.above();
        drawHoveringText(tooltip, mouseX + leftPos, mouseY + topPos);
        d.pop();
    }

    /** Vanilla 1.7.10's tooltip box, with GTNH's separators. */
    public void drawHoveringText(List<String> textLines, int x, int y) {
        if (!textLines.isEmpty()) {
            int i = 0;
            int separators = 0;
            for (String s : textLines) {
                int j = getStringWidth(s);
                if (j > i) i = j;
                // noinspection StringEquality
                if (s == JecaGui.SEPARATOR) separators++;
            }
            // noinspection StringEquality
            if (textLines.get(textLines.size() - 1) == SEPARATOR) separators--;
            int l1 = x + 12;
            int i2 = y - 12;
            int k = 8 + (textLines.size() - separators - 1) * 10 + 2 * separators;
            if (l1 + i > this.width) l1 -= 28 + i;
            if (i2 + k + 6 > this.height) i2 = this.height - k - 6;
            draw.fill(l1 - 3, i2 - 4, l1 + i + 3, i2 - 3, -267386864);
            draw.fill(l1 - 3, i2 + k + 3, l1 + i + 3, i2 + k + 4, -267386864);
            draw.fill(l1 - 3, i2 - 3, l1 + i + 3, i2 + k + 3, -267386864);
            draw.fill(l1 - 4, i2 - 3, l1 - 3, i2 + k + 3, -267386864);
            draw.fill(l1 + i + 3, i2 - 3, l1 + i + 4, i2 + k + 3, -267386864);
            draw.fillGradient(l1 - 3, i2 - 3 + 1, l1 - 3 + 1, i2 + k + 3 - 1, 1347420415, 1344798847);
            draw.fillGradient(l1 + i + 2, i2 - 3 + 1, l1 + i + 3, i2 + k + 3 - 1, 1347420415, 1344798847);
            draw.fill(l1 - 3, i2 - 3, l1 + i + 3, i2 - 3 + 1, 1347420415);
            draw.fill(l1 - 3, i2 + k + 2, l1 + i + 3, i2 + k + 3, 1344798847);
            for (String s1 : textLines) {
                // noinspection StringEquality
                if (s1 == SEPARATOR) i2 += 2;
                else {
                    draw.text(s1, l1, i2, 0xFFFFFF, true);
                    i2 += 10;
                }
            }
        }
    }

    public void push() {
        draw.push();
    }

    public void pop() {
        draw.pop();
    }

    public void translate(float x, float y) {
        draw.translate(x, y);
    }

    /** What is drawn next, until the matching pop, lies above everything drawn so far. */
    public void above() {
        draw.above();
    }

    public void drawResource(Resource r, int xPos, int yPos) {
        drawResource(r, xPos, yPos, 0xFFFFFF);
    }

    /** {@code color}: RGB tint, with transparency (0 is opaque) in the top byte. */
    public void drawResource(Resource r, int xPos, int yPos, int color) {
        setColor(tint(color));
        draw.sprite(xPos, yPos, r.getXPos(), r.getYPos(), r.getXSize(), r.getYSize(), tint(color));
    }

    private static void setColor(int argb) {
        if (argb != cachedColor) {
            cachedColor = argb;
            rawColor = argb;
        }
    }

    private static int tint(int color) {
        return (~(color >> 24) & 0xFF) << 24 | color & 0xFFFFFF;
    }

    public void drawResourceContinuous(Resource r, int xPos, int yPos, int xSize, int ySize, int border) {
        drawResourceContinuous(r, xPos, yPos, xSize, ySize, border, border, border, border);
    }

    /** A box with fixed borders and a tiled middle, as Forge's GuiUtils.drawContinuousTexturedBox draws it. */
    public void drawResourceContinuous(Resource r, int x, int y, int width, int height, int top, int bottom, int left,
            int right) {
        rawColor = 0xFFFFFFFF; // Forge's box sets white itself
        int u = r.getXPos(), v = r.getYPos();
        int fillerWidth = r.getXSize() - left - right;
        int fillerHeight = r.getYSize() - top - bottom;
        int canvasWidth = width - left - right;
        int canvasHeight = height - top - bottom;
        int xPasses = canvasWidth / fillerWidth;
        int remainderWidth = canvasWidth % fillerWidth;
        int yPasses = canvasHeight / fillerHeight;
        int remainderHeight = canvasHeight % fillerHeight;

        part(x, y, u, v, left, top);
        part(x + left + canvasWidth, y, u + left + fillerWidth, v, right, top);
        part(x, y + top + canvasHeight, u, v + top + fillerHeight, left, bottom);
        part(x + left + canvasWidth, y + top + canvasHeight, u + left + fillerWidth, v + top + fillerHeight, right,
                bottom);

        for (int i = 0; i < xPasses + (remainderWidth > 0 ? 1 : 0); i++) {
            int w = i == xPasses ? remainderWidth : fillerWidth;
            part(x + left + i * fillerWidth, y, u + left, v, w, top);
            part(x + left + i * fillerWidth, y + top + canvasHeight, u + left, v + top + fillerHeight, w, bottom);
            for (int j = 0; j < yPasses + (remainderHeight > 0 ? 1 : 0); j++)
                part(x + left + i * fillerWidth, y + top + j * fillerHeight, u + left, v + top, w,
                        j == yPasses ? remainderHeight : fillerHeight);
        }
        for (int j = 0; j < yPasses + (remainderHeight > 0 ? 1 : 0); j++) {
            int h = j == yPasses ? remainderHeight : fillerHeight;
            part(x, y + top + j * fillerHeight, u, v + top, left, h);
            part(x + left + canvasWidth, y + top + j * fillerHeight, u + left + fillerWidth, v + top, right, h);
        }
    }

    private void part(int x, int y, int u, int v, int w, int h) {
        draw.sprite(x, y, u, v, w, h, -1);
    }

    public void drawFluid(Fluid f, int xPos, int yPos, int xSize, int ySize) {
        cachedColor = 0; // GTNH tints with the fluid's colour, so the next rectangle always sets its own
        rawColor = 0xFFFFFFFF;
        draw.fluid(f, xPos, yPos, xSize, ySize);
    }

    /**
     * A rectangle as GTNH's calculator draws it on screen. 1.7.10 skips setting a colour its cache says is already set,
     * so a grey rectangle drawn after text (or a tiled box) with no icon since the last grey one comes out white: the empty
     * rows of the import list, the strips beside the recipe's scroll bars.
     */
    public void drawRectangle(int xPos, int yPos, int xSize, int ySize, int color) {
        setColor(color);
        draw.fill(xPos, yPos, xPos + xSize, yPos + ySize, rawColor);
    }

    /** A rectangle in the colour asked for: where 1.7.10 used vanilla's or CodeChickenLib's own fill. */
    public void fill(int xPos, int yPos, int xSize, int ySize, int color) {
        draw.fill(xPos, yPos, xPos + xSize, yPos + ySize, color);
    }

    /** Text with 1.7.10's drop shadow. */
    public void drawString(String s, int xPos, int yPos, int color) {
        rawColor = 0xFF000000 | color;
        draw.text(s, xPos, yPos, color, true);
    }

    /** The inverted box over selected text. */
    public void highlight(int x0, int y0, int x1, int y1) {
        draw.highlight(x0, y0, x1, y1);
    }

    public int getStringWidth(String s) {
        return Minecraft.getInstance().font.width(s);
    }

    public void drawSplitText(float xPos, float yPos, int width, Font f, String s) {
        drawSplitText(xPos, yPos, f, Utilities.I18n.wrap(s, width));
    }

    public void drawSplitText(float xPos, float yPos, Font f, List<String> ss) {
        drawText(xPos, yPos, f, () -> {
            int y = 0;
            for (String i : ss) {
                if (f.raw) draw.rawText(i, 0, y, f.color, f.shadow);
                else draw.text(i, 0, y, f.color, f.shadow);
                y += Minecraft.getInstance().font.lineHeight + 1;
            }
        });
    }

    public void drawText(float xPos, float yPos, Font f, String s) {
        drawText(xPos, yPos, Integer.MAX_VALUE, f, s);
    }

    public void drawText(float xPos, float yPos, int width, Font f, String s) {
        drawText(xPos, yPos, f, () -> {
            String str = s;
            int strWidth = f.getTextWidth(str);
            int ellipsisWidth = f.getTextWidth("...");
            if (strWidth > width && strWidth > ellipsisWidth) str = f.trimToWidth(str, width - ellipsisWidth)
                .trim() + "...";
            // as GTNH: a shadowed text is drawn twice, with its shadow and then without, which weighs on its smoothed
            // edges
            if (f.shadow) {
                if (f.raw) draw.rawText(str, 0, 0, f.color, true);
                else draw.text(str, 0, 0, f.color, true);
            }
            if (f.raw) draw.rawText(str, 0, 0, f.color, false);
            else draw.text(str, 0, 0, f.color, false);
        });
    }

    private void drawText(float xPos, float yPos, Font f, Runnable r) {
        draw.push();
        // 1.7.10 gives a pixel row exactly on a glyph's edge to the glyph above it; centred button labels sit there at odd
        // GUI scales
        draw.translate(xPos, yPos - 0.01f);
        if (f.half) draw.scale(0.5f);
        rawColor = 0xFF000000 | f.color;
        r.run();
        draw.pop();
    }

    public void drawItemStack(int xPos, int yPos, ItemStack is, boolean centred) {
        if (is.isEmpty()) {
            return;
        }
        if (centred) {
            xPos -= 8;
            yPos -= 8;
        }
        rawColor = 0xFFFFFFFF; // 1.7.10's item renderer leaves white
        draw.item(is, xPos, yPos);
    }

    /** GTNH's text styles. "raw" ones are never drawn in the unicode font, even with "Force Unicode Font" on. */
    public static class Font {

        public static final Font SHADOW = new Font(JecaGui.COLOR_TEXT_WHITE, true, false, false);
        public static final Font PLAIN = new Font(JecaGui.COLOR_TEXT_GREY, false, false, false);
        public static final Font RAW = new Font(JecaGui.COLOR_TEXT_GREY, false, false, true);
        public static final Font HALF = new Font(JecaGui.COLOR_TEXT_WHITE, true, true, true);

        public int color;
        public boolean shadow, half, raw;

        public Font(int color, boolean shadow, boolean half, boolean raw) {
            this.color = color;
            this.shadow = shadow;
            this.half = half;
            this.raw = raw;
        }

        public int getTextWidth(String s) {
            return (int) Math.ceil(Draw.width(s, raw) * (half ? 0.5f : 1));
        }

        public int getTextHeight() {
            return (int) Math.ceil(Minecraft.getInstance().font.lineHeight * (half ? 0.5f : 1));
        }

        public String trimToWidth(String s, int i) {
            return Draw.trim(s, i * (half ? 2 : 1), raw);
        }
    }

    /** A menu with no slots: the screen is a container screen so that the recipe viewer shows beside it. */
    public static class JecaContainer extends AbstractContainerMenu {

        JecaGui gui;

        JecaContainer() {
            super((MenuType<?>) null, -1);
        }

        public JecaGui getGui() {
            return gui;
        }

        public void setGui(JecaGui gui) {
            this.gui = gui;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    public static class ContainerTransfer extends JecaContainer {
    }

    public static class ContainerNonTransfer extends JecaContainer {
    }

    /** What the calculator asks of the recipe viewer. */
    public interface Viewer {

        /** The item or fluid under the mouse in the item list or bookmarks, or {@link ILabel#EMPTY}. */
        ILabel labelUnderMouse();

        /** Opens the recipes, or uses, of a label's representation; false when there is nothing to open. */
        boolean show(Object representation, boolean usage);

        /** The viewer's recipe and use keys over a label. True when the key was one of them and opened something. */
        boolean onLabelKey(InputConstants.Key key, boolean shift, Object representation);

        /** Whether the viewer's search field has the keyboard. */
        boolean isTyping();

        /** Whether the viewer's recipe window or crafting tree is over this screen. */
        boolean covers(Screen screen);

        /** Whether one of NEI's windows (presets, enchantment or potion creator) or its subsets menu is open. */
        boolean windowOpen();
    }
}
