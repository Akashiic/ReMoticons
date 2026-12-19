package com.akashic.remoticons.emote;

/**
 * One emote the player can put on the wheel. The id is stable (it is what the wheel config stores); the name is a
 * language key, and the icon is {@code assets/remoticons/textures/gui/emotes/<id>.png}.
 */
public final class Emote {

    private final String id;

    public Emote(String id) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("empty emote id");
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Language key of the emote's name, e.g. {@code remoticons.emote.dance}. */
    public String nameKey() {
        return "remoticons.emote." + id;
    }

    /** Path of the emote's icon inside the {@code remoticons} assets. */
    public String iconPath() {
        return "textures/gui/emotes/" + id + ".png";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Emote && ((Emote) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
