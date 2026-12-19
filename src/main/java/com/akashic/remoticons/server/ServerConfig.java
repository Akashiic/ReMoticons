package com.akashic.remoticons.server;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import com.akashic.remoticons.engine.Sessions;

/** {@code config/remoticons-server.cfg}: the rules of the emote engine on this server. */
public final class ServerConfig {

    public static String folder = "remoticons/emotes_server";
    public static double viewRange = 96;
    public static final Sessions.Rules RULES = new Sessions.Rules();

    private ServerConfig() {}

    public static void load(File file) {
        Configuration c = new Configuration(file);
        folder = c.getString(
            "folder",
            "emotes",
            folder,
            "Where the emotes are, from the server's own folder (where server.jar runs). Created when missing; "
                + "subfolders are read too.");
        viewRange = c.get("emotes", "viewRange", viewRange, "Players this close (blocks) see an emote.", 16, 512)
            .getDouble();
        RULES.joinRange = c
            .get(
                "interaction",
                "joinRange",
                RULES.joinRange,
                "How close (blocks) a player must be to join someone's interaction emote.",
                1,
                16)
            .getDouble();
        RULES.waitTicks = 20 * c
            .get(
                "interaction",
                "waitSeconds",
                RULES.waitTicks / 20,
                "How long the one who starts an interaction emote waits for the others before it ends.",
                5,
                600)
            .getInt();
        if (c.hasChanged()) c.save();
    }
}
