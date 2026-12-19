package com.akashic.remoticons.body;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One frame of an emote: the rotation of each bone it moves, in degrees as Blockbench shows them (x y z, relative to
 * the bone's rest rotation), and the offset of the whole player in pixels. A bone left out is not driven: the game's
 * own animation (idle, look, breathing) keeps it. Not thread-safe.
 */
public final class Pose {

    private final EnumMap<Bone, float[]> rotations = new EnumMap<>(Bone.class);
    private final Map<String, float[]> extras = new LinkedHashMap<>();
    private final float[] offset = new float[3];
    private boolean moved;

    /** Sets a bone's rotation. */
    public Pose rotate(Bone bone, float x, float y, float z) {
        rotations.put(bone, finite(x, y, z));
        return this;
    }

    /**
     * Sets a rotation by the name an animation file gives the bone: one of the {@link Bone}s under any spelling
     * {@link BoneNames} reads, or else a bone of the model itself (a tail, the hair), kept by name for YSM models.
     */
    public Pose rotate(String name, float x, float y, float z) {
        Bone bone = BoneNames.resolve(name);
        return bone != null ? rotate(bone, x, y, z) : rotateExtra(name, x, y, z);
    }

    /** Sets the rotation of a bone only some YSM models have, by its exact name; a model without it ignores it. */
    public Pose rotateExtra(String name, float x, float y, float z) {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("empty bone name");
        extras.put(name, finite(x, y, z));
        return this;
    }

    /** Moves the whole player ({@code root}'s position channel), in pixels. */
    public Pose offset(float x, float y, float z) {
        float[] v = finite(x, y, z);
        System.arraycopy(v, 0, offset, 0, 3);
        moved = x != 0 || y != 0 || z != 0;
        return this;
    }

    /** The rotation of a bone, or null when the pose does not drive it. */
    public float[] rotation(Bone bone) {
        float[] r = rotations.get(bone);
        return r == null ? null : r.clone();
    }

    /** The bones the pose drives, in {@link Bone} order. */
    public Map<Bone, float[]> rotations() {
        return Collections.unmodifiableMap(rotations);
    }

    /** The model's own bones the pose drives, in the order they were set. */
    public Map<String, float[]> extras() {
        return Collections.unmodifiableMap(extras);
    }

    public float[] offset() {
        return offset.clone();
    }

    /** Whether the pose moves the whole player off its feet. */
    public boolean moved() {
        return moved;
    }

    private static float[] finite(float x, float y, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("not a finite rotation or offset");
        }
        return new float[] { x, y, z };
    }
}
