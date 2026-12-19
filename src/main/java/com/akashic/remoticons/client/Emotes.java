package com.akashic.remoticons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.common.MinecraftForge;

import com.akashic.remoticons.emote.Emote;

/** What happens when an emote is chosen on the wheel. */
public final class Emotes {

    private Emotes() {}

    public static void play(Emote emote) {
        if (emote == null) return;
        if (MinecraftForge.EVENT_BUS.post(new EmotePlayEvent(emote))) return;
        // The animations are not built yet: for now the choice is shown over the hotbar.
        Minecraft mc = Minecraft.getMinecraft();
        mc.ingameGUI.func_110326_a(I18n.format("remoticons.wheel.used", I18n.format(emote.nameKey())), false);
    }
}
