package com.starfantasy.bosses.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class RuinGraderConfig {
    private static final List<String> DEFAULT_DEATH_DROPS = List.of(
            "minecraft:copper_ingot:24", "minecraft:iron_ingot:12", "minecraft:redstone_block",
            "minecraft:diamond:6", "starfantasy_bosses:chaos_furnace_core");
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.DoubleValue BOSS_HEALTH;
    private static final ForgeConfigSpec.DoubleValue ARMOR;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_TAKEN_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue MAGIC_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue FIXED_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_CAP;
    private static final ForgeConfigSpec.IntValue HIT_INVULNERABILITY_TICKS;
    private static final ForgeConfigSpec.IntValue DEATH_EXPERIENCE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DEATH_DROPS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("ruin_grader");
        builder.define("deathDropsVersion", 1);
        BOSS_HEALTH = builder.comment("最大生命值。")
                .defineInRange("bossHealth", 400.0D, 1.0D, 100000.0D);
        ARMOR = builder.comment("护甲与盔甲韧性。")
                .defineInRange("armor", 20.0D, 0.0D, 1000.0D);
        DAMAGE_MULTIPLIER = builder.comment("伤害倍率。")
                .defineInRange("damageMultiplier", 1.0D, 0.0D, 1000.0D);
        DAMAGE_TAKEN_MULTIPLIER = builder.comment("非眩晕状态承伤倍率。")
                .defineInRange("damageTakenMultiplier", 0.45D, 0.0D, 1000.0D);
        MAGIC_DAMAGE_REDUCTION = builder.comment("魔法减伤比例。")
                .defineInRange("magicDamageReduction", 0.25D, 0.0D, 1.0D);
        FIXED_DAMAGE_REDUCTION = builder.comment("常态减伤比例。")
                .defineInRange("fixedDamageReduction", 0.0D, 0.0D, 1.0D);
        DAMAGE_CAP = builder.comment("单次伤害上限，0 为不限制。")
                .defineInRange("damageCap", 20.0D, 0.0D, 100000.0D);
        HIT_INVULNERABILITY_TICKS = builder.comment("受击无敌时间（tick）。")
                .defineInRange("hitInvulnerabilityTicks", 2, 0, Integer.MAX_VALUE);
        DEATH_EXPERIENCE = builder.comment("死亡掉落经验。")
                .defineInRange("deathExperience", 5000, 0, Integer.MAX_VALUE);
        DEATH_DROPS = builder.comment("死亡掉落：modid:item[:数量|最小数量-最大数量]。")
                .defineListAllowEmpty(List.of("deathDrops"), DEFAULT_DEATH_DROPS,
                        value -> value instanceof String entry && !entry.isBlank());
        builder.pop();
        SPEC = builder.build();
    }

    private RuinGraderConfig() {}

    private static <T> T value(ForgeConfigSpec.ConfigValue<T> setting) {
        return SPEC.isLoaded() ? setting.get() : setting.getDefault();
    }

    public static double bossHealth() { return value(BOSS_HEALTH); }
    public static double armor() { return value(ARMOR); }
    public static double damageMultiplier() { return value(DAMAGE_MULTIPLIER); }
    public static double damageTakenMultiplier() { return value(DAMAGE_TAKEN_MULTIPLIER); }
    public static double magicDamageReduction() { return value(MAGIC_DAMAGE_REDUCTION); }
    public static double fixedDamageReduction() { return value(FIXED_DAMAGE_REDUCTION); }
    public static double damageCap() { return value(DAMAGE_CAP); }
    public static int hitInvulnerabilityTicks() { return value(HIT_INVULNERABILITY_TICKS); }
    public static int deathExperience() { return value(DEATH_EXPERIENCE); }
    public static List<String> deathDrops() { return List.copyOf(value(DEATH_DROPS)); }
    public static List<String> defaultDeathDrops() { return DEFAULT_DEATH_DROPS; }
}
