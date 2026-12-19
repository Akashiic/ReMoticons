package com.akashic.remoticons.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.BoneNames;
import com.akashic.remoticons.body.Pose;

/**
 * One animation of a Blockbench {@code .animation.json} (Bedrock format), as {@link AnimationFile} reads it: the
 * rotation of each bone it moves, the position of {@code root} (the whole player), its length and how it ends.
 * Immutable; {@link #sample} gives the {@link Pose} at a time.
 */
public final class Animation {

    /** What happens at the end: stop, start again, or stay on the last frame until the player moves. */
    public enum Loop {
        ONCE,
        LOOP,
        HOLD
    }

    private final String name;
    private final float length;
    private final Loop loop;
    private final Map<String, Channel> rotations;
    private final Channel rootPosition;

    Animation(String name, float length, Loop loop, Map<String, Channel> rotations, Channel rootPosition) {
        this.name = name;
        this.length = length;
        this.loop = loop;
        this.rotations = Collections.unmodifiableMap(new LinkedHashMap<>(rotations));
        this.rootPosition = rootPosition;
    }

    /** Its name in the file, e.g. {@code animation.remoticons.dance}. */
    public String name() {
        return name;
    }

    /** Seconds. */
    public float length() {
        return length;
    }

    public Loop loop() {
        return loop;
    }

    /** The bones it turns, by the name the file gives them. */
    public Map<String, Channel> rotations() {
        return rotations;
    }

    /** The position channel of {@code root}, in pixels, or null. */
    public Channel rootPosition() {
        return rootPosition;
    }

    /** The time inside the animation {@code elapsed} seconds after it began: wrapped when it loops. */
    public float localTime(float elapsed) {
        if (elapsed <= 0) return 0;
        if (loop == Loop.LOOP && length > 0) return elapsed % length;
        return Math.min(elapsed, length);
    }

    /** Whether it is over {@code elapsed} seconds after it began (never for a loop or a hold). */
    public boolean finished(float elapsed) {
        return loop == Loop.ONCE && elapsed >= length;
    }

    /** The pose at {@code t} seconds into the animation (already wrapped, see {@link #localTime}). */
    public Pose sample(float t) {
        Pose pose = new Pose();
        float[] v = new float[3];
        for (Map.Entry<String, Channel> e : rotations.entrySet()) {
            e.getValue()
                .sample(t, v);
            pose.rotate(e.getKey(), v[0], v[1], v[2]);
        }
        if (rootPosition != null) {
            rootPosition.sample(t, v);
            pose.offset(v[0], v[1], v[2]);
        }
        return pose;
    }

    /** The root's position at {@code t}, in pixels (zero without a position channel). */
    public float[] rootOffset(float t) {
        float[] v = new float[3];
        if (rootPosition != null) rootPosition.sample(t, v);
        return v;
    }

    /** The root's rotation at {@code t}, in degrees (zero when it is not animated). */
    public float[] rootRotation(float t) {
        float[] v = new float[3];
        for (Map.Entry<String, Channel> e : rotations.entrySet()) {
            if (BoneNames.resolve(e.getKey()) == Bone.ROOT) {
                e.getValue()
                    .sample(t, v);
                break;
            }
        }
        return v;
    }
}
