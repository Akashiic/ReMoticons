package com.akashic.remoticons.client.engine;

import com.akashic.remoticons.engine.Animation;
import com.akashic.remoticons.engine.EmoteDef;

/** An emote a player near us is playing, as the server told it. Client thread. */
final class Playing {

    /** The 0.15 s ease in and out, in seconds. */
    static final float BLEND = 0.15f;

    final int entity;
    final String emote;
    final String role;
    /** The client tick it started at (it may have started before we saw it). */
    final double start;
    final double x, y, z;
    final float yaw;
    final boolean waiting;
    /** The client tick it was stopped at, for the ease out; NaN while it plays. */
    double stopped = Double.NaN;

    Playing(int entity, String emote, String role, double start, double x, double y, double z, float yaw,
        boolean waiting) {
        this.entity = entity;
        this.emote = emote;
        this.role = role;
        this.start = start;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.waiting = waiting;
    }

    boolean stopping() {
        return !Double.isNaN(stopped);
    }

    /** The animation to draw now, or null (the emote's file has not arrived yet). */
    Animation animation(EmoteDef def) {
        if (def == null) return null;
        if (waiting && def.waiting() != null
            && role.equals(
                def.roles()
                    .get(0)))
            return def.waiting();
        return def.animation(role);
    }

    /** Seconds into the animation at that client time. */
    float time(EmoteDef def, double now) {
        Animation a = animation(def);
        if (a == null) return 0;
        if (waiting && a != def.waiting()) return 0; // the first frame of the role, held
        float elapsed = (float) ((now - start) / 20.0);
        if (waiting) return a.length() > 0 ? elapsed % a.length() : 0;
        return a.localTime(elapsed);
    }

    /**
     * How much of the emote shows (0 to 1): the ease in, the ease out at the end of a one-off, the ease out of a stop.
     */
    float weight(EmoteDef def, double now) {
        Animation a = animation(def);
        if (a == null) return 0;
        float elapsed = (float) ((now - start) / 20.0);
        float w = Math.min(1, Math.max(0, elapsed / BLEND));
        if (!waiting && a.loop() == Animation.Loop.ONCE) {
            w = Math.min(w, Math.max(0, (a.length() - elapsed) / BLEND));
        }
        if (stopping()) w = Math.min(w, Math.max(0, 1 - (float) ((now - stopped) / 20.0) / BLEND));
        return w;
    }

    /** Whether it is over and can be forgotten. */
    boolean over(EmoteDef def, double now) {
        if (stopping()) return (now - stopped) / 20.0 > BLEND;
        Animation a = animation(def);
        return a != null && !waiting && a.finished((float) ((now - start) / 20.0));
    }

    /** Whether others hold this player in place (an interaction, or waiting for one; never a carry). */
    boolean held(EmoteDef def) {
        if (def != null && def.carry()) return false;
        return waiting || (def != null && def.interaction());
    }

    /**
     * Whether he may walk without ending it: a carry, waiting (the starter walks freely until he picks someone up) or
     * under way (the carrier walks, the one carried rides).
     */
    boolean walks(EmoteDef def) {
        return def != null && def.carry();
    }

    /**
     * A carry still waiting, where the starter walks around until he picks someone up: the file's {@code @wait} is
     * drawn on him if it has one (bones only, wherever he walks), and nothing at all if it has none.
     */
    boolean walkingWait(EmoteDef def) {
        return waiting && def != null && def.carry();
    }

    /** A carry waiting with no {@code @wait} in its file: no pose is drawn. */
    boolean poseless(EmoteDef def) {
        return walkingWait(def) && def.waiting() == null;
    }

    /** In a carry under way, the one carried (any role but the first). */
    boolean carried(EmoteDef def) {
        return !waiting && walks(def) && !role.equals(def.carrier());
    }

    /** In a carry under way, the one who carries. */
    boolean carrying(EmoteDef def) {
        return !waiting && walks(def) && role.equals(def.carrier());
    }
}
