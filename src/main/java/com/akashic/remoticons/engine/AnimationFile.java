package com.akashic.remoticons.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.BoneNames;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads a Blockbench {@code .animation.json} (File > Export > Export Bedrock Animations). Only keyframes: rotations of
 * any bone, the position of {@code root}; numbers, or text that is a plain number. Molang expressions, scale,
 * particles and sounds are not read (an expression counts as 0, and is reported in {@link #warnings}). Gson 2.2.4
 * (Minecraft 1.7.10's): no {@code keySet}, no {@code parseString}.
 */
public final class AnimationFile {

    /** At most this many animations in a file, bones in an animation, keyframes in a channel. */
    public static final int MAX_ANIMATIONS = 256, MAX_BONES = 64, MAX_KEYS = 4096;
    /** No animation lasts longer than this (seconds). */
    public static final float MAX_LENGTH = 600;

    private final Map<String, Animation> animations;
    private final List<String> warnings;

    private AnimationFile(Map<String, Animation> animations, List<String> warnings) {
        this.animations = animations;
        this.warnings = warnings;
    }

    /** The animations in file order, by their names. */
    public Map<String, Animation> animations() {
        return animations;
    }

    /** What was read but not understood (an expression, a channel ignored). */
    public List<String> warnings() {
        return warnings;
    }

    /** Reads the file's text. */
    public static AnimationFile parse(String json) throws EmoteFormatException {
        JsonElement root;
        try {
            root = new JsonParser().parse(json);
        } catch (RuntimeException e) {
            throw new EmoteFormatException("not JSON: " + e.getMessage());
        }
        if (root == null || !root.isJsonObject()) throw new EmoteFormatException("not a JSON object");
        JsonElement anims = root.getAsJsonObject()
            .get("animations");
        if (anims == null || !anims.isJsonObject()) throw new EmoteFormatException("no \"animations\"");
        Map<String, Animation> out = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : anims.getAsJsonObject()
            .entrySet()) {
            if (out.size() >= MAX_ANIMATIONS)
                throw new EmoteFormatException("more than " + MAX_ANIMATIONS + " animations");
            if (!e.getValue()
                .isJsonObject()) throw new EmoteFormatException(e.getKey() + ": not an object");
            out.put(
                e.getKey(),
                animation(
                    e.getKey(),
                    e.getValue()
                        .getAsJsonObject(),
                    warnings));
        }
        if (out.isEmpty()) throw new EmoteFormatException("no animation");
        return new AnimationFile(out, warnings);
    }

    private static Animation animation(String name, JsonObject o, List<String> warnings) throws EmoteFormatException {
        Animation.Loop loop = Animation.Loop.ONCE;
        JsonElement l = o.get("loop");
        if (l != null && l.isJsonPrimitive()) {
            JsonPrimitive p = l.getAsJsonPrimitive();
            if (p.isBoolean() && p.getAsBoolean()) loop = Animation.Loop.LOOP;
            else if (p.isString() && "hold_on_last_frame".equals(p.getAsString())) loop = Animation.Loop.HOLD;
            else if (p.isString() && "true".equals(p.getAsString())) loop = Animation.Loop.LOOP;
        }
        Map<String, Channel> rotations = new LinkedHashMap<>();
        Channel rootPosition = null;
        float end = 0;
        JsonElement bones = o.get("bones");
        if (bones != null && bones.isJsonObject()) {
            for (Map.Entry<String, JsonElement> b : bones.getAsJsonObject()
                .entrySet()) {
                if (rotations.size() >= MAX_BONES)
                    throw new EmoteFormatException(name + ": more than " + MAX_BONES + " bones");
                if (b.getKey()
                    .isEmpty()
                    || !b.getValue()
                        .isJsonObject())
                    continue;
                JsonObject bone = b.getValue()
                    .getAsJsonObject();
                String where = name + " > " + b.getKey();
                JsonElement rot = bone.get("rotation");
                if (rot != null) {
                    Channel c = channel(rot, where + " rotation", warnings);
                    rotations.put(b.getKey(), c);
                    end = Math.max(end, c.end());
                }
                JsonElement pos = bone.get("position");
                if (pos != null) {
                    if (BoneNames.resolve(b.getKey()) == Bone.ROOT) {
                        rootPosition = channel(pos, where + " position", warnings);
                        end = Math.max(end, rootPosition.end());
                    } else {
                        warnings.add(where + ": position is only read on root");
                    }
                }
                if (bone.has("scale")) warnings.add(where + ": scale is not read");
            }
        }
        float length = end;
        JsonElement len = o.get("animation_length");
        if (len != null && len.isJsonPrimitive()) {
            float v = number(len, name + " animation_length", warnings);
            if (v > 0) length = v;
        }
        if (!(length >= 0) || length > MAX_LENGTH) throw new EmoteFormatException(name + ": length " + length);
        return new Animation(name, length, loop, rotations, rootPosition);
    }

    private static Channel channel(JsonElement e, String where, List<String> warnings) throws EmoteFormatException {
        if (!e.isJsonObject()) return Channel.constant(vector(e, where, warnings));
        TreeMap<Float, JsonElement> keys = new TreeMap<>();
        for (Map.Entry<String, JsonElement> k : e.getAsJsonObject()
            .entrySet()) {
            float t;
            try {
                t = Float.parseFloat(
                    k.getKey()
                        .trim());
            } catch (NumberFormatException x) {
                throw new EmoteFormatException(where + ": keyframe time \"" + k.getKey() + "\"");
            }
            if (!(t >= 0) || t > MAX_LENGTH) throw new EmoteFormatException(where + ": keyframe time " + t);
            keys.put(t, k.getValue());
        }
        if (keys.isEmpty()) return Channel.constant(new float[3]);
        if (keys.size() > MAX_KEYS) throw new EmoteFormatException(where + ": more than " + MAX_KEYS + " keyframes");
        int n = keys.size(), i = 0;
        float[] times = new float[n];
        float[][] pre = new float[n][], post = new float[n][];
        Channel.Lerp[] lerps = new Channel.Lerp[n];
        for (Map.Entry<Float, JsonElement> k : keys.entrySet()) {
            times[i] = k.getKey();
            JsonElement v = k.getValue();
            String at = where + " @" + k.getKey();
            lerps[i] = Channel.Lerp.LINEAR;
            if (v.isJsonObject()) {
                JsonObject kf = v.getAsJsonObject();
                JsonElement p = kf.get("post"), q = kf.get("pre");
                if (p == null && q == null) throw new EmoteFormatException(at + ": keyframe without pre or post");
                post[i] = vector(p != null ? p : q, at, warnings);
                pre[i] = q != null ? vector(q, at, warnings) : post[i];
                JsonElement mode = kf.get("lerp_mode");
                if (mode != null && mode.isJsonPrimitive()) {
                    String m = mode.getAsString();
                    if ("catmullrom".equals(m)) lerps[i] = Channel.Lerp.CATMULLROM;
                    else if ("step".equals(m)) lerps[i] = Channel.Lerp.STEP;
                    else if (!"linear".equals(m)) warnings.add(at + ": lerp_mode " + m + " read as linear");
                }
            } else {
                pre[i] = post[i] = vector(v, at, warnings);
            }
            i++;
        }
        return new Channel(times, pre, post, lerps);
    }

    private static float[] vector(JsonElement e, String where, List<String> warnings) throws EmoteFormatException {
        if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            if (a.size() != 3) throw new EmoteFormatException(where + ": needs 3 numbers");
            return new float[] { number(a.get(0), where, warnings), number(a.get(1), where, warnings),
                number(a.get(2), where, warnings) };
        }
        if (e.isJsonPrimitive()) {
            float v = number(e, where, warnings);
            return new float[] { v, v, v };
        }
        throw new EmoteFormatException(where + ": not a number or a list of 3");
    }

    private static float number(JsonElement e, String where, List<String> warnings) throws EmoteFormatException {
        if (!e.isJsonPrimitive()) throw new EmoteFormatException(where + ": not a number");
        JsonPrimitive p = e.getAsJsonPrimitive();
        float v;
        if (p.isNumber()) {
            v = p.getAsFloat();
        } else {
            String s = p.getAsString()
                .trim();
            try {
                v = s.isEmpty() ? 0 : Float.parseFloat(s);
            } catch (NumberFormatException x) {
                warnings.add(where + ": expression \"" + s + "\" read as 0 (only plain keyframes are played)");
                v = 0;
            }
        }
        if (!Float.isFinite(v)) throw new EmoteFormatException(where + ": not a finite number");
        return v;
    }
}
