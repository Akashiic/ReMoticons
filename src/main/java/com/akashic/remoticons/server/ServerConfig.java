package com.akashic.remoticons.server;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import com.akashic.remoticons.engine.Sessions;

/** {@code config/remoticons-server.cfg}: the rules of the emote engine on this server. */
public final class ServerConfig {

    public static String folder = "remoticons/emotes_server";
    public static double viewRange = 96;
    /** Emotes start locked: a player uses only the ones he was given (operators use all). */
    public static boolean locked = true;
    public static String unlocksFile = "remoticons/desbloqueios.txt";
    /** Whoever joins someone's interaction emote must hold it too (by default only the one who starts it). */
    public static boolean joinNeedsUnlock = false;
    /**
     * Who may pick another player up with a click while waiting in a carry emote: "permission", "everyone", "nobody".
     */
    public static String grab = "permission";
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
        locked = c.getBoolean(
            "locked",
            "unlocks",
            locked,
            "Emotes start locked: each player uses only the ones given to him (/remoticons dar), operators use all. "
                + "false: everyone uses every emote.");
        unlocksFile = c.getString(
            "file",
            "unlocks",
            unlocksFile,
            "Where the unlocked emotes of each player are kept, from the server's own folder. Several servers may "
                + "share one file (it is read again when another server changed it).");
        joinNeedsUnlock = c.getBoolean(
            "joinNeedsUnlock",
            "unlocks",
            joinNeedsUnlock,
            "Whoever joins someone's interaction emote (holding the button) must have it unlocked too. false: only "
                + "the one who starts it needs it.");
        grab = c.getString(
            "grab",
            "interaction",
            grab,
            "Who may pick another player up with a click while waiting in a carry emote, or pull him into an "
                + "emote marked \"forcar\": true, without that player holding the button: permission (operators and "
                + "the remoticons.carregar.forcar permission), everyone, or nobody. The one taken always leaves with "
                + "Shift+Z.",
            new String[] { "permission", "everyone", "nobody" });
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
