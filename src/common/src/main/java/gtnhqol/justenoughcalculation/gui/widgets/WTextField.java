package gtnhqol.justenoughcalculation.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.justenoughcalculation.gui.JecaGui;
import gtnhqol.justenoughcalculation.utils.ClientUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/**
 * Author: towdium
 * Date: 17-8-18.
 * <p>
 * The field inside is 1.7.10's GuiTextField: at most 32 characters, its own colours, cursor and editing keys.
 */
public class WTextField implements IWidget {

    public ListenerAction<? super WTextField> listener;
    protected int xPos, yPos, xSize;
    final Field textField;
    public static final int HEIGHT = 20;

    public WTextField(int xPos, int yPos, int xSize) {
        this.xPos = xPos;
        this.yPos = yPos;
        this.xSize = xSize;
        textField = new Field(xPos + 1, yPos + 1, xSize - 2, 18);
    }

    @Override
    public void onMouseFocused(JecaGui gui, int xMouse, int yMouse, int button) {
        textField.mouseClicked(xMouse, yMouse, button);
    }

    @Override
    public boolean onMouseClicked(JecaGui gui, int xMouse, int yMouse, int button) {
        textField.mouseClicked(xMouse, yMouse, button);
        if (textField.focused && button == 1) {
            textField.setText("");
            notifyLsnr();
            return true;
        } else return false;
    }

    @Override
    public boolean onDraw(JecaGui gui, int xMouse, int yMouse) {
        if (textField.focused) gui.wantTextInput();
        textField.draw(gui);
        return false;
    }

    @Override
    public boolean onKeyPressed(JecaGui gui, char ch, int code) {
        if (!textField.focused) return false;
        if (code != 0) {
            // a key that types a character is the field's; the character itself arrives separately
            if (types(code)) return true;
            if (!textField.keyPressed(code)) return false;
        } else if (!textField.charTyped(ch)) return false;
        notifyLsnr();
        return true;
    }

    private static boolean types(int code) {
        if (ClientUtils.ctrlDown()) return false;
        //#if >=26.3
        return code >= 4 && code <= 39 || code >= 44 && code <= 56 || code >= 84 && code <= 87
                || code >= 89 && code <= 100 || code == 103 || code == 220;
        //#else
        return code >= 32 && code <= 162 || code >= 320 && code <= 334 || code == 336;
        //#endif
    }

    public String getText() {
        return textField.text;
    }

    public WTextField setText(String s) {
        textField.setText(s);
        return this;
    }

    @SuppressWarnings("UnusedReturnValue")
    public WTextField setListener(ListenerAction<? super WTextField> listener) {
        this.listener = listener;
        return this;
    }

    public WTextField setColor(int color) {
        textField.color = color;
        return this;
    }

    protected void notifyLsnr() {
        if (listener != null) listener.invoke(this);
    }

    static final class Field {

        private static final int MAX_LENGTH = 32;

        final int x, y, width, height;
        String text = "";
        boolean focused;
        int color = 14737632;
        private int cursor, selectionEnd, scroll;

        Field(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        private static Font font() {
            return Minecraft.getInstance().font;
        }

        private static String trim(String s, int width) {
            return font().plainSubstrByWidth(s, width);
        }

        private int innerWidth() {
            return width - 8;
        }

        void mouseClicked(int mx, int my, int button) {
            boolean inside = mx >= x && mx < x + width && my >= y && my < y + height;
            focused = inside;
            if (inside && button == 0) {
                String s = trim(text.substring(scroll), innerWidth());
                setCursor(trim(s, mx - x - 4).length() + scroll);
            }
        }

        boolean charTyped(char c) {
            if (!allowed(c)) return false;
            write(Character.toString(c));
            return true;
        }

        boolean keyPressed(int code) {
            boolean ctrl = ClientUtils.ctrlDown(), shift = ClientUtils.shiftDown();
            if (ctrl && code == InputConstants.KEY_A) {
                setCursor(text.length());
                setSelectionEnd(0);
            } else if (ctrl && code == InputConstants.KEY_C) {
                ClientUtils.setClipboard(selected());
            } else if (ctrl && code == InputConstants.KEY_V) {
                write(ClientUtils.getClipboard());
            } else if (ctrl && code == InputConstants.KEY_X) {
                ClientUtils.setClipboard(selected());
                write("");
            } else if (code == InputConstants.KEY_BACKSPACE) {
                if (ctrl) deleteWords(-1);
                else delete(-1);
            } else if (code == InputConstants.KEY_DELETE) {
                if (ctrl) deleteWords(1);
                else delete(1);
            } else if (code == InputConstants.KEY_HOME) {
                if (shift) setSelectionEnd(0);
                else setCursor(0);
            } else if (code == InputConstants.KEY_END) {
                if (shift) setSelectionEnd(text.length());
                else setCursor(text.length());
            } else if (code == InputConstants.KEY_LEFT) {
                move(-1, ctrl, shift);
            } else if (code == InputConstants.KEY_RIGHT) {
                move(1, ctrl, shift);
            } else return false;
            return true;
        }

        private void move(int dir, boolean ctrl, boolean shift) {
            if (shift) setSelectionEnd(ctrl ? word(dir, selectionEnd) : selectionEnd + dir);
            else if (ctrl) setCursor(word(dir, cursor));
            else setCursor(selectionEnd + dir);
        }

        private static boolean allowed(char c) {
            return c != 167 && c >= ' ' && c != 127;
        }

        private String selected() {
            return text.substring(Math.min(cursor, selectionEnd), Math.max(cursor, selectionEnd));
        }

        private void write(String s) {
            StringBuilder filtered = new StringBuilder();
            for (char c : s.toCharArray()) if (allowed(c)) filtered.append(c);
            int from = Math.min(cursor, selectionEnd), to = Math.max(cursor, selectionEnd);
            int room = MAX_LENGTH - text.length() - (from - to);
            String in = filtered.substring(0, Math.max(0, Math.min(room, filtered.length())));
            text = text.substring(0, from) + in + text.substring(to);
            setCursor(from + in.length());
        }

        private void delete(int n) {
            if (text.isEmpty()) return;
            if (selectionEnd != cursor) {
                write("");
                return;
            }
            int from = n < 0 ? cursor + n : cursor;
            int to = n < 0 ? cursor : cursor + n;
            String s = "";
            if (from >= 0) s = text.substring(0, from);
            if (to < text.length()) s += text.substring(to);
            text = s;
            if (n < 0) setCursor(selectionEnd + n);
        }

        private void deleteWords(int dir) {
            if (text.isEmpty()) return;
            if (selectionEnd != cursor) write("");
            else delete(word(dir, cursor) - cursor);
        }

        /** The position one word before or after {@code pos}. */
        private int word(int dir, int pos) {
            int k = pos;
            if (dir < 0) {
                while (k > 0 && text.charAt(k - 1) == ' ') k--;
                while (k > 0 && text.charAt(k - 1) != ' ') k--;
            } else {
                int length = text.length();
                k = text.indexOf(' ', k);
                if (k == -1) k = length;
                else while (k < length && text.charAt(k) == ' ') k++;
            }
            return k;
        }

        void setText(String s) {
            text = s.length() > MAX_LENGTH ? s.substring(0, MAX_LENGTH) : s;
            setCursor(text.length());
        }

        private void setCursor(int i) {
            cursor = Math.max(0, Math.min(i, text.length()));
            setSelectionEnd(cursor);
        }

        private void setSelectionEnd(int i) {
            int length = text.length();
            i = Math.max(0, Math.min(i, length));
            selectionEnd = i;
            if (scroll > length) scroll = length;
            String s = trim(text.substring(scroll), innerWidth());
            int end = s.length() + scroll;
            if (i == scroll) scroll -= font().plainSubstrByWidth(text, innerWidth(), true).length();
            if (i > end) scroll += i - end;
            else if (i <= scroll) scroll -= scroll - i;
            scroll = Math.max(0, Math.min(scroll, length));
        }

        void draw(JecaGui gui) {
            gui.fill(x - 1, y - 1, width + 2, height + 2, -6250336);
            gui.fill(x, y, width, height, -16777216);
            int j = cursor - scroll;
            int k = selectionEnd - scroll;
            String s = trim(text.substring(scroll), innerWidth());
            boolean inView = j >= 0 && j <= s.length();
            boolean showCursor = focused && inView;
            int left = x + 4;
            int top = y + (height - 8) / 2;
            int end = left;
            if (k > s.length()) k = s.length();
            if (!s.isEmpty()) {
                String before = inView ? s.substring(0, j) : s;
                gui.drawString(before, left, top, color);
                end = left + gui.getStringWidth(before) + 1;
            }
            boolean bar = cursor < text.length() || text.length() >= MAX_LENGTH;
            int cursorX = end;
            if (!inView) cursorX = j > 0 ? left + width : left;
            else if (bar) {
                cursorX = end - 1;
                end--;
            }
            if (!s.isEmpty() && inView && j < s.length()) gui.drawString(s.substring(j), end, top, color);
            if (showCursor) {
                if (bar) gui.fill(cursorX, top - 1, 1, 2 + font().lineHeight, -3092272);
                else gui.drawString("_", cursorX, top, color);
            }
            if (k != j) {
                int other = left + gui.getStringWidth(s.substring(0, Math.max(0, k)));
                int x0 = Math.min(cursorX, other - 1), x1 = Math.max(cursorX, other - 1);
                gui.highlight(Math.min(x0, x + width), top - 1, Math.min(x1, x + width), top + 1 + font().lineHeight);
            }
        }
    }
}
