package com.akashic.remoticons.wheel;

import java.util.Arrays;
import java.util.List;

/** The emote ids on the wheel, slot by slot (null for an empty slot). Slot 0 is at the top, then clockwise. */
public final class WheelLayout {

    public static final int SLOTS = 8;

    /**
     * The wheel of a new player: empty. The mod has no emotes of its own; they all come from the server, and the
     * player puts them on the wheel in the editor.
     */
    public static final String[] DEFAULT = { "", "", "", "", "", "", "", "" };

    private final String[] slots = new String[SLOTS];

    public WheelLayout() {}

    public WheelLayout(String[] ids) {
        for (int i = 0; i < SLOTS && ids != null && i < ids.length; i++) set(i, ids[i]);
    }

    public static WheelLayout defaults() {
        return new WheelLayout(DEFAULT);
    }

    public String get(int slot) {
        return slots[slot];
    }

    /**
     * Puts the emote in the slot. An emote is on the wheel once: if it was in another slot, that slot takes what this
     * one held (so dragging onto the wheel swaps instead of duplicating).
     */
    public void set(int slot, String id) {
        if (id != null && id.trim()
            .isEmpty()) id = null;
        if (id != null) {
            int at = indexOf(id);
            if (at == slot) return;
            if (at >= 0) slots[at] = slots[slot];
        }
        slots[slot] = id;
    }

    public void swap(int a, int b) {
        String t = slots[a];
        slots[a] = slots[b];
        slots[b] = t;
    }

    public void clear(int slot) {
        slots[slot] = null;
    }

    public int indexOf(String id) {
        for (int i = 0; i < SLOTS; i++) if (id != null && id.equals(slots[i])) return i;
        return -1;
    }

    public WheelLayout copy() {
        return new WheelLayout(slots);
    }

    /** One entry per slot, "" for an empty one: the form the config file keeps. */
    public String[] toConfig() {
        String[] out = new String[SLOTS];
        for (int i = 0; i < SLOTS; i++) out[i] = slots[i] == null ? "" : slots[i];
        return out;
    }

    /**
     * Reads {@link #toConfig()}; ids not in {@code known} are dropped, so an emote removed from the mod leaves a gap.
     * With {@code known} null every id is kept: the emotes come from the server, which may not have sent them yet,
     * and an id the server does not have shows as an empty slot.
     */
    public static WheelLayout fromConfig(String[] entries, List<String> known) {
        WheelLayout l = new WheelLayout();
        if (entries == null) return l;
        for (int i = 0; i < SLOTS && i < entries.length; i++) {
            String id = entries[i] == null ? "" : entries[i].trim();
            if (!id.isEmpty() && (known == null || known.contains(id))) l.set(i, id);
        }
        return l;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof WheelLayout && Arrays.equals(((WheelLayout) o).slots, slots);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(slots);
    }

    @Override
    public String toString() {
        return Arrays.toString(slots);
    }
}
