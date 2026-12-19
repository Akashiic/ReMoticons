package com.akashic.remoticons.emote;

/**
 * One emote the player can put on the wheel. The id is stable (it is what the wheel config stores). Its name is the
 * one the server gave it, or else the language key {@code remoticons.emote.<id>}, or else the id written out
 * ({@link #fallbackName}); its icon is the one the server sent, or else
 * {@code assets/remoticons/textures/gui/emotes/<id>.png}.
 */
public final class Emote {

    private final String id;
    private final String name;
    private final int players;

    public Emote(String id) {
        this(id, "", 1);
    }

    /** An emote from the server: its name ("" for none) and how many players it takes. */
    public Emote(String id, String name, int players) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("empty emote id");
        this.id = id;
        this.name = name == null ? "" : name;
        this.players = Math.max(1, players);
    }

    /** The name the server gave, or "". */
    public String name() {
        return name;
    }

    /** How many players it takes (2 or more: an interaction emote). */
    public int players() {
        return players;
    }

    /** The id as a name: {@code high_five} is "High five". */
    public String fallbackName() {
        String s = id.replace('_', ' ')
            .replace('-', ' ')
            .trim();
        return s.isEmpty() ? id : Character.toUpperCase(s.charAt(0)) + s.substring(1);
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
