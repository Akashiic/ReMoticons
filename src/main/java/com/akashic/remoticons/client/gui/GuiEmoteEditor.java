package com.akashic.remoticons.client.gui;

import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.akashic.remoticons.client.WheelConfig;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.emote.EmoteSearch;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

/**
 * "Organizar emotes": the player's wheel on the left, their emotes on the right. An emote is dragged onto a slot (or
 * clicked, then the slot clicked); a slot dragged onto another swaps them, dragged off the wheel or right-clicked
 * empties it. Nothing is kept until "Salvar".
 */
public class GuiEmoteEditor extends GuiScreen {

    private static final int COLUMNS = 4;
    private static final int GAP = 4;
    private static final int DRAG_THRESHOLD = 3;

    private final WheelLayout working = WheelConfig.wheel();
    private final long openedAt = System.nanoTime();
    private GuiTextField search;
    private int scroll;

    // Layout, computed in initGui.
    private int px, py, pw, ph;
    private int titleH;
    private int leftX, leftW, rightX, rightW, secY, secH;
    private double wheelX, wheelY, wheelR;
    private int gridX, gridY, gridH, tile;
    private int footY, saveX, cancelX, buttonW, buttonH;
    private int closeX, closeY, closeS;

    // Dragging.
    private String pressedId;
    private int pressedSlot = -1;
    private int pressX, pressY, pressTileX, pressTileY;
    private boolean dragging;
    /** Emote picked by a click, waiting for a click on a slot. */
    private String selectedId;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        pw = Math.min(width - 16, 460);
        ph = Math.min(height - 16, 260);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        titleH = 22;
        secY = py + titleH + 10;
        int footH = 28;
        secH = py + ph - footH - 8 - secY;
        leftX = px + 8;
        leftW = (pw - 22) * 47 / 100;
        rightX = leftX + leftW + 6;
        rightW = px + pw - 8 - rightX;

        wheelR = Math.max(30, Math.min(leftW - 16, secH - 26) / 2.0 - 2);
        wheelX = leftX + leftW / 2.0;
        wheelY = secY + 16 + (secH - 16) / 2.0;

        String old = search == null ? "" : search.getText();
        search = new GuiTextField(fontRendererObj, rightX + 22, secY + 21, rightW - 34, 12);
        search.setEnableBackgroundDrawing(false);
        search.setMaxStringLength(32);
        search.setTextColor(Ui.TEXT & 0xFFFFFF);
        search.setText(old);

        gridX = rightX + 6;
        gridY = secY + 40;
        gridH = secY + secH - 6 - gridY;
        tile = Math.max(24, (rightW - 12 - (COLUMNS - 1) * GAP) / COLUMNS);
        tile = Math.min(tile, Math.max(24, (gridH - GAP) / 2));

        footY = py + ph - footH - 4;
        buttonH = 18;
        buttonW = Math.min(80, (pw - 40) / 4);
        saveX = px + pw - 10 - buttonW;
        cancelX = saveX - 8 - buttonW;
        closeS = 12;
        closeX = px + pw - 8 - closeS - 4;
        closeY = py + 4 + (titleH - closeS) / 2;
        clampScroll();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private List<Emote> shown() {
        return EmoteSearch.filter(EmoteRegistry.all(), search.getText(), e -> I18n.format(e.nameKey()));
    }

    private int visibleRows() {
        return Math.max(1, (gridH + GAP) / (tile + GAP));
    }

    private int columnsShown() {
        return Math.max(1, Math.min(COLUMNS, (rightW - 12 + GAP) / (tile + GAP)));
    }

    private void clampScroll() {
        if (search == null) return;
        int rows = (shown().size() + columnsShown() - 1) / columnsShown();
        scroll = Math.max(0, Math.min(scroll, rows - visibleRows()));
    }

    /** Index in {@link #shown()} of the tile under the point, or -1. */
    private int tileAt(int x, int y) {
        int cols = columnsShown();
        int left = gridLeft();
        if (x < left || y < gridY || y >= gridY + gridH) return -1;
        int c = (x - left) / (tile + GAP), r = (y - gridY) / (tile + GAP);
        if (c >= cols || r >= visibleRows()) return -1;
        if ((x - left) % (tile + GAP) >= tile || (y - gridY) % (tile + GAP) >= tile) return -1;
        int i = (r + scroll) * cols + c;
        return i < shown().size() ? i : -1;
    }

    private int gridLeft() {
        int cols = columnsShown();
        return rightX + (rightW - (cols * tile + (cols - 1) * GAP)) / 2;
    }

    /** Slot of the editor's wheel under the point; {@link WheelGeometry#CENTER} or {@link WheelGeometry#NONE}. */
    private int slotAt(int x, int y) {
        return WheelGeometry
            .hit(x - wheelX, y - wheelY, WheelRenderer.SLICE_INNER * wheelR, wheelR * 1.08, WheelLayout.SLOTS);
    }

    private static boolean in(int x, int y, double x0, double y0, double w, double h) {
        return x >= x0 && y >= y0 && x < x0 + w && y < y0 + h;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        FontRenderer font = fontRendererObj;
        float time = (System.nanoTime() - openedAt) / 1e9f;
        drawDefaultBackground();

        // Window and title bar.
        Ui.panel(Ui.WINDOW, 128, 128, 32, px, py, pw, ph, Ui.GOLD, Ui.CREAM, Ui.CREAM_DARK);
        Ui.panel(Ui.TITLE_BAR, 128, 40, 16, px + 4, py + 4, pw - 8, titleH, Ui.GOLD, Ui.NAVY_LIGHT, Ui.NAVY);
        sparkle(px + 13, py + 4 + titleH / 2.0, 4);
        font.drawString(
            I18n.format("remoticons.editor.title"),
            px + 22,
            py + 4 + (titleH - 8) / 2,
            Ui.TEXT_LIGHT,
            true);
        double moonX = px + pw * 0.62, moonY = py + 4 + titleH / 2.0;
        if (Ui.has(Ui.TITLE_MOON)) Draw.texture(Ui.TITLE_MOON, moonX - 48, moonY - 10, 96, 20);
        else {
            Draw.line(moonX - 40, moonY, moonX - 10, moonY, 1, 0xA0E9BE58);
            Draw.line(moonX + 10, moonY, moonX + 40, moonY, 1, 0xA0E9BE58);
            Draw.moon(moonX, moonY, 6, Ui.GOLD, Ui.NAVY);
        }
        sparkle(closeX - 12, moonY, 3);
        boolean closeLit = in(mouseX, mouseY, closeX, closeY, closeS, closeS);
        ResourceLocation closeTex = closeLit ? Ui.CLOSE_HOVER : Ui.CLOSE;
        if (Ui.has(closeTex)) Draw.texture(closeTex, closeX, closeY, closeS, closeS);
        else {
            int col = closeLit ? 0xFFFFE08A : Ui.GOLD;
            Draw.line(closeX + 2, closeY + 2, closeX + closeS - 2, closeY + closeS - 2, 1.8, col);
            Draw.line(closeX + closeS - 2, closeY + 2, closeX + 2, closeY + closeS - 2, 1.8, col);
        }

        // Sections.
        Ui.panel(Ui.SECTION, 64, 64, 16, leftX, secY, leftW, secH, 0xFFD9C08A, 0xFFF9F5EE, 0xFFF1EADD);
        Ui.panel(Ui.SECTION, 64, 64, 16, rightX, secY, rightW, secH, 0xFFD9C08A, 0xFFF9F5EE, 0xFFF1EADD);
        font.drawString(I18n.format("remoticons.editor.wheel"), leftX + 7, secY + 6, Ui.TEXT);
        font.drawString(I18n.format("remoticons.editor.emotes"), rightX + 7, secY + 6, Ui.TEXT);

        // The wheel.
        int over = slotAt(mouseX, mouseY);
        int drop = dragging && over >= 0 ? over : -1;
        int hover = dragging ? -2 : over >= 0 && (working.get(over) != null || selectedId != null) ? over : -2;
        WheelLayout view = working;
        if (dragging && pressedSlot >= 0) {
            view = working.copy();
            view.clear(pressedSlot);
        }
        WheelRenderer.draw(
            wheelX,
            wheelY,
            wheelR,
            view,
            hover,
            drop,
            WheelRenderer.Center.PLAYER,
            time,
            mc.thePlayer,
            mouseX,
            mouseY);

        // Search box.
        int sx = rightX + 6, sy = secY + 18, sw = rightW - 12, sh = 16;
        Ui.panel(Ui.SEARCH, 64, 24, 10, sx, sy, sw, sh, 0xFFCDB98F, 0xFFFFFFFF, 0xFFF4EFE6);
        if (Ui.has(Ui.SEARCH_ICON)) Draw.texture(Ui.SEARCH_ICON, sx + 4, sy + 3, 10, 10);
        else {
            Draw.ring(sx + 8.5, sy + 7, 3, 4.2, Ui.TEXT_MUTED);
            Draw.line(sx + 11, sy + 9.5, sx + 13.5, sy + 12, 1.5, Ui.TEXT_MUTED);
        }
        if (search.getText()
            .isEmpty() && !search.isFocused()) {
            font.drawString(I18n.format("remoticons.editor.search"), sx + 18, sy + 4, Ui.TEXT_MUTED);
        }
        search.drawTextBox();

        // Emote grid.
        List<Emote> list = shown();
        int cols = columnsShown(), rows = visibleRows();
        int left = gridLeft();
        int hoveredTile = dragging ? -1 : tileAt(mouseX, mouseY);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            int i = (r + scroll) * cols + c;
            if (i >= list.size()) break;
            Emote e = list.get(i);
            int tx = left + c * (tile + GAP), ty = gridY + r * (tile + GAP);
            boolean selected = e.id()
                .equals(selectedId)
                || dragging && pressedSlot < 0
                    && e.id()
                        .equals(pressedId);
            drawTile(e, tx, ty, tile, selected, i == hoveredTile, working.indexOf(e.id()) >= 0, time);
        }
        if (list.isEmpty()) {
            Draw.centeredText(
                font,
                I18n.format("remoticons.editor.none"),
                rightX + rightW / 2.0,
                gridY + 10,
                rightW - 12,
                Ui.TEXT_MUTED,
                false);
        }
        int totalRows = (list.size() + cols - 1) / cols;
        if (totalRows > rows) {
            // Scroll bar along the grid's right edge.
            int bx = rightX + rightW - 5;
            Draw.rect(bx, gridY, bx + 2, gridY + gridH, 0x40000000);
            double h = gridH * (double) rows / totalRows;
            double y = gridY + (gridH - h) * scroll / (totalRows - rows);
            Draw.rect(bx, y, bx + 2, y + h, Ui.GOLD);
        }

        // Footer.
        int fy = footY + 6;
        if (Ui.has(Ui.MOUSE)) Draw.texture(Ui.MOUSE, px + 12, fy, 10, 14);
        else {
            Draw.box(px + 12, fy, px + 21, fy + 14, 1, Ui.TEXT, Ui.CREAM, Ui.CREAM);
            Draw.line(px + 16.5, fy + 1, px + 16.5, fy + 5, 1, Ui.TEXT);
        }
        String hint = over >= 0 && working.get(over) != null && !dragging ? "remoticons.editor.hint_slot"
            : selectedId != null ? "remoticons.editor.hint_selected" : "remoticons.editor.hint";
        font.drawString(I18n.format(hint), px + 28, fy + 3, Ui.TEXT);
        button(I18n.format("remoticons.editor.cancel"), cancelX, fy - 2, false, mouseX, mouseY);
        button(I18n.format("remoticons.editor.save"), saveX, fy - 2, true, mouseX, mouseY);

        // What is being dragged, under the cursor.
        if (dragging && pressedId != null) {
            Emote e = EmoteRegistry.get(pressedId);
            int g = (int) (tile * 0.85);
            if (pressedSlot < 0)
                Draw.dashed(pressTileX + tile / 2.0, pressTileY + tile / 2.0, mouseX, mouseY, 1.5, 3, 0xC0E9BE58);
            // Held by its lower right corner, as in the design, so the slot under the cursor stays visible.
            if (e != null) drawTile(e, mouseX - g + 4, mouseY - g + 4, g, true, false, false, time);
        }
    }

    private void sparkle(double x, double y, double r) {
        if (Ui.has(Ui.SPARKLE)) Draw.texture(Ui.SPARKLE, x - r, y - r, 2 * r, 2 * r);
        else Draw.sparkle(x, y, r, Ui.GOLD);
    }

    private void drawTile(Emote e, int x, int y, int size, boolean selected, boolean hovered, boolean onWheel,
        float time) {
        if (selected) {
            double pulse = 0.5 + 0.5 * Math.sin(time * 5);
            int a = (int) (0x50 + 0x40 * pulse);
            Draw.rect(x - 2, y - 2, x + size + 2, y + size + 2, a << 24 | 0xF6D57A);
        }
        ResourceLocation tex = selected ? Ui.TILE_SELECTED : hovered ? Ui.TILE_HOVER : Ui.TILE;
        int border = selected ? 0xFFFFD86B : hovered ? Ui.GOLD : 0xFFCFB57A;
        Ui.panel(
            tex,
            64,
            64,
            12,
            x,
            y,
            size,
            size,
            border,
            hovered || selected ? 0xFFFFFCF4 : 0xFFFBF7F0,
            Ui.CREAM_DARK);
        double icon = size * 0.52;
        EmoteIcons.draw(e, x + (size - icon) / 2, y + size * 0.1, icon, Ui.TEXT);
        Draw.centeredText(
            fontRendererObj,
            I18n.format(e.nameKey()),
            x + size / 2.0,
            y + size * 0.68,
            size - 4,
            Ui.TEXT,
            false);
        if (onWheel) Draw.disc(x + size - 5, y + 5, 2, Ui.GOLD);
    }

    private void button(String label, int x, int y, boolean dark, int mouseX, int mouseY) {
        boolean lit = in(mouseX, mouseY, x, y, buttonW, buttonH);
        ResourceLocation tex = dark ? (lit ? Ui.BUTTON_DARK_HOVER : Ui.BUTTON_DARK)
            : (lit ? Ui.BUTTON_LIGHT_HOVER : Ui.BUTTON_LIGHT);
        if (dark) Ui.panel(tex, 96, 32, 12, x, y, buttonW, buttonH, Ui.GOLD, lit ? 0xFF33468A : Ui.NAVY_LIGHT, Ui.NAVY);
        else Ui.panel(tex, 96, 32, 12, x, y, buttonW, buttonH, Ui.GOLD, lit ? 0xFFFFFFFF : Ui.CREAM, Ui.CREAM_DARK);
        Draw.centeredText(
            fontRendererObj,
            label,
            x + buttonW / 2.0,
            y + (buttonH - 8) / 2.0,
            buttonW - 6,
            dark ? Ui.TEXT_LIGHT : Ui.TEXT,
            false);
    }

    // ---------------------------------------------------------------- input

    @Override
    protected void mouseClicked(int x, int y, int button) {
        search.mouseClicked(x, y, button);
        if (button == 1) {
            int s = slotAt(x, y);
            if (s >= 0) working.clear(s);
            selectedId = null;
            return;
        }
        if (button != 0) return;
        if (in(x, y, closeX, closeY, closeS, closeS) || in(x, y, cancelX, footY + 4, buttonW, buttonH)) {
            close();
            return;
        }
        if (in(x, y, saveX, footY + 4, buttonW, buttonH)) {
            WheelConfig.save(working);
            close();
            return;
        }
        int t = tileAt(x, y);
        if (t >= 0) {
            pressedId = shown().get(t)
                .id();
            pressedSlot = -1;
            int cols = columnsShown();
            pressTileX = gridLeft() + (t % cols) * (tile + GAP);
            pressTileY = gridY + (t / cols - scroll) * (tile + GAP);
        } else {
            int s = slotAt(x, y);
            if (s >= 0) {
                pressedSlot = s;
                pressedId = working.get(s);
            } else {
                selectedId = null;
                return;
            }
        }
        pressX = x;
        pressY = y;
        dragging = false;
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long since) {
        if (button == 0 && pressedId != null
            && !dragging
            && Math.abs(x - pressX) + Math.abs(y - pressY) > DRAG_THRESHOLD) {
            dragging = true;
            selectedId = null;
        }
    }

    @Override
    protected void mouseMovedOrUp(int x, int y, int which) {
        if (which != 0) return;
        int s = slotAt(x, y);
        if (dragging) {
            if (pressedSlot >= 0) {
                if (s >= 0) working.swap(pressedSlot, s);
                else if (s == WheelGeometry.NONE) working.clear(pressedSlot);
            } else if (s >= 0) {
                working.set(s, pressedId);
            }
        } else if (pressedSlot < 0 && pressedId != null) {
            // A click on a tile picks it; a click on the same tile again lets it go.
            selectedId = pressedId.equals(selectedId) ? null : pressedId;
        } else if (pressedSlot >= 0 && selectedId != null) {
            working.set(pressedSlot, selectedId);
            selectedId = null;
        }
        pressedId = null;
        pressedSlot = -1;
        dragging = false;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            scroll += d > 0 ? -1 : 1;
            clampScroll();
        }
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        if (search.textboxKeyTyped(c, keyCode)) {
            scroll = 0;
            clampScroll();
        }
    }

    @Override
    public void updateScreen() {
        search.updateCursorCounter();
    }

    private void close() {
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
