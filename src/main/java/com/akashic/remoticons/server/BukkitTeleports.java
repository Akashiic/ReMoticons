package com.akashic.remoticons.server;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

import com.akashic.remoticons.ReMoticons;

/**
 * Teleports on a hybrid server (Crucible, Thermos: Forge with Bukkit), through reflection so the mod needs no Bukkit.
 * Every teleport there goes through {@code PlayerTeleportEvent} (plugins' {@code Player.teleport}, Essentials' /tpa,
 * /home, /spawn, /warp, vanilla /tp and a mod's {@code setPositionAndUpdate}, which Crucible's
 * {@code NetHandlerPlayServer.setPlayerLocation} turns into one) or {@code PlayerPortalEvent} (a mod's
 * {@code transferPlayerToDimension}). Two listeners are put on both:
 * <ul>
 * <li>at HIGHEST, a player carried in a carry emote is kept from teleporting away: the event is cancelled, unless the
 * teleport is the mod's own ({@link #ours});</li>
 * <li>at MONITOR, when it went through, a carrier who teleported is marked, so his rider is brought along
 * ({@code CraftPlayer.teleport} ejects the rider).</li>
 * </ul>
 * Bukkit wants a plugin for a listener; the mod has none, so a stand-in made with {@link Proxy} is given, enabled and
 * named ReMoticons. A Bukkit /reload drops every listener: they are looked for every few seconds and put back.
 * Server thread only.
 */
final class BukkitTeleports {

    /** Set while the mod itself moves a player (placing, getting down, bringing the one carried). */
    static int ours;

    private static boolean tried;
    private static Object plugin, pluginManager, listener, monitor, highest;
    private static Class<?> eventClass, teleportEvent, portalEvent;
    private static Method registerEvent, getPlayer, getEntityId, setCancelled, isCancelled, getRegistered,
        getHandlerList, teleportTo, bukkitPlayer;
    private static IntPredicate keepFrom;
    private static IntConsumer moved;
    private static IntConsumer refused;

    private BukkitTeleports() {}

    /**
     * Puts the listeners on, when Bukkit is there.
     *
     * @param carried  whether a player (entity id) is carried and may not teleport
     * @param refusedT told the player whose teleport was cancelled
     * @param carrier  told a player (entity id) who teleported, for the carries
     */
    static void start(IntPredicate carried, IntConsumer refusedT, IntConsumer carrier) {
        keepFrom = carried;
        refused = refusedT;
        moved = carrier;
        if (!tried) {
            tried = true;
            try {
                setUp();
                ReMoticons.LOG.info("Bukkit found: carried players do not teleport, their carrier takes them along");
            } catch (Throwable t) {
                plugin = null;
                if (!(t instanceof ClassNotFoundException))
                    ReMoticons.LOG.warn("Bukkit teleports not watched ({}): a carry ends on a teleport", t.toString());
            }
        }
        check();
    }

    private static void setUp() throws Exception {
        Class<?> bukkit = Class.forName("org.bukkit.Bukkit");
        Class<?> pluginClass = Class.forName("org.bukkit.plugin.Plugin");
        Class<?> listenerClass = Class.forName("org.bukkit.event.Listener");
        Class<?> executorClass = Class.forName("org.bukkit.plugin.EventExecutor");
        Class<?> priorityClass = Class.forName("org.bukkit.event.EventPriority");
        eventClass = Class.forName("org.bukkit.event.Event");
        teleportEvent = Class.forName("org.bukkit.event.player.PlayerTeleportEvent");
        portalEvent = Class.forName("org.bukkit.event.player.PlayerPortalEvent");
        Class<?> describe = Class.forName("org.bukkit.plugin.PluginDescriptionFile");
        Object description = describe.getConstructor(String.class, String.class, String.class)
            .newInstance("ReMoticons", "1", BukkitTeleports.class.getName());
        Object server = bukkit.getMethod("getServer")
            .invoke(null);
        java.util.logging.Logger log = java.util.logging.Logger.getLogger("ReMoticons");
        // the proxies are made in Bukkit's own class loader, which sees every type their methods name
        plugin = Proxy
            .newProxyInstance(pluginClass.getClassLoader(), new Class<?>[] { pluginClass }, (proxy, m, args) -> {
                switch (m.getName()) {
                    case "isEnabled":
                        return true;
                    case "getName":
                        return "ReMoticons";
                    case "getDescription":
                        return description;
                    case "getLogger":
                        return log;
                    case "getServer":
                        return server;
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == args[0];
                    case "toString":
                        return "ReMoticons";
                    default:
                        return defaultOf(m.getReturnType());
                }
            });
        listener = Proxy.newProxyInstance(
            listenerClass.getClassLoader(),
            new Class<?>[] { listenerClass },
            BukkitTeleports::object);
        pluginManager = bukkit.getMethod("getPluginManager")
            .invoke(null);
        registerEvent = pluginManager.getClass()
            .getMethod(
                "registerEvent",
                Class.class,
                listenerClass,
                priorityClass,
                executorClass,
                pluginClass,
                boolean.class);
        getPlayer = Class.forName("org.bukkit.event.player.PlayerEvent")
            .getMethod("getPlayer");
        getEntityId = Class.forName("org.bukkit.entity.Entity")
            .getMethod("getEntityId");
        Class<?> cancellable = Class.forName("org.bukkit.event.Cancellable");
        setCancelled = cancellable.getMethod("setCancelled", boolean.class);
        isCancelled = cancellable.getMethod("isCancelled");
        getHandlerList = teleportEvent.getMethod("getHandlerList");
        getRegistered = Class.forName("org.bukkit.event.HandlerList")
            .getMethod("getRegisteredListeners");
        teleportTo = Class.forName("org.bukkit.entity.Entity")
            .getMethod("teleport", Class.forName("org.bukkit.entity.Entity"));
        bukkitPlayer = bukkit.getMethod("getPlayer", UUID.class);
        @SuppressWarnings({ "unchecked", "rawtypes" })
        Object hi = Enum.valueOf((Class) priorityClass, "HIGHEST");
        @SuppressWarnings({ "unchecked", "rawtypes" })
        Object mon = Enum.valueOf((Class) priorityClass, "MONITOR");
        highest = new Object[] { hi, executor(executorClass, BukkitTeleports::keep) };
        monitor = new Object[] { mon, executor(executorClass, BukkitTeleports::went) };
    }

    private static Object object(Object proxy, Method m, Object[] args) {
        switch (m.getName()) {
            case "hashCode":
                return System.identityHashCode(proxy);
            case "equals":
                return proxy == args[0];
            case "toString":
                return "ReMoticons teleports";
            default:
                return defaultOf(m.getReturnType());
        }
    }

    private interface Handler {

        void on(Object event) throws Exception;
    }

    private static Object executor(Class<?> executorClass, Handler h) {
        InvocationHandler ih = (proxy, m, args) -> {
            if (!"execute".equals(m.getName())) return object(proxy, m, args);
            Object event = args[1];
            if (teleportEvent.isInstance(event)) h.on(event);
            return null;
        };
        return Proxy.newProxyInstance(executorClass.getClassLoader(), new Class<?>[] { executorClass }, ih);
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return (char) 0;
        return null;
    }

    private static int entity(Object event) throws Exception {
        return (Integer) getEntityId.invoke(getPlayer.invoke(event));
    }

    /** HIGHEST: the one carried does not teleport, unless the mod moves him. */
    private static void keep(Object event) throws Exception {
        if (ours > 0 || keepFrom == null) return;
        int e = entity(event);
        if (!keepFrom.test(e)) return;
        setCancelled.invoke(event, true);
        if (refused != null) refused.accept(e);
    }

    /** MONITOR: a teleport that went through. */
    private static void went(Object event) throws Exception {
        if (ours > 0 || moved == null || (Boolean) isCancelled.invoke(event)) return;
        moved.accept(entity(event));
    }

    /** Puts the listeners on (again, after a Bukkit /reload took them off). */
    static void check() {
        if (plugin == null) return;
        try {
            for (Object registered : (Object[]) getRegistered.invoke(getHandlerList.invoke(null))) {
                if (registered.getClass()
                    .getMethod("getListener")
                    .invoke(registered) == listener) return;
            }
            for (Class<?> c : new Class<?>[] { teleportEvent, portalEvent }) {
                for (Object[] p : new Object[][] { (Object[]) highest, (Object[]) monitor }) {
                    registerEvent.invoke(pluginManager, c, listener, p[0], p[1], plugin, false);
                }
            }
        } catch (Throwable t) {
            ReMoticons.LOG.warn("Bukkit teleports not watched ({}): a carry ends on a teleport", t.toString());
            plugin = null;
        }
    }

    /**
     * Teleports {@code rider} to {@code carrier} through Bukkit (any world); null when Bukkit is not there, else
     * whether it went through.
     */
    static Boolean bring(UUID rider, UUID carrier) {
        if (plugin == null) return null;
        try {
            Object r = bukkitPlayer.invoke(null, rider), c = bukkitPlayer.invoke(null, carrier);
            if (r == null || c == null) return false;
            ours++;
            try {
                return (Boolean) teleportTo.invoke(r, c);
            } finally {
                ours--;
            }
        } catch (Throwable t) {
            ReMoticons.LOG.warn("Could not bring a carried player along: {}", t.toString());
            return false;
        }
    }
}
