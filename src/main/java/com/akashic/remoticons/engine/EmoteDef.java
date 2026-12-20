package com.akashic.remoticons.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One emote as the engine plays it: a solo emote is one animation; an interaction emote ({@link #interaction()}) has
 * a role for each player (two to {@link #MAX_ROLES}), each its own animation in the same scene, and may have a
 * {@code wait} animation for whoever started it while the others come.
 *
 * <p>
 * Read from the animations' names ({@link #fromFile}): {@code animation.remoticons.dance} is the emote {@code dance};
 * {@code animation.remoticons.carry@carrier} and {@code animation.remoticons.carry@carried} are the two roles of
 * {@code carry}, in file order (the first is the one who starts it); {@code animation.remoticons.carry@wait} is its
 * wait. The id is the part after the last dot, so {@code animation.player.wave} is {@code wave} too.
 *
 * <p>
 * A <b>carry</b> emote ({@link #carry()}, {@code "carry": true} in its {@code .emote.json}) is an interaction of two
 * where the second rides the first, as with the mod Carry On: the one who carries walks freely with the other in his
 * arms, and the one carried is drawn where the carrier's arms are. On a YSM model they play the model's own
 * {@code carryon:player} and {@code carryon:princess}.
 */
public final class EmoteDef {

    public static final int MAX_ROLES = 4;
    public static final String WAIT = "wait";

    private final String id;
    private final Map<String, Animation> roles;
    private final Animation waiting;
    private final boolean carry;
    private final boolean forced;

    EmoteDef(String id, Map<String, Animation> roles, Animation waiting) {
        this(id, Collections.unmodifiableMap(new LinkedHashMap<>(roles)), waiting, false, false);
    }

    private EmoteDef(String id, Map<String, Animation> roles, Animation waiting, boolean carry, boolean forced) {
        this.id = id;
        this.roles = roles;
        this.waiting = waiting;
        this.carry = carry;
        this.forced = forced;
    }

    /**
     * This emote as a carry ({@link #carry()}) or not. Only an emote of exactly two roles can be one; for any other the
     * flag is ignored (and {@link #carryProblem} says why).
     */
    public EmoteDef withCarry(boolean carry) {
        boolean c = carry && roles.size() == 2;
        return c == this.carry ? this : new EmoteDef(id, roles, waiting, c, forced);
    }

    /**
     * This emote as one whose starter may pull others in ({@link #forced()}) or not. Only an interaction can be one;
     * for
     * a solo emote the flag is ignored.
     */
    public EmoteDef withForced(boolean forced) {
        boolean f = forced && interaction();
        return f == this.forced ? this : new EmoteDef(id, roles, waiting, carry, f);
    }

    /**
     * {@code "forcar": true} in its {@code .emote.json}: whoever started this interaction may, while he waits, click
     * another player to put him in the next free role, without that player holding the button, as the carrier of a
     * carry may pick someone up ({@link #grabbable()}). Whoever may do it is the server's to decide (the same
     * permission as a carry's).
     */
    public boolean forced() {
        return forced;
    }

    /** Whether its starter may take another player in with a click: a carry, or a forced interaction. */
    public boolean grabbable() {
        return carry || forced;
    }

    /** Why {@code "carry": true} cannot apply to this emote, or null when it can. */
    public String carryProblem() {
        return roles.size() == 2 ? null
            : "\"carry\" needs exactly two roles (the one who carries, then the one carried)";
    }

    /** Whether the second role rides the first (see the class comment). */
    public boolean carry() {
        return carry;
    }

    /** The one who carries, in a carry emote: the first role. */
    public String carrier() {
        return roles().get(0);
    }

    public String id() {
        return id;
    }

    /** Whether it takes more than one player. */
    public boolean interaction() {
        return roles.size() > 1;
    }

    /** The roles in order (one, named "", for a solo emote); the first is the one who starts it. */
    public List<String> roles() {
        return new ArrayList<>(roles.keySet());
    }

    /** The animation of a role (null for one it does not have). */
    public Animation animation(String role) {
        return roles.get(role);
    }

    /** The animation of the first role. */
    public Animation main() {
        return roles.values()
            .iterator()
            .next();
    }

    /** What whoever started an interaction plays while waiting, or null (then the first frame of the first role). */
    public Animation waiting() {
        return waiting;
    }

    /** The longest of its roles, in seconds. */
    public float length() {
        float l = 0;
        for (Animation a : roles.values()) l = Math.max(l, a.length());
        return l;
    }

    /** Whether any role plays until it is stopped (loop or hold). */
    public boolean endless() {
        for (Animation a : roles.values()) if (a.loop() != Animation.Loop.ONCE) return true;
        return false;
    }

    /** The emote id an animation name stands for, and its role after {@code @} ("" without), or null. */
    static String[] idAndRole(String animationName) {
        String n = animationName.trim();
        if (n.startsWith("animation.")) n = n.substring("animation.".length());
        String role = "";
        int at = n.indexOf('@');
        if (at >= 0) {
            role = sanitize(n.substring(at + 1));
            n = n.substring(0, at);
        }
        int dot = n.lastIndexOf('.');
        String id = sanitize(dot >= 0 ? n.substring(dot + 1) : n);
        if (id.isEmpty() || (at >= 0 && role.isEmpty())) return null;
        return new String[] { id, role };
    }

    /** Lower case; letters, digits, {@code _} and {@code -}; anything else becomes {@code _}. At most 48 characters. */
    public static String sanitize(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.trim()
            .toLowerCase(Locale.ROOT)
            .toCharArray()) {
            if (b.length() >= 48) break;
            b.append((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' ? c : '_');
        }
        return b.toString();
    }

    /** The emotes in one file, in file order. Problems that leave an emote out go to {@code warnings}. */
    public static List<EmoteDef> fromFile(AnimationFile file, List<String> warnings) {
        Map<String, Map<String, Animation>> byId = new LinkedHashMap<>();
        Map<String, Animation> waits = new LinkedHashMap<>();
        for (Map.Entry<String, Animation> e : file.animations()
            .entrySet()) {
            String[] ir = idAndRole(e.getKey());
            if (ir == null) {
                warnings.add(e.getKey() + ": no emote id in the name");
                continue;
            }
            if (WAIT.equals(ir[1])) {
                waits.put(ir[0], e.getValue());
                continue;
            }
            Map<String, Animation> roles = byId.get(ir[0]);
            if (roles == null) byId.put(ir[0], roles = new LinkedHashMap<>());
            if (roles.containsKey(ir[1])) {
                warnings.add(e.getKey() + ": " + ir[0] + " has this role twice; the first is kept");
                continue;
            }
            roles.put(ir[1], e.getValue());
        }
        List<EmoteDef> out = new ArrayList<>();
        for (Map.Entry<String, Map<String, Animation>> e : byId.entrySet()) {
            Map<String, Animation> roles = e.getValue();
            if (roles.size() > 1 && roles.containsKey("")) {
                warnings.add(e.getKey() + ": a solo animation and roles with the same id; the solo one is left out");
                roles.remove("");
            }
            if (roles.size() > MAX_ROLES) {
                warnings.add(e.getKey() + ": more than " + MAX_ROLES + " roles; left out");
                continue;
            }
            if (roles.size() == 1 && !roles.containsKey("")) {
                warnings.add(e.getKey() + ": only one role; played as a solo emote");
            }
            out.add(new EmoteDef(e.getKey(), roles, roles.size() > 1 ? waits.get(e.getKey()) : null));
        }
        return out;
    }
}
