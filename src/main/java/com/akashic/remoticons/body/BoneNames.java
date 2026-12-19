package com.akashic.remoticons.body;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Reads a bone name as an emote file or a model may spell it: ours ({@code right_arm}), Bedrock's ({@code rightArm}),
 * Yes Steve Model's ({@code RightArm}, {@code UpperBody}, {@code RightForeArm}), the vanilla field
 * ({@code bipedRightArm}). Case, {@code _}, {@code -}, {@code .} and spaces are ignored. A name that is none of the
 * {@link Bone}s (hair, a tail, a skirt, fingers) answers null: such a bone can still be played on YSM models by its
 * own name, see {@link Pose#rotateExtra}.
 */
public final class BoneNames {

    private static final Map<String, Bone> ALIASES = new HashMap<>();

    static {
        alias(Bone.ROOT, "root");
        alias(Bone.BODY, "body", "upperbody", "upbody", "torso", "chest");
        alias(Bone.HEAD, "head", "allhead", "mhead");
        alias(Bone.RIGHT_ARM, "rightarm", "rightupperarm", "armright");
        alias(Bone.LEFT_ARM, "leftarm", "leftupperarm", "armleft");
        alias(Bone.RIGHT_LEG, "rightleg", "rightupperleg", "rightthigh", "legright");
        alias(Bone.LEFT_LEG, "leftleg", "leftupperleg", "leftthigh", "legleft");
        alias(Bone.RIGHT_FOREARM, "rightforearm", "rightlowerarm");
        alias(Bone.LEFT_FOREARM, "leftforearm", "leftlowerarm");
        alias(Bone.RIGHT_HAND, "righthand");
        alias(Bone.LEFT_HAND, "lefthand");
        alias(Bone.RIGHT_LOWER_LEG, "rightlowerleg", "rightshin", "rightcalf");
        alias(Bone.LEFT_LOWER_LEG, "leftlowerleg", "leftshin", "leftcalf");
        alias(Bone.RIGHT_FOOT, "rightfoot");
        alias(Bone.LEFT_FOOT, "leftfoot");
    }

    private BoneNames() {}

    private static void alias(Bone bone, String... names) {
        for (String n : names) {
            if (ALIASES.put(n, bone) != null) throw new IllegalStateException("alias twice: " + n);
        }
    }

    /** The bone that name stands for, or null. */
    public static Bone resolve(String name) {
        if (name == null) return null;
        String key = fold(name);
        if (key.startsWith("biped")) key = key.substring(5);
        return ALIASES.get(key);
    }

    static String fold(String name) {
        StringBuilder b = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '_' || c == '-' || c == '.' || c == ' ') continue;
            b.append(c);
        }
        return b.toString()
            .toLowerCase(Locale.ROOT);
    }
}
