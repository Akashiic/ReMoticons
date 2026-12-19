package com.akashic.remoticons.body;

/**
 * The bones an emote animates, under the names the {@code .animation.json} files use ({@code docs/ASSETS.md} part 5).
 * The first seven are the Minecraft player's parts and work on every player. The detail bones (forearms, hands, lower
 * legs, feet) exist only in 3D Futura Engine's models (Yes Steve Model's anatomy, see {@link Rig#YSM}); on a vanilla
 * player they are left out, and the arm or leg they hang from carries the whole limb.
 *
 * <p>
 * The hierarchy is the one of a YSM model, so an emote looks the same in Blockbench and on a modelled player: the
 * {@code body} carries the head and the arms and bends at the waist; the legs hang from {@code root}, not from the
 * body.
 */
public enum Bone {

    ROOT("root", null, false, 0, 0, 0),
    BODY("body", ROOT, false, 0, 12, 0),
    HEAD("head", BODY, false, 0, 24, 0),
    RIGHT_ARM("right_arm", BODY, false, -5, 22, 0),
    LEFT_ARM("left_arm", BODY, false, 5, 22, 0),
    RIGHT_LEG("right_leg", ROOT, false, -1.9f, 12, 0),
    LEFT_LEG("left_leg", ROOT, false, 1.9f, 12, 0),
    RIGHT_FOREARM("right_forearm", RIGHT_ARM, true, -6, 18, 0),
    LEFT_FOREARM("left_forearm", LEFT_ARM, true, 6, 18, 0),
    RIGHT_HAND("right_hand", RIGHT_FOREARM, true, -6, 12, 0),
    LEFT_HAND("left_hand", LEFT_FOREARM, true, 6, 12, 0),
    RIGHT_LOWER_LEG("right_lower_leg", RIGHT_LEG, true, -1.9f, 6, 0),
    LEFT_LOWER_LEG("left_lower_leg", LEFT_LEG, true, 1.9f, 6, 0),
    RIGHT_FOOT("right_foot", RIGHT_LOWER_LEG, true, -1.9f, 2, 0),
    LEFT_FOOT("left_foot", LEFT_LOWER_LEG, true, 1.9f, 2, 0);

    private final String id;
    private final Bone parent;
    private final boolean detail;
    private final float[] pivot;

    Bone(String id, Bone parent, boolean detail, float x, float y, float z) {
        this.id = id;
        this.parent = parent;
        this.detail = detail;
        this.pivot = new float[] { x, y, z };
    }

    /** The name in the animation files, e.g. {@code right_arm}. */
    public String id() {
        return id;
    }

    /** The bone this one hangs from, or null for {@link #ROOT}. */
    public Bone parent() {
        return parent;
    }

    /** Whether only a YSM model has this bone (a vanilla player has no elbow, wrist, knee or ankle). */
    public boolean detail() {
        return detail;
    }

    /** The pivot in the player template, in pixels from the feet (x to the player's left, y up, z to the back). */
    public float[] pivot() {
        return pivot.clone();
    }

    /** The bone of that file name, or null. */
    public static Bone byId(String id) {
        for (Bone b : values()) if (b.id.equals(id)) return b;
        return null;
    }
}
