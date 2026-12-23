package com.starfantasy.mirrorboss.animation;

import com.google.gson.*;
import software.bernie.geckolib.core.molang.MolangParser;
import java.io.Reader;
import java.util.*;
import java.util.function.DoubleSupplier;

public final class MirrorBladeBedrockAnimation {
    public record Transform(float[] rotation, float[] position, float[] scale) {
        public boolean finite() {
            for (float[] v : new float[][]{rotation, position, scale})
                for (float n : v) if (!Float.isFinite(n)) return false;
            return true;
        }
    }
    private record Vector(DoubleSupplier x, DoubleSupplier y, DoubleSupplier z) {
        float[] value() { return new float[]{(float)x.getAsDouble(), (float)y.getAsDouble(), (float)z.getAsDouble()}; }
    }
    private record Key(double time, Vector pre, Vector post, boolean spline) {}
    private record Channel(List<Key> keys, float fallback) {
        float[] sample(double time) {
            if (keys.isEmpty()) return new float[]{fallback, fallback, fallback};
            if (time < keys.get(0).time) return keys.get(0).pre.value();
            for (int i = 1; i < keys.size(); i++) {
                Key left = keys.get(i - 1), right = keys.get(i);
                if (time >= right.time) continue;
                float t = (float)((time - left.time) / (right.time - left.time));
                float[] a = left.post.value(), b = right.pre.value(), result = new float[3];
                float[] before = keys.get(Math.max(0, i - 2)).post.value();
                float[] after = keys.get(Math.min(keys.size() - 1, i + 1)).pre.value();
                for (int axis = 0; axis < 3; axis++) {
                    result[axis] = left.spline || right.spline
                            ? .5F * (2*a[axis] + (b[axis]-before[axis])*t
                            + (2*before[axis]-5*a[axis]+4*b[axis]-after[axis])*t*t
                            + (-before[axis]+3*a[axis]-3*b[axis]+after[axis])*t*t*t)
                            : a[axis] + (b[axis] - a[axis]) * t;
                }
                return result;
            }
            return keys.get(keys.size() - 1).post.value();
        }
    }
    private record Bone(Channel rotation, Channel position, Channel scale) {}
    public static final class Clip {
        private final double length;
        private final boolean loop;
        private final Map<String, Bone> bones = new LinkedHashMap<>();
        private Clip(JsonObject json) {
            length = json.has("animation_length") ? json.get("animation_length").getAsDouble() : 0;
            loop = json.has("loop") && json.get("loop").toString().equals("true");
            if (json.has("bones")) json.getAsJsonObject("bones").entrySet().forEach(entry -> {
                JsonObject b = entry.getValue().getAsJsonObject();
                bones.put(entry.getKey(), new Bone(channel(b.get("rotation"), 0), channel(b.get("position"), 0), channel(b.get("scale"), 1)));
            });
        }
        public double length() { return length; }
        public double sheathTime() {
            Bone waist = bones.get("LeftWaistLocator");
            if (waist == null) return -1;
            double found = -1;
            for (Key key : waist.scale.keys) if (key.pre.value()[0] == 0 && key.post.value()[0] > .5F) found = key.time;
            return found;
        }
        public Map<String, Transform> sample(double seconds) {
            double time = loop && length > 0 ? seconds % length : length > 0 ? Math.min(seconds, length) : seconds;
            MolangParser.INSTANCE.setValue("variable.star_fantasy_mirror_time", () -> time);
            Map<String, Transform> result = new LinkedHashMap<>();
            bones.forEach((name, b) -> result.put(name, new Transform(b.rotation.sample(time), b.position.sample(time), b.scale.sample(time))));
            return result;
        }
    }
    private final Map<String, Clip> clips = new LinkedHashMap<>();
    public MirrorBladeBedrockAnimation(Reader reader) {
        JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations").entrySet()
                .forEach(e -> clips.put(e.getKey(), new Clip(e.getValue().getAsJsonObject())));
    }
    public Set<String> names() { return Collections.unmodifiableSet(clips.keySet()); }
    public Clip clip(String name) { return clips.get(name); }
    private static Channel channel(JsonElement data, float fallback) {
        List<Key> keys = new ArrayList<>();
        if (data == null) return new Channel(keys, fallback);
        if (!data.isJsonObject() || data.getAsJsonObject().has("post") || data.getAsJsonObject().has("vector")) {
            keys.add(key(0, data));
        } else data.getAsJsonObject().entrySet().forEach(e -> keys.add(key(Double.parseDouble(e.getKey()), e.getValue())));
        keys.sort(Comparator.comparingDouble(Key::time));
        return new Channel(keys, fallback);
    }
    private static Key key(double time, JsonElement value) {
        if (!value.isJsonObject()) { Vector v = vector(value); return new Key(time, v, v, false); }
        JsonObject o = value.getAsJsonObject();
        Vector post = vector(o.has("post") ? o.get("post") : o.has("vector") ? o.get("vector") : o.get("pre"));
        return new Key(time, o.has("pre") ? vector(o.get("pre")) : post, post,
                o.has("lerp_mode") && o.get("lerp_mode").getAsString().equals("catmullrom"));
    }
    private static Vector vector(JsonElement value) {
        if (!value.isJsonArray()) { DoubleSupplier n = number(value); return new Vector(n, n, n); }
        JsonArray a = value.getAsJsonArray();
        return new Vector(number(a.get(0)), number(a.get(1)), number(a.get(2)));
    }
    private static DoubleSupplier number(JsonElement value) {
        if (value.getAsJsonPrimitive().isNumber()) { double n = value.getAsDouble(); return () -> n; }
        try {
            String text = value.getAsString().trim().replace("q.", "query.").replace("v.", "variable.");
            text = text.replace("query.anim_time", "variable.star_fantasy_mirror_time").replace("query.is_sneaking", "0");
            if (text.startsWith("variable.bv=")) text = text.substring("variable.bv=".length());
            if (text.contains("?") && !text.contains(":")) text += ":0";
            var expression = MolangParser.parseExpression(text);
            return expression::get;
        } catch (Exception e) { throw new IllegalArgumentException("Unsupported CC0 expression: " + value, e); }
    }
}
