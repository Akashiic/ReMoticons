package com.akashic.remoticons.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.MinecraftForge;

import com.akashic.remoticons.client.engine.ClientEngine;
import com.akashic.remoticons.emote.Emote;

/** What happens when an emote is chosen on the wheel, and what an emote is called. */
public final class Emotes {

    private Emotes() {}

    /** Asks the server to play it (the server decides, and tells everyone near). */
    public static void play(Emote emote) {
        if (emote == null) return;
        // a locked emote (or no engine on the server) is not played: use() only tells the player why, and no
        // EmotePlayEvent says it was played
        if (!ClientEngine.INSTANCE.owns(emote.id())) {
            ClientEngine.INSTANCE.use(emote);
            return;
        }
        if (MinecraftForge.EVENT_BUS.post(new EmotePlayEvent(emote))) return;
        ClientEngine.INSTANCE.use(emote);
    }

    /** The name to show: the server's, else the language file's, else the id written out. */
    public static String name(Emote e) {
        if (!e.name()
            .isEmpty()) return e.name();
        if (StatCollector.canTranslate(e.nameKey())) return I18n.format(e.nameKey());
        return e.fallbackName();
    }
}
