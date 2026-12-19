package com.akashic.remoticons.emote;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The emotes the player can use, in the order "Meus emotes" shows them: the ones the server sent (its catalog). Empty
 * on a server without the emote engine.
 */
public final class EmoteRegistry {

    /**
     * The emotes the mod has an icon and a name for, in display order (a server emote with one of these ids uses them).
     */
    public static final String[] BUILT_IN = { "laugh", "think", "wave", "jump", "clap", "sit", "spin", "victory",
        "dance", "yes", "no", "lie", "cheer" };

    private static final Map<String, Emote> EMOTES = new LinkedHashMap<>();

    private EmoteRegistry() {}

    /** Puts the server's emotes in place of the ones there were. */
    public static synchronized void replace(List<Emote> emotes) {
        EMOTES.clear();
        for (Emote e : emotes) EMOTES.put(e.id(), e);
    }

    public static synchronized void register(Emote emote) {
        EMOTES.put(emote.id(), emote);
    }

    /** The emote with this id, or null. */
    public static synchronized Emote get(String id) {
        return id == null ? null : EMOTES.get(id);
    }

    public static synchronized List<Emote> all() {
        return Collections.unmodifiableList(new ArrayList<>(EMOTES.values()));
    }
}
