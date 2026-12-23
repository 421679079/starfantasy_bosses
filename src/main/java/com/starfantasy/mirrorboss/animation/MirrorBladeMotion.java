package com.starfantasy.mirrorboss.animation;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class MirrorBladeMotion {
    private static final Map<String, Clip> CLIPS = load();

    public record Body(String motion, float start, float end, boolean blendArms, boolean blendLegs) {}
    public record Clip(float start, float end, int timeout, float speed, boolean loop,
                       String motion, String next, boolean sheath, Body body) {
        public int timeoutMs() { return (int)(Math.abs(end - start) * (1000D / 30D) / speed) + timeout; }
        public int transitionTicks() { return timeoutMs() / 50 + 1; }
        public boolean terminalSheath() { return sheath && "none".equals(next); }
    }

    private MirrorBladeMotion() {}

    private static Map<String, Clip> load() {
        var stream = MirrorBladeMotion.class.getResourceAsStream("/assets/starfantasy_bosses/mirror_blade/combos.json");
        if (stream == null) throw new IllegalStateException("Missing mirror blade motions");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, Clip>>() {}.getType());
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    public static Clip clip(String id) { return CLIPS.getOrDefault(path(id), CLIPS.get("none")); }
    private static String path(String id) { return id.startsWith("slashblade:") ? id.substring(11) : id; }
    public static String combo(MirrorBossEntity boss) {
        String value = boss.getBladeMotion().getString("combo");
        return value.isEmpty() ? "slashblade:none" : value;
    }
    public static long elapsed(MirrorBossEntity boss) {
        return Math.max(0, boss.level().getGameTime() - boss.getBladeMotion().getLong("start"));
    }

    public static int sheathStartTicks(String id) {
        String current = path(id);
        int ticks = 0;
        var visited = new java.util.HashSet<String>();
        while (!"none".equals(current) && visited.add(current)) {
            Clip clip = CLIPS.get(current);
            if (clip == null) return -1;
            if (clip.terminalSheath()) return ticks;
            ticks += clip.transitionTicks();
            current = clip.next();
        }
        return -1;
    }

    public static boolean hasStartedSheath(MirrorBossEntity boss) {
        return boss.getBladeMotion().getBoolean("sheathStarted");
    }

    public static boolean hasPlayedSheathSound(MirrorBossEntity boss) {
        return boss.getBladeMotion().getBoolean("sheathSoundPlayed");
    }
    public static void play(MirrorBossEntity boss, ResourceLocation id, boolean clear) {
        play(boss, id, clear, true);
    }

    private static void play(MirrorBossEntity boss, ResourceLocation id, boolean clear, boolean restart) {
        CompoundTag data = boss.getBladeMotion().copy();
        String combo = id.toString();
        if (restart) {
            data.remove("sheathSoundPlayed");
            data.remove("sheathStarted");
            data.putString("visualCombo", combo);
            data.putLong("visualStart", boss.level().getGameTime());
            data.putBoolean("visualAir", !boss.onGround());
        }
        if (clip(combo).sheath()) data.remove("sheathSoundPlayed");
        if (clip(combo).terminalSheath()) data.putBoolean("sheathStarted", true);
        data.putString("combo", combo);
        data.putLong("start", boss.level().getGameTime());
        data.putInt("revision", data.getInt("revision") + 1);
        if (clear) {
            data.remove("body");
            data.putInt("clearRevision", data.getInt("clearRevision") + 1);
        }
        else if (clip(combo).body() != null) {
            data.putString("body", combo);
            data.putLong("bodyStart", boss.level().getGameTime());
        }
        boss.setBladeMotion(data);
        if (clip(combo).sheath()) playQuickSheathSound(boss);
    }
    public static void tick(MirrorBossEntity boss) {
        if (boss.level().isClientSide || combo(boss).equals("slashblade:none")) return;
        Clip clip = clip(combo(boss));
        if (elapsed(boss) * 50L > clip.timeoutMs()) {
            String next = clip.next();
            play(boss, new ResourceLocation("slashblade", next), false, false);
        }
    }

    public static void playQuickSheathSound(MirrorBossEntity boss) {
        if (boss.level().isClientSide || boss.getBladeMotion().getBoolean("sheathSoundPlayed")) return;
        CompoundTag data = boss.getBladeMotion().copy();
        data.putBoolean("sheathSoundPlayed", true);
        boss.setBladeMotion(data);
        boss.level().playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1F, 1F);
    }
    public static String ysmAnimation(MirrorBossEntity boss) {
        String id = combo(boss);
        if (id.equals("slashblade:none")) return "";
        int timeout = clip(id).timeoutMs() - (id.equals("slashblade:standby") ? 553 : 0);
        if (elapsed(boss) * 50L > timeout) return "";
        if (id.equals("slashblade:combo_a4_ex")) return "slashblade:combo_a4ex";
        if (!boss.onGround() && id.equals("slashblade:judgement_cut")) return "slashblade:judgement_cut_slash_air";
        if (!boss.onGround() && id.equals("slashblade:judgement_cut_slash_just2")) return "slashblade:judgement_cut_slash_air_just2";
        return id;
    }
}
