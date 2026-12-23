package com.starfantasy.mirrorboss.client.blade;

import com.starfantasy.mirrorboss.animation.MirrorBladeBedrockAnimation;
import com.starfantasy.mirrorboss.animation.MirrorBladeMotion;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.client.Minecraft;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MirrorBladeNativeAnimation {
    public record Frame(Map<String, MirrorBladeBedrockAnimation.Transform> bones, boolean attacking, String animation, double seconds) {}
    private static MirrorBladeBedrockAnimation poses;
    private record Binding(String root, int offset) {}
    private static final Map<String, Binding> BINDINGS = new HashMap<>();
    private static final Map<String, Integer> DURATIONS = new HashMap<>();
    private static int generation;
    private MirrorBladeNativeAnimation() {}
    public static void clear() { poses = null; generation++; }
    public static int generation() { return generation; }
    public static MirrorBladeBedrockAnimation poses() {
        if (poses == null) poses = load("slashblade.animation.json");
        return poses;
    }
    private static MirrorBladeBedrockAnimation load(String file) {
        try (var reader = new InputStreamReader(Minecraft.getInstance().getResourceManager()
                .open(MirrorBladeAssets.location("cc0/" + file)), StandardCharsets.UTF_8)) {
            return new MirrorBladeBedrockAnimation(reader);
        } catch (java.io.IOException e) { throw new IllegalStateException("Cannot load CC0 blade animation", e); }
    }
    public static String source(String id, boolean air) {
        id = id.replace("slashblade:", "");
        if (id.equals("combo_a4_ex")) id = "combo_a4ex";
        if (id.equals("judgement_cut") && air) id = "judgement_cut_slash_air";
        if (id.startsWith("judgement_cut_slash_just")) id = air ? "judgement_cut_slash_air_just2" : "judgement_cut_slash_just";
        if (id.equals("rapid_slash_quick")) id = "rapid_slash";
        if (id.equals("aerial_cleave")) id = "aerial_cleave_loop";
        if (id.startsWith("sakura_end_") && id.endsWith("_air")) id = "sakura_end_left";
        if (id.startsWith("piercing")) id = "rapid_slash";
        return "slashblade:" + id;
    }
    private static Binding binding(String id) {
        return BINDINGS.computeIfAbsent(id, state -> {
            String name = state.replace("slashblade:", "");
            String root = name.replaceFirst("_end[0-9]*$", "");
            if (name.equals("aerial_cleave_end")) root = "aerial_cleave_landing";
            if (name.equals("combo_b_end") || name.matches("combo_b_end[23]")) root = "combo_b2";
            if (name.startsWith("judgement_cut_") && !name.contains("just"))
                root = name.endsWith("_air") ? "judgement_cut_slash_air" : "judgement_cut";
            if (name.equals("judgement_cut_slash_just_sheath")) root = "judgement_cut_slash_just";
            if (name.startsWith("sakura_end_")) root = name.endsWith("_air") ? "sakura_end_left_air" : "sakura_end_left";
            if (name.equals("void_slash_sheath")) root = "void_slash";
            int offset = 0;
            Set<String> visited = new HashSet<>();
            for (String cursor = root; !cursor.equals(name) && !cursor.equals("none") && visited.add(cursor); cursor = MirrorBladeMotion.clip(cursor).next())
                offset += MirrorBladeMotion.clip(cursor).transitionTicks();
            return new Binding(root, offset);
        });
    }
    public static int duration(String root) {
        return DURATIONS.computeIfAbsent(root, key -> {
            int ticks = 0;
            Set<String> visited = new HashSet<>();
            for (String id = key.replace("slashblade:", ""); !id.equals("none") && visited.add(id); id = MirrorBladeMotion.clip(id).next())
                ticks += MirrorBladeMotion.clip(id).transitionTicks();
            return ticks;
        });
    }
    public static double sourceTime(String root, double elapsed, MirrorBladeBedrockAnimation.Clip clip) {
        double end = duration(root), cue = MirrorBladeMotion.sheathStartTicks(root), sourceCue = clip.sheathTime();
        if (cue > 0 && cue < end && sourceCue > 0 && sourceCue < clip.length()) {
            if (elapsed < cue) return Math.max(0, elapsed) / cue * sourceCue;
            return sourceCue + Math.min(1, (elapsed - cue) / (end - cue)) * (clip.length() - sourceCue);
        }
        return Math.min(1, Math.max(0, elapsed) / Math.max(1, end)) * clip.length();
    }
    public static Frame sample(MirrorBossEntity boss, float partial, float movement) {
        var data = boss.getBladeMotion();
        String current = MirrorBladeMotion.combo(boss), root = data.getString("visualCombo");
        if (root.isEmpty()) root = current;
        boolean attacking = !current.equals("slashblade:none") && !root.equals("slashblade:standby");
        if (!attacking) return vanillaFrame(boss);
        Binding binding = binding(root);
        root = binding.root;
        String name = source(root, data.getBoolean("visualAir"));
        var clip = poses().clip(name);
        if (attacking && clip != null) {
            long start = data.contains("visualStart") ? data.getLong("visualStart") : data.getLong("start");
            double elapsed = Math.max(0, boss.level().getGameTime() - start + partial) + binding.offset;
            if (elapsed < duration(root)) {
                double seconds = sourceTime(root, elapsed, clip);
                return new Frame(clip.sample(seconds), true, name, seconds);
            }
        }
        return vanillaFrame(boss);
    }
    private static Frame vanillaFrame(MirrorBossEntity boss) {
        return new Frame(Map.of(), false, boss.hurtTime > 0 ? "attacked" : "vanilla", 0);
    }
}
