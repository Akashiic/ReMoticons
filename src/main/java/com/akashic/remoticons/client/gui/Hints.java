package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

/** The small dark labels around the wheel, with the key drawn as a key cap inside the text. */
final class Hints {

    private static final String KEY_MARK = "\u0001";

    private Hints() {}

    /**
     * Draws the hint for a language key whose text has one {@code %s} where the key cap goes (or none). Returns the
     * hint's width.
     */
    static int draw(String langKey, int keyCode, double x, double y, boolean centered) {
        return draw(langKey, keyCode, x, y, centered, false);
    }

    /** As above; {@code right} puts the hint's right edge at {@code x}. */
    static int draw(String langKey, int keyCode, double x, double y, boolean centered, boolean right) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        String text = I18n.format(langKey, KEY_MARK);
        int at = text.indexOf(KEY_MARK);
        String before = (at < 0 ? text : text.substring(0, at)).trim();
        String after = at < 0 ? ""
            : text.substring(at + KEY_MARK.length())
                .trim();
        String key = at < 0 ? null : GameSettings.getKeyDisplayString(keyCode);
        int keyW = key == null ? 0 : (int) Math.max(12, Draw.width(font, key) + 6);
        int gap = 4;
        int w = (int) Math.ceil(16 + Draw.width(font, before));
        if (key != null) w += (before.isEmpty() ? 0 : gap) + keyW
            + (after.isEmpty() ? 0 : (int) Math.ceil(gap + Draw.width(font, after)));
        int h = 16;
        double x0 = centered ? Math.round(x - w / 2.0) : right ? x - w : x;
        Ui.panel(Ui.HINT, 64, 24, 8, x0, y, w, h, Ui.GOLD, 0xE6202B55, 0xE6141C3A);
        double tx = x0 + 8;
        Draw.text(font, before, tx, y + 4, Ui.TEXT_LIGHT, false);
        tx += Draw.width(font, before);
        if (key != null) {
            if (!before.isEmpty()) tx += gap;
            Ui.panel(Ui.KEY, 24, 24, 6, tx, y + 2, keyW, 12, Ui.GOLD, Ui.NAVY_LIGHT, Ui.NAVY);
            Draw.centeredText(font, key, tx + keyW / 2.0, y + 4, keyW, Ui.GOLD, false);
            tx += keyW + gap;
            Draw.text(font, after, tx, y + 4, Ui.TEXT_LIGHT, false);
        }
        return w;
    }
}
