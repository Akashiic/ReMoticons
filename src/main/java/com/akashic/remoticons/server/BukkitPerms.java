package com.akashic.remoticons.server;

import java.lang.reflect.Method;
import java.util.UUID;

import com.akashic.remoticons.ReMoticons;

/**
 * Permissions of a hybrid server (Crucible, Thermos: Forge with Bukkit), through reflection so the mod needs no
 * Bukkit: {@code remoticons.todos} gives every emote and {@code remoticons.emote.<id>} one emote, as a permissions
 * plugin (LuckPerms) grants them, to a rank for instance. On a plain Forge server there is no Bukkit and nobody has
 * these.
 */
final class BukkitPerms {

    private static boolean tried;
    private static Method getPlayer, hasPermission;

    private BukkitPerms() {}

    /** Whether the online player has this permission (false without Bukkit). */
    static boolean has(UUID player, String permission) {
        if (!ready()) return false;
        try {
            Object p = getPlayer.invoke(null, player);
            return p != null && (Boolean) hasPermission.invoke(p, permission);
        } catch (Throwable t) {
            ReMoticons.LOG.warn("Bukkit permissions unusable ({}); left out from now on", t.toString());
            getPlayer = null;
            return false;
        }
    }

    private static boolean ready() {
        if (!tried) {
            tried = true;
            try {
                Class<?> bukkit = Class.forName("org.bukkit.Bukkit");
                getPlayer = bukkit.getMethod("getPlayer", UUID.class);
                hasPermission = Class.forName("org.bukkit.permissions.Permissible")
                    .getMethod("hasPermission", String.class);
                ReMoticons.LOG.info("Bukkit found: remoticons.todos and remoticons.emote.<id> permissions are read");
            } catch (Throwable t) {
                getPlayer = null;
            }
        }
        return getPlayer != null;
    }
}
