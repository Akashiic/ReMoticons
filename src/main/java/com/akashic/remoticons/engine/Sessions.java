package com.akashic.remoticons.engine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Who is playing which emote, on the server. The server is the only judge: a client asks ({@link #use},
 * {@link #join}, {@link #stop}) and this decides; it never trusts a position or a time from the client.
 *
 * <ul>
 * <li>A <b>solo</b> emote starts at once around the player's feet and facing; moving off that spot ends it (the
 * client also asks to stop as soon as a movement key is pressed), and so does its end, unless it loops or holds.</li>
 * <li>An <b>interaction</b> emote puts its starter in the first role, held in place and <i>waiting</i>, with the
 * button over him. Another player within {@link Rules#joinRange} who holds the button takes the next role: he is
 * moved to that role's place in the scene and held there. When every role is taken, all start together. Either
 * leaving (stop, death, logout, another world) ends it for all; waiting too long ends it too.</li>
 * <li>A <b>carry</b> emote ({@link EmoteDef#carry()}) waits too, but its starter is not held (he walks freely and
 * clients draw no pose until someone is picked up), and whoever joins is put to ride the
 * starter, as with the mod Carry On: from then on nobody is held, the carrier walks where he likes with the other in
 * his arms. It ends when either leaves (Shift+Z on the client, or the one carried no longer riding), and the one
 * carried is then put down in front of the carrier. The starter may also pick someone up himself
 * ({@link #grab}), when the server lets him.</li>
 * </ul>
 * The game itself is behind {@link World}, so this is tested without Minecraft. Server thread only.
 */
public final class Sessions {

    /** What the engine needs to know of the game. */
    public interface World {

        /** The player with this entity id, or null when he is gone. */
        Actor actor(int entity);

        /** Whether a player fits standing at that spot (no block in the way). */
        boolean fits(int dimension, double x, double y, double z);
    }

    /** A player, as the engine sees him. */
    public interface Actor {

        int entity();

        int dimension();

        double x();

        double y();

        double z();

        float yaw();

        /** Alive, not riding, not sleeping. */
        boolean free();

        /** Alive and in the world (riding or not). */
        boolean alive();

        /** The entity id of what he rides, or -1. */
        int vehicle();
    }

    /** Tunables (from the server's config). */
    public static final class Rules {

        public double joinRange = 4;
        public int waitTicks = 60 * 20;
        public int cooldownTicks = 10;
        /** How far a solo emote may drift (blocks) before it counts as walking away. */
        public double soloSlack = 0.25;
        /** How far a held player may drift before he is put back. */
        public double holdSlack = 0.5;
        /**
         * In a carry, how far (blocks) the one carried may be from the carrier, not riding him, before he counts as
         * moved away by a teleport rather than got down: he is then brought back into the carrier's arms.
         */
        public double followRange = 3;
        /** After the carrier moved or the one carried was brought to him, the ticks he has to be mounted again. */
        public int followTicks = 40;
        /** How many times in a row the one carried is brought to the carrier before the carry ends. */
        public int followTries = 3;
    }

    /** What the engine wants done in the world. */
    public interface Effects {

        /** Puts a player at a spot, facing a yaw. */
        void place(Actor actor, double x, double y, double z, float yaw);

        /** Tells a player something ({@code remoticons.notice.<key>}). */
        void notice(int entity, String key, String arg);

        /** Puts {@code rider} to ride {@code carrier} (a carry emote starts). */
        void mount(Actor rider, Actor carrier);

        /**
         * A carry emote ended: the one carried gets down (if he still rides the carrier) and is put in front of him,
         * when both are still there. Either may be gone.
         */
        void dismount(int rider, int carrier);

        /**
         * A carry goes on after a teleport: {@code rider} is taken to where {@code carrier} is, in whatever world (he
         * is
         * mounted again once there). False when that could not be done (the carry then ends).
         */
        default boolean bring(Actor rider, Actor carrier) {
            return false;
        }
    }

    /** One emote being played, by one or more players. */
    public static final class Session {

        public final EmoteDef emote;
        public final int dimension;
        public final double x, y, z;
        public final float yaw;
        /** Role to entity id, in role order; a role not taken yet is missing. */
        final Map<String, Integer> members = new LinkedHashMap<>();
        long since;
        boolean waiting;
        /** A carry: until when (tick) the one carried, close to the carrier and not riding, is mounted again. */
        long remountUntil = Long.MIN_VALUE;
        /** A carry: how many times in a row the one carried was brought to the carrier. */
        int brought;
        long version;

        Session(EmoteDef emote, int dimension, double x, double y, double z, float yaw, long since) {
            this.emote = emote;
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.since = since;
        }

        public boolean waiting() {
            return waiting;
        }

        /** The tick it started (or began to wait). */
        public long since() {
            return since;
        }

        /** Bumped whenever what clients draw of it changes. */
        public long version() {
            return version;
        }

        public Map<String, Integer> members() {
            return Collections.unmodifiableMap(members);
        }

        /** The role of a member, or null. */
        public String roleOf(int entity) {
            for (Map.Entry<String, Integer> e : members.entrySet()) if (e.getValue() == entity) return e.getKey();
            return null;
        }

        /** Where a role stands in the world (x y z) and the yaw it faces. */
        public double[] spot(String role) {
            Animation a = emote.animation(role);
            float[] p = a.rootOffset(0);
            double[] o = Placement.worldOffset(new float[] { p[0], 0, p[2] }, yaw);
            return new double[] { x + o[0], y, z + o[2], Placement.roleYaw(yaw, a.rootRotation(0)[1]) };
        }

        /** The next role nobody has, or null. */
        String freeRole() {
            for (String r : emote.roles()) if (!members.containsKey(r)) return r;
            return null;
        }
    }

    private final Rules rules;
    private final Map<Integer, Session> byEntity = new HashMap<>();
    private final Map<Integer, Long> lastUse = new HashMap<>();
    private long versions;

    public Sessions(Rules rules) {
        this.rules = rules;
    }

    /** The session a player is in, or null. */
    public Session of(int entity) {
        return byEntity.get(entity);
    }

    /** Whether this player is carried in a carry under way (he may not teleport away). */
    public boolean carried(int entity) {
        Session s = byEntity.get(entity);
        return s != null && s.emote.carry()
            && !s.waiting
            && !Integer.valueOf(entity)
                .equals(s.members.get(s.emote.carrier()));
    }

    /** Whether this player carries someone in a carry under way. */
    public boolean carrying(int entity) {
        Session s = byEntity.get(entity);
        return s != null && s.emote.carry()
            && !s.waiting
            && Integer.valueOf(entity)
                .equals(s.members.get(s.emote.carrier()));
    }

    /**
     * The carrier was teleported (the server ejects his rider then): the one carried is brought to him and mounted
     * again, even when the jump was short.
     */
    public void carrierMoved(int entity, long now) {
        if (!carrying(entity)) return;
        Session s = byEntity.get(entity);
        s.remountUntil = Math.max(s.remountUntil, now + rules.followTicks);
    }

    /** Every player in a session. */
    public Collection<Integer> playing() {
        return new ArrayList<>(byEntity.keySet());
    }

    /** A player asks to play an emote. */
    public void use(Actor a, EmoteDef emote, long now, Effects fx) {
        if (emote == null) {
            fx.notice(a.entity(), "unknown", "");
            return;
        }
        if (!a.free()) {
            fx.notice(a.entity(), "busy", "");
            return;
        }
        Long last = lastUse.get(a.entity());
        if (last != null && now - last < rules.cooldownTicks) return;
        lastUse.put(a.entity(), now);
        end(a.entity(), fx, "ended");
        Session s = new Session(emote, a.dimension(), a.x(), a.y(), a.z(), Placement.wrap(a.yaw()), now);
        s.members.put(
            emote.roles()
                .get(0),
            a.entity());
        s.waiting = emote.interaction();
        s.version = ++versions;
        byEntity.put(a.entity(), s);
        if (s.waiting) fx.notice(a.entity(), "waiting", emote.id());
    }

    /** A player asks to stop his emote (or to leave his interaction, which ends it for all). */
    public void stop(int entity, Effects fx) {
        end(entity, fx, "ended");
    }

    /** A player held the button over {@code target}, who waits in an interaction. */
    public void join(Actor joiner, int target, World world, long now, Effects fx) {
        Session s = byEntity.get(target);
        if (s == null || !s.waiting || target == joiner.entity()) {
            fx.notice(joiner.entity(), "gone", "");
            return;
        }
        Session mine = byEntity.get(joiner.entity());
        if (mine == s) return;
        if (!joiner.free() || (mine != null && mine.emote.interaction())) {
            fx.notice(joiner.entity(), "busy", "");
            return;
        }
        Actor host = world.actor(target);
        if (host == null || host.dimension() != joiner.dimension()
            || dist(host.x(), host.y(), host.z(), joiner.x(), joiner.y(), joiner.z()) > rules.joinRange + 0.5) {
            fx.notice(joiner.entity(), "too_far", "");
            return;
        }
        String role = s.freeRole();
        if (role == null) {
            fx.notice(joiner.entity(), "full", "");
            return;
        }
        if (s.emote.carry()) {
            if (!host.free()) {
                fx.notice(joiner.entity(), "gone", "");
                return;
            }
            if (mine != null) end(joiner.entity(), fx, null);
            s.members.put(role, joiner.entity());
            byEntity.put(joiner.entity(), s);
            fx.mount(joiner, host);
            s.waiting = false;
            s.since = now;
            s.version = ++versions;
            return;
        }
        double[] spot = s.spot(role);
        if (!world.fits(s.dimension, spot[0], spot[1], spot[2])) {
            fx.notice(joiner.entity(), "no_room", "");
            return;
        }
        if (mine != null) end(joiner.entity(), fx, null);
        s.members.put(role, joiner.entity());
        byEntity.put(joiner.entity(), s);
        fx.place(joiner, spot[0], spot[1], spot[2], (float) spot[3]);
        if (s.freeRole() == null) {
            s.waiting = false;
            s.since = now;
            for (int e : s.members.values()) {
                Actor m = world.actor(e);
                if (m != null && e != joiner.entity()) {
                    double[] p = s.spot(s.roleOf(e));
                    fx.place(m, p[0], p[1], p[2], (float) p[3]);
                }
            }
        }
        s.version = ++versions;
    }

    /**
     * The starter of a carry emote, still waiting, picks another player up himself (a click on him), without that
     * player holding the button; the starter of a forced interaction ({@link EmoteDef#forced()}) puts him in its next
     * free role the same way. Whoever may do it is the caller's to decide (a permission). The same checks as
     * {@link #join} apply, seen from the one taken (free, close, not in an interaction of his own; a solo emote of his
     * ends), but the starter is the one told why it failed ({@code grab_*} in a carry, {@code pull_*} otherwise). The
     * one taken leaves the usual way: Shift+Z.
     *
     * @return whether {@code target} is now in the starter's emote
     */
    public boolean grab(Actor carrier, int target, World world, long now, Effects fx) {
        Session s = byEntity.get(carrier.entity());
        String why = s != null && s.emote.forced() && !s.emote.carry() ? "pull_" : "grab_";
        if (s == null || !s.waiting
            || !s.emote.grabbable()
            || !Integer.valueOf(carrier.entity())
                .equals(s.members.get(s.emote.carrier()))) {
            fx.notice(carrier.entity(), why + "not_waiting", "");
            return false;
        }
        Actor t = target == carrier.entity() ? null : world.actor(target);
        if (t == null) {
            fx.notice(carrier.entity(), why + "gone", "");
            return false;
        }
        Session theirs = byEntity.get(target);
        if (!t.free() || (theirs != null && theirs.emote.interaction())) {
            fx.notice(carrier.entity(), why + "busy", "");
            return false;
        }
        Effects told = new Effects() {

            @Override
            public void place(Actor actor, double x, double y, double z, float yaw) {
                fx.place(actor, x, y, z, yaw);
            }

            @Override
            public void notice(int entity, String key, String arg) {
                // what join would tell the one joining is the carrier's to know here
                fx.notice(entity == target ? carrier.entity() : entity, entity == target ? why + key : key, arg);
            }

            @Override
            public void mount(Actor rider, Actor host) {
                fx.mount(rider, host);
            }

            @Override
            public void dismount(int rider, int host) {
                fx.dismount(rider, host);
            }

            @Override
            public boolean bring(Actor rider, Actor host) {
                return fx.bring(rider, host);
            }
        };
        join(t, carrier.entity(), world, now, told);
        return byEntity.get(target) == s;
    }

    /** Ends what has to end and puts held players back. Once a tick. */
    public void tick(long now, World world, Effects fx) {
        List<Session> seen = new ArrayList<>();
        for (Session s : new ArrayList<>(byEntity.values())) {
            if (seen.contains(s)) continue;
            seen.add(s);
            String why = s.emote.carry() && !s.waiting ? checkCarry(s, now, world, fx) : check(s, now, world);
            if (why != null) {
                endSession(s, fx, why);
                continue;
            }
            // a carry holds nobody: waiting, the starter walks freely; under way, the carrier walks with his rider
            if (!s.emote.interaction() || s.emote.carry()) continue;
            for (Map.Entry<String, Integer> e : s.members.entrySet()) {
                Actor m = world.actor(e.getValue());
                double[] p = s.spot(e.getKey());
                if (m != null && dist(m.x(), m.y(), m.z(), p[0], p[1], p[2]) > rules.holdSlack) {
                    fx.place(m, p[0], p[1], p[2], (float) p[3]);
                }
            }
        }
        if (now % 1200 == 0) lastUse.entrySet()
            .removeIf(e -> now - e.getValue() > rules.cooldownTicks);
    }

    /** Why a session must end now, or null. */
    private String check(Session s, long now, World world) {
        for (int e : s.members.values()) {
            Actor m = world.actor(e);
            if (m == null || !m.free() || m.dimension() != s.dimension) return "left";
            if (!s.emote.interaction()
                && Math.abs(m.y() - s.y) + Math.hypot(m.x() - s.x, m.z() - s.z) > rules.soloSlack) {
                return ""; // walked off: ends quietly
            }
        }
        if (s.waiting) return now - s.since > rules.waitTicks ? "timeout" : null;
        if (!s.emote.endless() && now - s.since > Math.ceil(s.emote.length() * 20) + 2) return "";
        return null;
    }

    /**
     * A carry under way: the carrier free, the one carried riding him, in whatever world the carrier is. When a
     * teleport took them apart (the carrier went somewhere, which ejects his rider; or the one carried was moved away),
     * the one carried is brought back to the carrier and mounted again; close to him and not riding, without a teleport
     * just before, he got down and it ends.
     */
    private String checkCarry(Session s, long now, World world, Effects fx) {
        Integer carrierId = s.members.get(s.emote.carrier());
        Actor carrier = carrierId == null ? null : world.actor(carrierId);
        if (carrier == null || !carrier.free()) return "left";
        for (int e : s.members.values()) {
            if (e == carrierId) continue;
            Actor m = world.actor(e);
            if (m == null || !m.alive()) return "left";
            boolean together = m.dimension() == carrier.dimension();
            if (together && m.vehicle() == carrierId) {
                s.brought = 0;
                continue;
            }
            boolean close = together
                && dist(m.x(), m.y(), m.z(), carrier.x(), carrier.y(), carrier.z()) <= rules.followRange;
            if (close && now <= s.remountUntil) {
                fx.mount(m, carrier);
                continue;
            }
            if (close) return "left"; // he got down
            if (s.brought >= rules.followTries || !fx.bring(m, carrier)) return "left";
            s.brought++;
            s.remountUntil = now + rules.followTicks;
        }
        return null;
    }

    /** Ends the session a player is in; the others in it are told {@code why} (nothing when null or empty). */
    private void end(int entity, Effects fx, String why) {
        Session s = byEntity.get(entity);
        if (s != null) endSession(s, fx, why, entity);
    }

    private void endSession(Session s, Effects fx, String why) {
        endSession(s, fx, why, Integer.MIN_VALUE);
    }

    private void endSession(Session s, Effects fx, String why, int quiet) {
        if (s.emote.carry() && !s.waiting) {
            Integer carrier = s.members.get(s.emote.carrier());
            for (int e : s.members.values()) if (carrier != null && e != carrier) fx.dismount(e, carrier);
        }
        for (int e : s.members.values()) {
            byEntity.remove(e);
            if (why != null && !why.isEmpty() && s.emote.interaction() && e != quiet) fx.notice(e, why, s.emote.id());
        }
    }

    private static double dist(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = ax - bx, dy = ay - by, dz = az - bz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
