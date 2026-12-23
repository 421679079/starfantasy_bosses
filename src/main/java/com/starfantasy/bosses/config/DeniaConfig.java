package com.starfantasy.bosses.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class DeniaConfig {
    private static final List<String> DEFAULT_DEATH_DROPS = List.of(
            "starfantasy_bosses:denia_doll", "starfantasy_bosses:yellow_moon_fragment", "starfantasy_bosses:threnodian_ingot:3");

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.DoubleValue BOSS_HEALTH;
    private static final ForgeConfigSpec.DoubleValue ARMOR;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_TAKEN_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue MAGIC_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue FIXED_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_CAP;
    private static final ForgeConfigSpec.IntValue HIT_INVULNERABILITY_TICKS;
    private static final ForgeConfigSpec.DoubleValue FINAL_ART_CORE_HEALTH;
    private static final ForgeConfigSpec.IntValue DEATH_EXPERIENCE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DEATH_DROPS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("denia");
        BOSS_HEALTH = builder
                .comment("最大生命值。")
                .defineInRange("bossHealth", 600.0D, 1.0D, 100000.0D);
        ARMOR = builder
                .comment("护甲与盔甲韧性。")
                .defineInRange("armor", 8.0D, 0.0D, 1000.0D);
        DAMAGE_MULTIPLIER = builder
                .comment("伤害倍率。")
                .defineInRange("damageMultiplier", 1.0D, 0.0D, 1000.0D);
        DAMAGE_TAKEN_MULTIPLIER = builder
                .comment("非眩晕状态承伤倍率。")
                .defineInRange("damageTakenMultiplier", 0.25D, 0.0D, 1000.0D);
        MAGIC_DAMAGE_REDUCTION = builder
                .comment("魔法减伤比例。")
                .defineInRange("magicDamageReduction", 0.4D, 0.0D, 1.0D);
        FIXED_DAMAGE_REDUCTION = builder
                .comment("常态减伤比例。")
                .defineInRange("fixedDamageReduction", 0.25D, 0.0D, 1.0D);
        DAMAGE_CAP = builder
                .comment("单次伤害上限，0 为不限制。")
                .defineInRange("damageCap", 40.0D, 0.0D, 100000.0D);
        HIT_INVULNERABILITY_TICKS = builder
                .comment("受击无敌时间（tick）。")
                .defineInRange("hitInvulnerabilityTicks", 10, 0, Integer.MAX_VALUE);
        FINAL_ART_CORE_HEALTH = builder
                .comment("最终阶段核心生命值。")
                .defineInRange("finalArtCoreHealth", 500.0D, 1.0D, 100000.0D);
        DEATH_EXPERIENCE = builder
                .comment("死亡掉落经验。")
                .defineInRange("deathExperience", 100000, 0, Integer.MAX_VALUE);
        DEATH_DROPS = builder
                .comment("死亡掉落：modid:item[:数量|最小数量-最大数量]。")
                .defineListAllowEmpty(List.of("deathDrops"), DEFAULT_DEATH_DROPS,
                        DeniaConfig::isValidString);
        builder.pop();
        SPEC = builder.build();
    }

    private DeniaConfig() {
    }

    public static double bossHealth() {
        return SPEC.isLoaded() ? BOSS_HEALTH.get() : BOSS_HEALTH.getDefault();
    }

    public static double armor() {
        return SPEC.isLoaded() ? ARMOR.get() : ARMOR.getDefault();
    }

    public static double damageMultiplier() {
        return DAMAGE_MULTIPLIER.get();
    }

    public static double damageTakenMultiplier() {
        return DAMAGE_TAKEN_MULTIPLIER.get();
    }

    public static double magicDamageReduction() {
        return MAGIC_DAMAGE_REDUCTION.get();
    }

    public static double fixedDamageReduction() {
        return FIXED_DAMAGE_REDUCTION.get();
    }

    public static double damageCap() {
        return DAMAGE_CAP.get();
    }

    public static int hitInvulnerabilityTicks() {
        return HIT_INVULNERABILITY_TICKS.get();
    }

    public static double finalArtCoreHealth() {
        return SPEC.isLoaded() ? FINAL_ART_CORE_HEALTH.get() : FINAL_ART_CORE_HEALTH.getDefault();
    }

    public static int deathExperience() {
        return DEATH_EXPERIENCE.get();
    }

    public static List<String> deathDrops() {
        return List.copyOf(SPEC.isLoaded() ? DEATH_DROPS.get() : DEATH_DROPS.getDefault());
    }

    public static List<String> defaultDeathDrops() {
        return DEFAULT_DEATH_DROPS;
    }

    private static boolean isValidString(Object value) {
        return value instanceof String string && !string.isBlank();
    }
}
