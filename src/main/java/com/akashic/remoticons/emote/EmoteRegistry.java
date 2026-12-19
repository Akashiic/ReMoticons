package com.akashic.remoticons.emote;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The emotes the player owns, in the order "Meus emotes" shows them. */
public final class EmoteRegistry {

    /** The built-in emotes, in display order. */
    public static final String[] BUILT_IN = { "laugh", "think", "wave", "jump", "clap", "sit", "spin", "victory",
        "dance", "yes", "no", "lie", "cheer" };

    private static final Map<String, Emote> EMOTES = new LinkedHashMap<>();

    static {
        for (String id : BUILT_IN) register(new Emote(id));
    }

    private EmoteRegistry() {}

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
