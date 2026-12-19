package com.akashic.remoticons.client.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.anim.Clock;
import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.anim.Particles;
import com.akashic.remoticons.anim.Spring;
import com.akashic.remoticons.client.Sfx;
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
 *
 * <p>
 * The window rises in, the cards fall into place one after another, a card under the mouse lifts with a shine, the
 * emote being dragged trails sparks and leans with its speed, and it lands on the wheel with a burst.
 */
public class GuiEmoteEditor extends GuiScreen {

    private static final int COLUMNS = 4;
    private static final int GAP = 4;
    private static final int DRAG_THRESHOLD = 3;
    private static final double CLOSE_SECONDS = 0.16;

    private final WheelLayout working = WheelConfig.wheel();
    private final double openedAt = Clock.now();
    private final WheelFx fx = new WheelFx(openedAt);
    private final Particles ui = new Particles(200);
    private final Random random = new Random();
    private double last = openedAt;
    private GuiTextField search;
    private int scroll;
    private double cascadeAt = openedAt + 0.12;
    private final Map<String, Double> tileLit = new HashMap<>();
    private final Map<String, Double> shineAt = new HashMap<>();
    private final double[] buttonLit = new double[3];
    private double searchLit;
    private double closingAt = -1;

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
    private final Spring ghostX = new Spring(900, 0.75), ghostY = new Spring(900, 0.75);
    private double trailDebt;
    /** Emote picked by a click, waiting for a click on a slot. */
    private String selectedId;
    /** The tile under the mouse in the last frame, so its sound plays once when the mouse arrives. */
    private String lastHoverTile;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        fx.ambient = true;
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
        return EmoteSearch
            .filter(EmoteRegistry.all(), search.getText(), e -> com.akashic.remoticons.client.Emotes.name(e));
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

    private boolean closing() {
        return closingAt >= 0;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        FontRenderer font = fontRendererObj;
        double now = Clock.now();
        double dt = Math.max(0, Math.min(0.05, now - last));
        last = now;
        double t = now - openedAt;

        // Opening and closing: the window rises and settles, then sinks and fades.
        double open = Ease.outBack(Ease.clamp01(t / 0.32));
        double fadeIn = Ease.outCubic(t / 0.2);
        double shut = closing() ? Ease.inCubic((now - closingAt) / CLOSE_SECONDS) : 0;
        if (closing() && now - closingAt >= CLOSE_SECONDS) {
            finishClose();
            return;
        }
        double visible = fadeIn * (1 - shut);
        if (closing()) mouseX = mouseY = -1000;

        int over = slotAt(mouseX, mouseY);
        int drop = dragging && over >= 0 ? over : -1;
        int lightSlot = dragging ? -1 : over >= 0 && (working.get(over) != null || selectedId != null) ? over : -1;
        fx.update(now, dt, over, drop >= 0 ? -1 : lightSlot);
        ui.update(dt);

        Draw.alpha = (float) visible;
        drawGradientRect(0, 0, width, height, Draw.fade(0xC0101010, visible), Draw.fade(0xD0101010, visible));
        GL11.glPushMatrix();
        double cx = px + pw / 2.0, cy = py + ph / 2.0;
        GL11.glTranslated(cx, cy + 10 * (1 - Ease.outCubic(t / 0.3)) + 8 * shut, 0);
        double s = Ease.lerp(0.9, 1, open) - 0.04 * shut;
        GL11.glScaled(s, s, 1);
        GL11.glTranslated(-cx, -cy, 0);

        // Window and title bar.
        Ui.panel(Ui.WINDOW, 128, 128, 32, px, py, pw, ph, Ui.GOLD, Ui.CREAM, Ui.CREAM_DARK);
        Ui.panel(Ui.TITLE_BAR, 128, 40, 16, px + 4, py + 4, pw - 8, titleH, Ui.GOLD, Ui.NAVY_LIGHT, Ui.NAVY);
        titleBar(font, now, t, mouseX, mouseY, dt);

        // Sections slide in from their sides.
        double secIn = Ease.outCubic(Ease.progress(now, openedAt, 0.05, 0.3));
        GL11.glPushMatrix();
        GL11.glTranslated(-12 * (1 - secIn), 0, 0);
        Ui.panel(Ui.SECTION, 64, 64, 16, leftX, secY, leftW, secH, 0xFFD9C08A, 0xFFF9F5EE, 0xFFF1EADD);
        Draw.text(font, I18n.format("remoticons.editor.wheel"), leftX + 7, secY + 6, Ui.TEXT, false);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glTranslated(12 * (1 - secIn), 0, 0);
        Ui.panel(Ui.SECTION, 64, 64, 16, rightX, secY, rightW, secH, 0xFFD9C08A, 0xFFF9F5EE, 0xFFF1EADD);
        Draw.text(font, I18n.format("remoticons.editor.emotes"), rightX + 7, secY + 6, Ui.TEXT, false);
        GL11.glPopMatrix();

        // The wheel spins in.
        double wk = Ease.clamp01((t - 0.06) / 0.4);
        GL11.glPushMatrix();
        GL11.glTranslated(wheelX, wheelY, 0);
        double ws = Ease.lerp(0.6, 1, Ease.outBack(wk));
        GL11.glScaled(ws, ws, 1);
        GL11.glRotated(-35 * (1 - Ease.outCubic(wk)), 0, 0, 1);
        GL11.glTranslated(-wheelX, -wheelY, 0);
        float keep = Draw.alpha;
        Draw.alpha = (float) (keep * Ease.outCubic(wk * 2));
        WheelRenderer.draw(
            wheelX,
            wheelY,
            wheelR,
            working,
            fx,
            drop,
            dragging ? pressedSlot : -1,
            WheelRenderer.Center.PLAYER,
            mc.thePlayer,
            mouseX,
            mouseY);
        Draw.alpha = keep;
        GL11.glPopMatrix();

        searchBox(font, now, dt);
        grid(now, dt, mouseX, mouseY);
        footer(font, now, dt, mouseX, mouseY, over);

        // Sparks of the UI (trails, drops, the save button).
        Sparkles.draw(ui, 0, 0, 1, now);

        // What is being dragged, under the cursor: it lags a little behind and leans with its speed.
        if (dragging && pressedId != null) {
            ghostX.update(mouseX, dt);
            ghostY.update(mouseY, dt);
            Emote e = EmoteRegistry.get(pressedId);
            int g = (int) (tile * 0.85);
            double gx = ghostX.value, gy = ghostY.value;
            if (pressedSlot < 0) Draw.dashed(
                pressTileX + tile / 2.0,
                pressTileY + tile / 2.0,
                gx - g / 2.0 + 4,
                gy - g / 2.0 + 4,
                1.5,
                3,
                0xC0E9BE58);
            double speed = Math.hypot(ghostX.velocity, ghostY.velocity);
            trailDebt += dt * Math.min(60, speed * 0.25);
            while (trailDebt >= 1) {
                trailDebt -= 1;
                Particles.Particle p = ui.add(
                    gx - g / 2.0 + 4 + (random.nextDouble() - 0.5) * g * 0.6,
                    gy - g / 2.0 + 4 + (random.nextDouble() - 0.5) * g * 0.6,
                    -ghostX.velocity * 0.05,
                    -ghostY.velocity * 0.05 + 6,
                    0.5 + random.nextDouble() * 0.3,
                    1.5 + random.nextDouble() * 1.5,
                    WheelFx.GOLD_LIGHT);
                p.drag = 0.1;
                p.phase = random.nextDouble() * 10;
            }
            double lean = Math.max(-14, Math.min(14, ghostX.velocity * 0.02));
            if (e != null) {
                GL11.glPushMatrix();
                GL11.glTranslated(gx - g / 2.0 + 4, gy - g / 2.0 + 4, 0);
                GL11.glRotated(lean, 0, 0, 1);
                double lift = 1.08;
                GL11.glScaled(lift, lift, 1);
                Draw.rect(-g / 2.0 + 3, -g / 2.0 + 5, g / 2.0 + 3, g / 2.0 + 5, 0x40000000);
                drawTile(e, -g / 2, -g / 2, g, 1, 1, false, now);
                GL11.glPopMatrix();
            }
        }
        GL11.glPopMatrix();
        Draw.alpha = 1;
    }

    private void titleBar(FontRenderer font, double now, double t, int mouseX, int mouseY, double dt) {
        double ty = py + 4 + titleH / 2.0;
        double tin = Ease.outCubic(Ease.progress(now, openedAt, 0.1, 0.35));
        sparkle(px + 13, ty, 4 * (0.8 + 0.2 * Math.sin(now * 3)));
        Draw.text(
            font,
            I18n.format("remoticons.editor.title"),
            px + 22 - 8 * (1 - tin),
            py + 4 + (titleH - 8) / 2,
            Draw.fade(Ui.TEXT_LIGHT, tin),
            true);
        double moonX = px + pw * 0.62;
        // Light behind the moon, breathing; rays turning slowly.
        Draw.additive(true);
        Draw.glow(moonX, ty, 18, Draw.fade(0xFFFFE08A, 0.25 + 0.1 * Math.sin(now * 1.7)));
        Draw.additive(false);
        if (Ui.has(Ui.TITLE_MOON)) Draw.texture(Ui.TITLE_MOON, moonX - 48, ty - 10, 96, 20);
        else {
            Draw.line(moonX - 40, ty, moonX - 10, ty, 1, 0xA0E9BE58);
            Draw.line(moonX + 10, ty, moonX + 40, ty, 1, 0xA0E9BE58);
            Draw.moon(moonX, ty, 6, Ui.GOLD, Ui.NAVY);
        }
        // A shimmer passing along the title bar every few seconds.
        double cycle = (t * 0.25) % 1.0;
        if (cycle < 0.35) {
            double sx = px + 4 + (pw - 8) * (cycle / 0.35);
            Draw.scissor(null);
            Draw.additive(true);
            for (int k = 0; k < 5; k++) {
                double w = 3 + k * 4;
                Draw.rect(sx - w, py + 5, sx + w, py + 3 + titleH, Draw.fade(0xFFFFF1C8, 0.07));
            }
            Draw.additive(false);
        }
        sparkle(closeX - 12, ty, 3 * (0.8 + 0.2 * Math.sin(now * 3 + 2)));
        boolean closeLit = in(mouseX, mouseY, closeX, closeY, closeS, closeS);
        if (closeLit && buttonLit[2] < 0.05 && !closing()) Sfx.editorHover();
        buttonLit[2] = Ease.approach(buttonLit[2], closeLit ? 1 : 0, 14, dt);
        GL11.glPushMatrix();
        GL11.glTranslated(closeX + closeS / 2.0, closeY + closeS / 2.0, 0);
        GL11.glRotated(90 * Ease.outBack(buttonLit[2]), 0, 0, 1);
        double cs = 1 + 0.15 * buttonLit[2];
        GL11.glScaled(cs, cs, 1);
        double h = closeS / 2.0;
        if (Ui.has(Ui.CLOSE)) {
            Draw.texture(Ui.CLOSE, -h, -h, closeS, closeS);
            if (buttonLit[2] > 0.01 && Ui.has(Ui.CLOSE_HOVER)) {
                float keep = Draw.alpha;
                Draw.alpha = (float) (keep * buttonLit[2]);
                Draw.texture(Ui.CLOSE_HOVER, -h, -h, closeS, closeS);
                Draw.alpha = keep;
            }
        } else {
            int col = Draw.lerp(Ui.GOLD, 0xFFFFE08A, buttonLit[2]);
            Draw.line(-h + 2, -h + 2, h - 2, h - 2, 1.8, col);
            Draw.line(h - 2, -h + 2, -h + 2, h - 2, 1.8, col);
        }
        GL11.glPopMatrix();
    }

    private void searchBox(FontRenderer font, double now, double dt) {
        int sx = rightX + 6, sy = secY + 18, sw = rightW - 12, sh = 16;
        searchLit = Ease.approach(searchLit, search.isFocused() ? 1 : 0, 12, dt);
        if (searchLit > 0.01) {
            Draw.additive(true);
            for (int k = 1; k <= 3; k++) Draw.box(
                sx - k,
                sy - k,
                sx + sw + k,
                sy + sh + k,
                1,
                Draw.fade(0xFFFFE08A, searchLit * (0.3 - k * 0.08)),
                0,
                0);
            Draw.additive(false);
        }
        Ui.panel(Ui.SEARCH, 64, 24, 10, sx, sy, sw, sh, 0xFFCDB98F, 0xFFFFFFFF, 0xFFF4EFE6);
        GL11.glPushMatrix();
        GL11.glTranslated(sx + 9, sy + 8, 0);
        double ss = 1 + 0.12 * searchLit * (0.5 + 0.5 * Math.sin(now * 5));
        GL11.glScaled(ss, ss, 1);
        if (Ui.has(Ui.SEARCH_ICON)) Draw.texture(Ui.SEARCH_ICON, -5, -5, 10, 10);
        else {
            Draw.ring(-0.5, -1, 3, 4.2, Ui.TEXT_MUTED);
            Draw.line(2, 1.5, 4.5, 4, 1.5, Ui.TEXT_MUTED);
        }
        GL11.glPopMatrix();
        if (search.getText()
            .isEmpty() && !search.isFocused()) {
            Draw.text(font, I18n.format("remoticons.editor.search"), sx + 18, sy + 4, Ui.TEXT_MUTED, false);
        }
        if (Draw.alpha > 0.5f) search.drawTextBox();
    }

    private void grid(double now, double dt, int mouseX, int mouseY) {
        List<Emote> list = shown();
        int cols = columnsShown(), rows = visibleRows();
        int left = gridLeft();
        int hoveredTile = dragging ? -1 : tileAt(mouseX, mouseY);
        String hoveredId = hoveredTile >= 0 && hoveredTile < list.size() ? list.get(hoveredTile)
            .id() : null;
        if (hoveredId != null && !hoveredId.equals(lastHoverTile) && !closing()) Sfx.editorHover();
        lastHoverTile = hoveredId;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            int i = (r + scroll) * cols + c;
            if (i >= list.size()) break;
            Emote e = list.get(i);
            int tx = left + c * (tile + GAP), ty = gridY + r * (tile + GAP);
            boolean hov = i == hoveredTile;
            double lit = tileLit.getOrDefault(e.id(), 0.0);
            double target = hov ? 1 : 0;
            if (hov && lit < 0.05) shineAt.put(e.id(), now);
            lit = Ease.approach(lit, target, 16, dt);
            tileLit.put(e.id(), lit);
            boolean selected = e.id()
                .equals(selectedId)
                || dragging && pressedSlot < 0
                    && e.id()
                        .equals(pressedId);
            // Falling into place, one after another.
            double k = Ease.progress(now, cascadeAt, (r * cols + c) * 0.035, 0.32);
            if (k <= 0) continue;
            double drop = Ease.outBack(k);
            float keep = Draw.alpha;
            Draw.alpha = (float) (keep * Ease.outCubic(k * 1.5));
            GL11.glPushMatrix();
            GL11.glTranslated(tx + tile / 2.0, ty + tile / 2.0 - 10 * (1 - Ease.outCubic(k)) - 2 * lit, 0);
            double sc = Ease.lerp(0.6, 1, drop) * (1 + 0.06 * lit);
            GL11.glScaled(sc, sc, 1);
            if (lit > 0.02)
                Draw.rect(-tile / 2.0 + 2, -tile / 2.0 + 4, tile / 2.0 + 2, tile / 2.0 + 4, Draw.fade(0x40000000, lit));
            drawTile(e, -tile / 2, -tile / 2, tile, selected ? 1 : 0, lit, working.indexOf(e.id()) >= 0, now);
            GL11.glPopMatrix();
            Draw.alpha = keep;
            // A diagonal shine crossing the card when the mouse arrives.
            Double at = shineAt.get(e.id());
            if (at != null && now - at < 0.5 && k >= 1 && closingAt < 0) {
                double p = (now - at) / 0.5;
                Draw.scissor(new double[] { tx, ty - 2 * lit, tile, tile });
                Draw.additive(true);
                double sx = tx - tile + p * tile * 2.4;
                for (int w = 0; w < 3; w++) {
                    double half = 3 + w * 3;
                    Draw.line(
                        sx - half,
                        ty + tile + 4,
                        sx + tile * 0.6 - half,
                        ty - 4,
                        half * 0.9,
                        Draw.fade(0xFFFFFFFF, 0.12));
                }
                Draw.additive(false);
                Draw.scissor(null);
            }
        }
        if (list.isEmpty()) {
            Draw.centeredText(
                fontRendererObj,
                I18n.format("remoticons.editor.none"),
                rightX + rightW / 2.0,
                gridY + 10,
                rightW - 12,
                Ui.TEXT_MUTED,
                false);
        }
        int totalRows = (list.size() + cols - 1) / cols;
        if (totalRows > rows) {
            int bx = rightX + rightW - 5;
            Draw.rect(bx, gridY, bx + 2, gridY + gridH, 0x40000000);
            double h = gridH * (double) rows / totalRows;
            double y = gridY + (gridH - h) * scroll / (totalRows - rows);
            Draw.rect(bx, y, bx + 2, y + h, Ui.GOLD);
        }
    }

    private void footer(FontRenderer font, double now, double dt, int mouseX, int mouseY, int over) {
        int fy = footY + 6;
        double fin = Ease.outCubic(Ease.progress(now, openedAt, 0.2, 0.3));
        GL11.glPushMatrix();
        GL11.glTranslated(0, 8 * (1 - fin), 0);
        // The mouse icon nods, as if clicking, every couple of seconds.
        double nod = Math.max(0, Math.sin(now * 3)) > 0.97 ? 1 : 0;
        if (Ui.has(Ui.MOUSE)) Draw.texture(Ui.MOUSE, px + 12, fy + nod, 10, 14);
        else {
            Draw.box(px + 12, fy, px + 21, fy + 14, 1, Ui.TEXT, Ui.CREAM, Ui.CREAM);
            Draw.line(px + 16.5, fy + 1, px + 16.5, fy + 5, 1, Ui.TEXT);
        }
        String hint = over >= 0 && working.get(over) != null && !dragging ? "remoticons.editor.hint_slot"
            : selectedId != null ? "remoticons.editor.hint_selected" : "remoticons.editor.hint";
        Draw.text(font, I18n.format(hint), px + 28, fy + 3, Ui.TEXT, false);
        button(0, I18n.format("remoticons.editor.cancel"), cancelX, fy - 2, false, mouseX, mouseY, now, dt);
        button(1, I18n.format("remoticons.editor.save"), saveX, fy - 2, true, mouseX, mouseY, now, dt);
        GL11.glPopMatrix();
    }

    private void sparkle(double x, double y, double r) {
        if (Ui.has(Ui.SPARKLE)) Draw.texture(Ui.SPARKLE, x - r, y - r, 2 * r, 2 * r);
        else Draw.sparkle(x, y, r, Ui.GOLD);
    }

    private void drawTile(Emote e, int x, int y, int size, double selected, double hovered, boolean onWheel,
        double time) {
        if (selected > 0) {
            double pulse = 0.5 + 0.5 * Math.sin(time * 5);
            Draw.additive(true);
            Draw.box(x - 3, y - 3, x + size + 3, y + size + 3, 3, Draw.fade(0xFFFFE08A, 0.25 + 0.25 * pulse), 0, 0);
            Draw.additive(false);
            // Two sparkles circling the chosen card.
            for (int k = 0; k < 2; k++) {
                double a = time * 2.2 + k * Math.PI;
                double ox = x + size / 2.0 + Math.cos(a) * size * 0.58, oy = y + size / 2.0 + Math.sin(a) * size * 0.58;
                Draw.additive(true);
                Draw.sparkle(ox, oy, 2.5, Draw.fade(0xFFFFE7A3, 0.9));
                Draw.glow(ox, oy, 5, Draw.fade(0xFFFFE7A3, 0.3));
                Draw.additive(false);
            }
        }
        ResourceLocation tex = selected > 0 ? Ui.TILE_SELECTED : Ui.TILE;
        int border = selected > 0 ? 0xFFFFD86B : Draw.lerp(0xFFCFB57A, Ui.GOLD, hovered);
        Ui.panel(tex, 64, 64, 12, x, y, size, size, border, 0xFFFBF7F0, Ui.CREAM_DARK);
        if (selected <= 0 && hovered > 0.01 && Ui.has(Ui.TILE_HOVER)) {
            float keep = Draw.alpha;
            Draw.alpha = (float) (keep * hovered);
            Draw.nineSlice(Ui.TILE_HOVER, 64, 64, 12, Ui.TEX_SCALE, x, y, size, size);
            Draw.alpha = keep;
        }
        double icon = size * 0.52;
        double bob = hovered * Math.sin(time * 6) * 0.8;
        EmoteIcons.draw(e, x + (size - icon) / 2, y + size * 0.1 + bob, icon, Ui.TEXT);
        Draw.centeredText(
            fontRendererObj,
            com.akashic.remoticons.client.Emotes.name(e),
            x + size / 2.0,
            y + size * 0.68,
            size - 4,
            Ui.TEXT,
            false);
        if (onWheel) {
            Draw.additive(true);
            Draw.glow(x + size - 5, y + 5, 4, Draw.fade(0xFFFFE08A, 0.5));
            Draw.additive(false);
            Draw.disc(x + size - 5, y + 5, 2, Ui.GOLD);
        }
    }

    private void button(int id, String label, int x, int y, boolean dark, int mouseX, int mouseY, double now,
        double dt) {
        boolean hov = in(mouseX, mouseY, x, y, buttonW, buttonH);
        boolean down = hov && Mouse.isButtonDown(0);
        if (hov && buttonLit[id] < 0.05 && !closing()) Sfx.editorHover();
        buttonLit[id] = Ease.approach(buttonLit[id], hov ? 1 : 0, 14, dt);
        double lit = buttonLit[id];
        GL11.glPushMatrix();
        GL11.glTranslated(x + buttonW / 2.0, y + buttonH / 2.0 - lit, 0);
        double s = down ? 0.95 : 1 + 0.03 * lit;
        GL11.glScaled(s, s, 1);
        double bx = -buttonW / 2.0, by = -buttonH / 2.0;
        if (lit > 0.01) {
            Draw.additive(true);
            Draw.box(bx - 2, by - 2, bx + buttonW + 2, by + buttonH + 2, 2, Draw.fade(0xFFFFE08A, 0.3 * lit), 0, 0);
            Draw.additive(false);
        }
        ResourceLocation base = dark ? Ui.BUTTON_DARK : Ui.BUTTON_LIGHT;
        ResourceLocation hover = dark ? Ui.BUTTON_DARK_HOVER : Ui.BUTTON_LIGHT_HOVER;
        if (dark) Ui.panel(base, 96, 32, 12, bx, by, buttonW, buttonH, Ui.GOLD, Ui.NAVY_LIGHT, Ui.NAVY);
        else Ui.panel(base, 96, 32, 12, bx, by, buttonW, buttonH, Ui.GOLD, Ui.CREAM, Ui.CREAM_DARK);
        if (lit > 0.01 && Ui.has(hover)) {
            float keep = Draw.alpha;
            Draw.alpha = (float) (keep * lit);
            Draw.nineSlice(hover, 96, 32, 12, Ui.TEX_SCALE, bx, by, buttonW, buttonH);
            Draw.alpha = keep;
        }
        Draw.centeredText(fontRendererObj, label, 0, -4, buttonW - 6, dark ? Ui.TEXT_LIGHT : Ui.TEXT, false);
        GL11.glPopMatrix();
    }

    // ---------------------------------------------------------------- input

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (closing()) return;
        search.mouseClicked(x, y, button);
        if (button == 1) {
            int s = slotAt(x, y);
            if (s >= 0 && working.get(s) != null) {
                working.clear(s);
                fx.poof(s);
                Sfx.play(Sfx.EDITOR_REMOVE);
            } else if (s >= 0) {
                Sfx.play(Sfx.EDITOR_INVALID); // nothing to take off an empty slot
            }
            selectedId = null;
            return;
        }
        if (button != 0) return;
        if (in(x, y, closeX, closeY, closeS, closeS) || in(x, y, cancelX, footY + 4, buttonW, buttonH)) {
            close(false);
            return;
        }
        if (in(x, y, saveX, footY + 4, buttonW, buttonH)) {
            for (int k = 0; k < 30; k++) {
                double a = random.nextDouble() * Math.PI * 2, v = 30 + random.nextDouble() * 60;
                Particles.Particle p = ui.add(
                    saveX + buttonW / 2.0,
                    footY + 4 + buttonH / 2.0,
                    Math.cos(a) * v,
                    Math.sin(a) * v,
                    0.5 + random.nextDouble() * 0.3,
                    2 + random.nextDouble() * 2,
                    WheelFx.GOLD_LIGHT);
                p.drag = 0.03;
                p.phase = random.nextDouble() * 10;
            }
            close(true);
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
            Sfx.play(Sfx.EDITOR_PICKUP);
            ghostX.snap(x);
            ghostY.snap(y);
        }
    }

    @Override
    protected void mouseMovedOrUp(int x, int y, int which) {
        if (which != 0) return;
        int s = slotAt(x, y);
        if (dragging) {
            if (pressedSlot >= 0) {
                if (s >= 0) {
                    working.swap(pressedSlot, s);
                    fx.pop(s);
                    if (working.get(pressedSlot) != null) fx.pop(pressedSlot);
                    Sfx.play(Sfx.EDITOR_DROP);
                } else if (s == WheelGeometry.NONE) {
                    working.clear(pressedSlot);
                    fx.poof(pressedSlot);
                    Sfx.play(Sfx.EDITOR_REMOVE);
                } else {
                    Sfx.play(Sfx.EDITOR_INVALID); // let go on the centre: the emote stays where it was
                }
            } else if (s >= 0) {
                int was = working.indexOf(pressedId);
                working.set(s, pressedId);
                fx.pop(s);
                if (was >= 0 && was != s && working.get(was) != null) fx.pop(was);
                Sfx.play(Sfx.EDITOR_DROP);
            } else {
                Sfx.play(Sfx.EDITOR_INVALID); // a card let go outside the wheel goes back to its place
            }
        } else if (pressedSlot < 0 && pressedId != null) {
            // A click on a tile picks it; a click on the same tile again lets it go.
            selectedId = pressedId.equals(selectedId) ? null : pressedId;
            if (selectedId != null) Sfx.play(Sfx.EDITOR_PICKUP);
        } else if (pressedSlot >= 0 && selectedId != null) {
            working.set(pressedSlot, selectedId);
            fx.pop(pressedSlot);
            Sfx.play(Sfx.EDITOR_DROP);
            selectedId = null;
        } else if (pressedSlot >= 0 && pressedId == null) {
            Sfx.play(Sfx.EDITOR_INVALID); // an empty slot clicked with no card chosen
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
            int before = scroll;
            scroll += d > 0 ? -1 : 1;
            clampScroll();
            if (scroll != before) cascadeAt = Clock.now() - 0.1;
        }
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close(false);
            return;
        }
        String before = search.getText();
        if (search.textboxKeyTyped(c, keyCode)) {
            scroll = 0;
            clampScroll();
            if (!before.equals(search.getText())) cascadeAt = Clock.now() - 0.15;
        }
    }

    @Override
    public void updateScreen() {
        search.updateCursorCounter();
    }

    /** Starts the closing animation; the screen goes when it ends. */
    private void close(boolean save) {
        if (closing()) return;
        if (save) WheelConfig.save(working);
        closingAt = Clock.now();
        Sfx.stopHovers();
        Sfx.play(save ? Sfx.EDITOR_SAVE : Sfx.EDITOR_CANCEL);
    }

    private void finishClose() {
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
