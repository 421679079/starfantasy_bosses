package com.starfantasy.bosses.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class CorruptedHeroConfig {
    private static final List<String> DEFAULT_NEARBY_PLAYER_DEBUFFS = List.of("minecraft:hunger:5:200");
    private static final List<String> DEFAULT_ATTACK_HIT_DEBUFFS = List.of("minecraft:wither:4:200");
    private static final List<String> DEFAULT_DEATH_DROPS = List.of(
            "starfantasy_bosses:blue_moon_fragment", "starfantasy_bosses:starsteel_ingot:3");

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.DoubleValue BOSS_HEALTH;
    private static final ForgeConfigSpec.DoubleValue BOSS_ARMOR;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_TAKEN_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue DAMAGE_CAP;
    private static final ForgeConfigSpec.IntValue HIT_INVULNERABILITY_TICKS;
    private static final ForgeConfigSpec.DoubleValue MAGIC_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.DoubleValue FIXED_DAMAGE_REDUCTION;
    private static final ForgeConfigSpec.IntValue DEATH_EXPERIENCE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DEATH_DROPS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> NEARBY_PLAYER_DEBUFFS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ATTACK_HIT_DEBUFFS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("corrupted_hero");
        builder.define("deathDropsVersion", 1);
        BOSS_HEALTH = builder
                .comment("最大生命值。")
                .defineInRange("bossHealth", 500.0D, 1.0D, 100000.0D);
        BOSS_ARMOR = builder
                .comment("护甲与盔甲韧性。")
                .defineInRange("armor", 12.0D, 0.0D, 1000.0D);
        DAMAGE_MULTIPLIER = builder
                .comment("伤害倍率。")
                .defineInRange("damageMultiplier", 1.0D, 0.0D, 1000.0D);
        DAMAGE_TAKEN_MULTIPLIER = builder
                .comment("非眩晕状态承伤倍率。")
                .defineInRange("damageTakenMultiplier", 0.45D, 0.0D, 1000.0D);
        DAMAGE_CAP = builder
                .comment("单次伤害上限，0 为不限制。")
                .defineInRange("damageCap", 20.0D, 0.0D, 100000.0D);
        HIT_INVULNERABILITY_TICKS = builder
                .comment("受击无敌时间（tick）。")
                .defineInRange("hitInvulnerabilityTicks", 10, 0, Integer.MAX_VALUE);
        MAGIC_DAMAGE_REDUCTION = builder
                .comment("魔法减伤比例。")
                .defineInRange("magicDamageReduction", 0.3D, 0.0D, 1.0D);
        FIXED_DAMAGE_REDUCTION = builder
                .comment("常态减伤比例。")
                .defineInRange("fixedDamageReduction", 0.15D, 0.0D, 1.0D);
        DEATH_EXPERIENCE = builder
                .comment("死亡掉落经验。")
                .defineInRange("deathExperience", 50000, 0, Integer.MAX_VALUE);
        DEATH_DROPS = builder
                .comment("死亡掉落：modid:item[:数量|最小数量-最大数量]。")
                .defineListAllowEmpty(List.of("deathDrops"), DEFAULT_DEATH_DROPS,
                        CorruptedHeroConfig::isValidString);
        builder.push("debuffs");
        NEARBY_PLAYER_DEBUFFS = builder
                .comment("周围玩家效果：modid:effect:等级:持续tick。")
                .defineListAllowEmpty(List.of("nearbyPlayerDebuffs"), DEFAULT_NEARBY_PLAYER_DEBUFFS,
                        CorruptedHeroConfig::isValidString);
        ATTACK_HIT_DEBUFFS = builder
                .comment("命中附加效果：modid:effect:等级:持续tick。")
                .defineListAllowEmpty(List.of("attackHitDebuffs"), DEFAULT_ATTACK_HIT_DEBUFFS,
                        CorruptedHeroConfig::isValidString);
        builder.pop();
        builder.pop();
        SPEC = builder.build();
    }

    private CorruptedHeroConfig() {
    }

    public static double bossHealth() {
        return SPEC.isLoaded() ? BOSS_HEALTH.get() : BOSS_HEALTH.getDefault();
    }

    public static double armor() {
        return SPEC.isLoaded() ? BOSS_ARMOR.get() : BOSS_ARMOR.getDefault();
    }

    public static double damageMultiplier() {
        return SPEC.isLoaded() ? DAMAGE_MULTIPLIER.get() : DAMAGE_MULTIPLIER.getDefault();
    }

    public static double damageTakenMultiplier() {
        return DAMAGE_TAKEN_MULTIPLIER.get();
    }

    public static double damageCap() {
        return DAMAGE_CAP.get();
    }

    public static int hitInvulnerabilityTicks() {
        return HIT_INVULNERABILITY_TICKS.get();
    }

    public static double magicDamageReduction() {
        return MAGIC_DAMAGE_REDUCTION.get();
    }

    public static double fixedDamageReduction() {
        return FIXED_DAMAGE_REDUCTION.get();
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

    public static List<String> nearbyPlayerDebuffs() {
        return List.copyOf(NEARBY_PLAYER_DEBUFFS.get());
    }

    public static List<String> attackHitDebuffs() {
        return List.copyOf(ATTACK_HIT_DEBUFFS.get());
    }

    private static boolean isValidString(Object value) {
        return value instanceof String string && !string.isBlank();
    }
}
