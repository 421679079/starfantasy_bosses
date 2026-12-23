package com.starfantasy.bosses.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class VoidWormConfig {
    private static final List<String> DEFAULT_DEATH_DROPS = List.of(
            "starfantasy_bosses:game_cartridge", "starfantasy_bosses:exostrider_figure", "starfantasy_bosses:flying_charm");
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue INCLUDE_CINEMATIC_STAGES;
    private static final ForgeConfigSpec.DoubleValue BOSS_HEALTH;
    private static final ForgeConfigSpec.DoubleValue ARMOR;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue FINAL_CORE_DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_CAP;
    private static final ForgeConfigSpec.DoubleValue MAGIC_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue FIXED_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue BODY_DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.IntValue HIT_INVULNERABILITY_TICKS, DEATH_EXPERIENCE;
    public static final int DEFAULT_WEB_WARNING_TICKS=40, MIN_WEB_WARNING_TICKS=20, MAX_WEB_WARNING_TICKS=100;
    private static final ForgeConfigSpec.IntValue WEB_WARNING_TICKS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DEATH_DROPS;
    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.push("void_worm");
        INCLUDE_CINEMATIC_STAGES = builder.comment("是否包含演出阶段。")
                .define("includeCinematicStages", false);
        BOSS_HEALTH = builder.comment("最大生命值。").defineInRange("bossHealth", 1000.00D, 1.0D, 100000.0D);
        ARMOR = builder.comment("护甲与盔甲韧性。").defineInRange("armor", 16.00D, 0.0D, 1000.0D);
        DAMAGE_MULTIPLIER = builder.comment("伤害倍率。").defineInRange("damageMultiplier", 1.00D, 0.0D, 1000.0D);
        FINAL_CORE_DAMAGE_MULTIPLIER = builder.comment("最终阶段时，核心的易伤倍率").defineInRange("finalCoreDamageMultiplier", 2.50D, 0.0D, 1000.0D);
        DAMAGE_CAP = builder.comment("单次伤害上限，0 为不限制。").defineInRange("damageCap", 20.00D, 0.0D, 100000.0D);
        MAGIC_DAMAGE_REDUCTION = builder.comment("魔法减伤比例。").defineInRange("magicDamageReduction", 0.64D, 0.0D, 1.0D);
        FIXED_DAMAGE_REDUCTION = builder.comment("常态减伤比例。").defineInRange("fixedDamageReduction", 0.50D, 0.0D, 1.0D);
        BODY_DAMAGE_MULTIPLIER = builder.comment("身体、尾巴与能量节点的承伤倍率。").defineInRange("bodyDamageMultiplier", 0.80D, 0.0D, 1000.0D);
        HIT_INVULNERABILITY_TICKS = builder.comment("受击无敌时间（tick）。").defineInRange("hitInvulnerabilityTicks", 0, 0, Integer.MAX_VALUE);
        WEB_WARNING_TICKS = builder.comment("激光网预警时间（tick）。")
                .defineInRange("laserWebWarningTicks", DEFAULT_WEB_WARNING_TICKS, MIN_WEB_WARNING_TICKS, MAX_WEB_WARNING_TICKS);
        DEATH_EXPERIENCE = builder.comment("死亡掉落经验。").defineInRange("deathExperience", 500000, 0, Integer.MAX_VALUE);
        DEATH_DROPS = builder.comment("完整死亡掉落列表，空列表不掉落物品：modid:item[:数量|最小数量-最大数量]。修改后重启或重载战利品表生效。")
                .defineListAllowEmpty(List.of("deathDrops"), DEFAULT_DEATH_DROPS, v -> v instanceof String s && !s.isBlank());
        builder.comment("掉落配置格式版本，用于从旧版额外掉落列表迁移，请勿修改。")
                .defineInRange("deathDropsVersion", 1, 1, 1);
        builder.pop();
        SPEC = builder.build();
    }
    public static boolean includeCinematicStages() { return SPEC.isLoaded() ? INCLUDE_CINEMATIC_STAGES.get() : INCLUDE_CINEMATIC_STAGES.getDefault(); }
    public static double bossHealth() { return SPEC.isLoaded() ? BOSS_HEALTH.get() : BOSS_HEALTH.getDefault(); }
    public static double armor() { return SPEC.isLoaded() ? ARMOR.get() : ARMOR.getDefault(); }
    public static double damageMultiplier() { return SPEC.isLoaded() ? DAMAGE_MULTIPLIER.get() : DAMAGE_MULTIPLIER.getDefault(); }
    public static double finalCoreDamageMultiplier() { return SPEC.isLoaded() ? FINAL_CORE_DAMAGE_MULTIPLIER.get() : FINAL_CORE_DAMAGE_MULTIPLIER.getDefault(); }
    public static double damageCap() { return SPEC.isLoaded() ? DAMAGE_CAP.get() : DAMAGE_CAP.getDefault(); }
    public static double magicDamageReduction() { return SPEC.isLoaded() ? MAGIC_DAMAGE_REDUCTION.get() : MAGIC_DAMAGE_REDUCTION.getDefault(); }
    public static double fixedDamageReduction() { return SPEC.isLoaded() ? FIXED_DAMAGE_REDUCTION.get() : FIXED_DAMAGE_REDUCTION.getDefault(); }
    public static double bodyDamageMultiplier() { return SPEC.isLoaded() ? BODY_DAMAGE_MULTIPLIER.get() : BODY_DAMAGE_MULTIPLIER.getDefault(); }
    public static int hitInvulnerabilityTicks() { return SPEC.isLoaded() ? HIT_INVULNERABILITY_TICKS.get() : HIT_INVULNERABILITY_TICKS.getDefault(); }
    public static int laserWebWarningTicks() { return SPEC.isLoaded() ? WEB_WARNING_TICKS.get() : WEB_WARNING_TICKS.getDefault(); }
    public static int deathExperience() { return SPEC.isLoaded() ? DEATH_EXPERIENCE.get() : DEATH_EXPERIENCE.getDefault(); }
    public static List<String> deathDrops() { return List.copyOf(SPEC.isLoaded() ? DEATH_DROPS.get() : DEATH_DROPS.getDefault()); }
    public static List<String> defaultDeathDrops() { return DEFAULT_DEATH_DROPS; }
    private VoidWormConfig() {}
}
