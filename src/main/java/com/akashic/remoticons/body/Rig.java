package com.akashic.remoticons.body;

/**
 * The skeletons an emote is played on, and what each {@link Bone} is called in them.
 *
 * <p>
 * {@link #VANILLA} is Minecraft 1.7.10's {@code ModelBiped}: six parts, named here by their fields; {@code root} is the
 * whole player (no part of its own) and the detail bones are missing.
 *
 * <p>
 * {@link #YSM} is the anatomy of Yes Steve Model as 3D Futura Engine ({@code futura3d}) draws it, read from its
 * built-in {@code default} model ({@code builtin/default/models/main.json}): {@code Root > AllBody > UpBody >
 * UpperBody} (the chest, pivot at the waist) carrying {@code AllHead > MHead > Head} and {@code Arm > RightArm >
 * RightForeArm > RightHand}, and {@code AllBody > DownBody > Leg > RightLeg > RightLowerLeg > RightFoot}. Models made
 * for YSM keep these names (the armour, the locators and the first-person arm look for them); a bone a model lacks is
 * skipped by futura3d. The emote drives {@code UpperBody} and {@code Head}, not their parents, so the model's own
 * breathing and look on {@code AllBody}, {@code MHead}... stay under it.
 */
public enum Rig {

    VANILLA(null, "bipedBody", "bipedHead", "bipedRightArm", "bipedLeftArm", "bipedRightLeg", "bipedLeftLeg", null,
        null, null, null, null, null, null, null),
    YSM("Root", "UpperBody", "Head", "RightArm", "LeftArm", "RightLeg", "LeftLeg", "RightForeArm", "LeftForeArm",
        "RightHand", "LeftHand", "RightLowerLeg", "LeftLowerLeg", "RightFoot", "LeftFoot");

    private final String[] names;

    Rig(String... names) {
        if (names.length != Bone.values().length) throw new IllegalStateException("one name per bone");
        this.names = names;
    }

    /** The bone's name in this skeleton, or null when it has no such bone. */
    public String boneName(Bone bone) {
        return names[bone.ordinal()];
    }

    /** Whether this skeleton has the bone. */
    public boolean has(Bone bone) {
        return boneName(bone) != null || bone == Bone.ROOT;
    }
}
