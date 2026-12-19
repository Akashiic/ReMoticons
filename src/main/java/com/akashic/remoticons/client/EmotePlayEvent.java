package com.akashic.remoticons.client;

import com.akashic.remoticons.emote.Emote;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/**
 * Posted on {@code MinecraftForge.EVENT_BUS}, on the client, when the player picks an emote on the wheel. The
 * animation system listens to it; cancelling it stops the default feedback (the emote's name over the hotbar).
 */
@Cancelable
public class EmotePlayEvent extends Event {

    public final Emote emote;

    public EmotePlayEvent(Emote emote) {
        this.emote = emote;
    }
}
