package com.starfantasy.bosses.config;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public final class ItemConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue GUARD_WINDOW, GUARD_IMMUNITY, GUARD_COOLDOWN;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> GUARD_BLACKLIST;
    private static final ForgeConfigSpec.BooleanValue GUARD_MOVING, GUARD_AIRBORNE, GUARD_ATTACK;
    private static final ForgeConfigSpec.BooleanValue BLOCK_GUARD_AT_ZERO_MOVEMENT_SPEED;
    private static final ForgeConfigSpec.DoubleValue GUARD_HORIZONTAL_LIMIT;
    private static final ForgeConfigSpec.DoubleValue DOLL_PULL, DOLL_EXPLOSION, STAFF_RADIUS, STAFF_DAMAGE, BOW_DAMAGE;
    private static final ForgeConfigSpec.IntValue DOLL_DURATION, DOLL_COOLDOWN, STAFF_DURATION, STAFF_COOLDOWN, BOW_COOLDOWN;
    private static final ForgeConfigSpec.IntValue IDEAL_CITY_CHARGE, IDEAL_CITY_COOLDOWN, IDEAL_CITY_DURATION;
    private static final ForgeConfigSpec.DoubleValue FLEURDELYS_ATTACK, FLEURDELYS_SPEED, FLEURDELYS_REACH, FLEURDELYS_DAMAGE;
    private static final ForgeConfigSpec.IntValue FLEURDELYS_COOLDOWN;
    private static final ForgeConfigSpec.IntValue HALO_BLESSING_INTERVAL, REALM_CAST_TICKS, LIFE_RAY_COOLDOWN;
    private static final ForgeConfigSpec.DoubleValue CAST_HORIZONTAL_LIMIT, LIFE_RAY_HEALING, LIFE_RAY_DAMAGE;
    private static final ForgeConfigSpec.BooleanValue LIFE_RAY_UNDEAD_ONLY, LIFE_RAY_FLOWERS;
    private static final ForgeConfigSpec.BooleanValue HALO_UNIQUE;
    private static final ForgeConfigSpec.IntValue SERAPH_LAYERS, SERAPH_DURATION, SERAPH_COOLDOWN, SERAPH_INTERVAL;
    private static final ForgeConfigSpec.DoubleValue SERAPH_COUNTER_MULTIPLIER;
    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.comment("格挡").push("guard");
        GUARD_WINDOW = builder.comment("格挡窗口时间(tick)").defineInRange("windowTicks", 10, 0, 200);
        GUARD_IMMUNITY = builder.comment("格挡成功的额外无敌时间(tick)").defineInRange("invulnerabilityTicks", 10, 0, 200);
        GUARD_COOLDOWN = builder.comment("格挡冷却时间tick").defineInRange("cooldownTicks", 30, 0, 200);
        GUARD_MOVING = builder.comment("允许移动中格挡").define("allowMovingGuard", true);
        BLOCK_GUARD_AT_ZERO_MOVEMENT_SPEED = builder.comment("移动速度为0时禁止格挡").define("blockGuardAtZeroMovementSpeed", true);
        GUARD_AIRBORNE = builder.comment("允许空中格挡").define("allowAirGuard", true);
        GUARD_ATTACK = builder.comment("允许格挡时攻击").define("allowAttackWhileGuarding", false);
        GUARD_HORIZONTAL_LIMIT = builder.comment("格挡时的水平速度限制").defineInRange("guardHorizontalSpeedLimit", 0.1, 0.0, Double.MAX_VALUE);
        GUARD_BLACKLIST = builder.comment("以下实体造成的伤害不可格挡")
                .defineListAllowEmpty("entityBlacklist", List.of("minecraft:area_effect_cloud"),
                        entry -> entry instanceof String id && ResourceLocation.tryParse(id) != null);
        builder.pop();
        builder.comment("共鸣回响达妮娅").push("denia_doll");
        DOLL_PULL = builder.comment("吸引伤害").defineInRange("pullDamage", 10.0, 0.0, 100000.0);
        DOLL_EXPLOSION = builder.comment("爆炸伤害").defineInRange("explosionDamage", 40.0, 0.0, 100000.0);
        DOLL_DURATION = builder.comment("持续时间（tick）").defineInRange("durationTicks", 400, 1, Integer.MAX_VALUE);
        DOLL_COOLDOWN = builder.comment("冷却时间（tick）").defineInRange("cooldownTicks", 600, 0, Integer.MAX_VALUE);
        builder.pop();
        builder.comment("万有引力法杖").push("gravity_staff");
        StarsteelSettings.defineGravityStaff(builder);
        STAFF_RADIUS = builder.comment("结界半径").defineInRange("radius", 10.0, 0.5, 64.0);
        STAFF_DURATION = builder.comment("最长持续时间（tick）").defineInRange("maxDurationTicks", 240, 1, 72000);
        STAFF_COOLDOWN = builder.comment("冷却时间（tick）").defineInRange("cooldownTicks", 200, 0, 72000);
        STAFF_DAMAGE = builder.comment("结界伤害").defineInRange("damage", 1.0, 0.0, 100000.0);
        builder.pop();
        builder.comment("闪耀于终焉之弓").push("finality_bow");
        BOW_DAMAGE = builder.comment("伤害").defineInRange("damage", 300.0, 0.0, 1000000.0);
        BOW_COOLDOWN = builder.comment("冷却时间（tick）").defineInRange("cooldownTicks", 1200, 0, Integer.MAX_VALUE);
        builder.pop();
        builder.comment("遥远的理想之城").push("ideal_city_necklace");
        IDEAL_CITY_CHARGE = builder.comment("右键引导时间（tick）").defineInRange("chargeTicks", 50, 1, 72000);
        IDEAL_CITY_COOLDOWN = builder.comment("冷却时间（tick）").defineInRange("cooldownTicks", 1200, 0, Integer.MAX_VALUE);
        IDEAL_CITY_DURATION = builder.comment("持续时间（tick）").defineInRange("durationTicks", 200, 1, Integer.MAX_VALUE - 65);
        builder.pop();
        builder.comment("共鸣回响芙露德丽斯").push("fleurdelys_sword");
        FLEURDELYS_ATTACK = builder.comment("攻击力").defineInRange("attackDamage", 20.0, 1.0, 2048.0);
        FLEURDELYS_SPEED = builder.comment("攻击速度").defineInRange("attackSpeed", 1.6, 0.01, 1024.0);
        FLEURDELYS_REACH = builder.comment("最实体范围").defineInRange("entityReach", 4.0, 0.0, 1024.0);
        FLEURDELYS_DAMAGE = builder.comment("风哮之刃爆发伤害。").defineInRange("skillDamage", 100.0, 0.0, 1000000.0);
        FLEURDELYS_COOLDOWN = builder.comment("冷却时间（tick）").defineInRange("cooldownTicks", 600, 0, Integer.MAX_VALUE);
        builder.pop();
        builder.comment("创世神环").push("halo_of_creation");
        HALO_BLESSING_INTERVAL = builder.comment("获得三月祝福的间隔(tick)").defineInRange("blessingIntervalTicks", 600, 1, Integer.MAX_VALUE);
        CAST_HORIZONTAL_LIMIT = builder.comment("施法时的水平速度限制").defineInRange("castHorizontalSpeedLimit", 0.1, 0.0, Double.MAX_VALUE);
        HALO_UNIQUE = builder.comment("是否全服唯一").define("uniquePerWorld", true);
        builder.comment("创世领域").push("god_realm");
        REALM_CAST_TICKS = builder.comment("施法所需时间(tick)").defineInRange("castTicks", 40, 1, Integer.MAX_VALUE);
        builder.pop();
        builder.comment("生息射线").push("life_ray");
        LIFE_RAY_HEALING = builder.comment("治疗量的玩家生命值倍率").defineInRange("healingMaxHealthMultiplier", 1.0, 0.0, Double.MAX_VALUE);
        LIFE_RAY_DAMAGE = builder.comment("伤害值的玩家生命值倍率").defineInRange("damageMaxHealthMultiplier", 2.0, 0.0, Double.MAX_VALUE);
        LIFE_RAY_UNDEAD_ONLY = builder.comment("是否只伤害亡灵生物").define("undeadOnly", false);
        LIFE_RAY_FLOWERS = builder.comment("击杀生物时，是否长出花朵").define("flowersOnKill", true);
        LIFE_RAY_COOLDOWN = builder.comment("冷却时间(tick)").defineInRange("cooldownTicks", 300, 0, Integer.MAX_VALUE);
        builder.pop();
        builder.comment("炽天覆七重圆环").push("seraph_shield");
        SERAPH_LAYERS = builder.comment("护盾层数").defineInRange("layers", 7, 1, 64);
        SERAPH_DURATION = builder.comment("最大持续时间(tick)，0为无限").defineInRange("maxDurationTicks", 0, 0, Integer.MAX_VALUE);
        SERAPH_COOLDOWN = builder.comment("冷却时间(tick)").defineInRange("cooldownTicks", 200, 0, Integer.MAX_VALUE);
        SERAPH_INTERVAL = builder.comment("护盾消除最小间隔(tick)").defineInRange("layerIntervalTicks", 5, 0, Integer.MAX_VALUE);
        SERAPH_COUNTER_MULTIPLIER = builder.comment("反击倍率").defineInRange("counterMultiplier", 2.0, 0.0, Double.MAX_VALUE);
        builder.pop();
        builder.pop();
        StarsteelSettings.define(builder);
        StarsteelSettings.defineMechaArmor(builder);
        StarsteelSettings.defineNetherite(builder);
        StarsteelSettings.defineDreamMaker(builder);
        SPEC = builder.build();
    }
    static <T> T value(ForgeConfigSpec.ConfigValue<T> option) { return SPEC.isLoaded() ? option.get() : option.getDefault(); }
    public static double deniaDollPullDamage() { return value(DOLL_PULL); }
    public static double deniaDollExplosionDamage() { return value(DOLL_EXPLOSION); }
    public static int deniaDollDurationTicks() { return value(DOLL_DURATION); }
    public static int deniaDollCooldownTicks() { return value(DOLL_COOLDOWN); }
    public static double gravityStaffRadius() { return value(STAFF_RADIUS); }
    public static int gravityStaffMaxDurationTicks() { return value(STAFF_DURATION); }
    public static int gravityStaffCooldownTicks() { return value(STAFF_COOLDOWN); }
    public static double gravityStaffDamage() { return value(STAFF_DAMAGE); }
    public static double finalityBowDamage() { return value(BOW_DAMAGE); }
    public static int finalityBowCooldownTicks() { return value(BOW_COOLDOWN); }
    public static int idealCityNecklaceChargeTicks() { return value(IDEAL_CITY_CHARGE); }
    public static int idealCityNecklaceCooldownTicks() { return value(IDEAL_CITY_COOLDOWN); }
    public static int idealCityNecklaceDurationTicks() { return value(IDEAL_CITY_DURATION); }
    public static double fleurdelysAttackDamage() { return value(FLEURDELYS_ATTACK); }
    public static double fleurdelysAttackSpeed() { return value(FLEURDELYS_SPEED); }
    public static double fleurdelysEntityReach() { return value(FLEURDELYS_REACH); }
    public static double fleurdelysSkillDamage() { return value(FLEURDELYS_DAMAGE); }
    public static int fleurdelysCooldownTicks() { return value(FLEURDELYS_COOLDOWN); }
    public static int creationHaloBlessingInterval() { return value(HALO_BLESSING_INTERVAL); }
    public static double creationCastHorizontalLimit() { return value(CAST_HORIZONTAL_LIMIT); }
    public static int creationRealmCastTicks() { return value(REALM_CAST_TICKS); }
    public static double lifeRayHealingMultiplier() { return value(LIFE_RAY_HEALING); }
    public static double lifeRayDamageMultiplier() { return value(LIFE_RAY_DAMAGE); }
    public static boolean lifeRayUndeadOnly() { return value(LIFE_RAY_UNDEAD_ONLY); }
    public static boolean lifeRayFlowersOnKill() { return value(LIFE_RAY_FLOWERS); }
    public static int lifeRayCooldownTicks() { return value(LIFE_RAY_COOLDOWN); }
    public static boolean creationHaloUnique() { return value(HALO_UNIQUE); }
    public static int seraphShieldLayers() { return value(SERAPH_LAYERS); }
    public static int seraphShieldDuration() { return value(SERAPH_DURATION); }
    public static int seraphShieldCooldown() { return value(SERAPH_COOLDOWN); }
    public static int seraphShieldInterval() { return value(SERAPH_INTERVAL); }
    public static double seraphShieldCounterMultiplier() { return value(SERAPH_COUNTER_MULTIPLIER); }
    public static boolean allowMovingGuard() { return value(GUARD_MOVING); }
    public static boolean blockGuardAtZeroMovementSpeed() { return value(BLOCK_GUARD_AT_ZERO_MOVEMENT_SPEED); }
    public static boolean allowAirGuard() { return value(GUARD_AIRBORNE); }
    public static boolean allowAttackWhileGuarding() { return value(GUARD_ATTACK); }
    public static double guardHorizontalSpeedLimit() { return value(GUARD_HORIZONTAL_LIMIT); }
    public static int guardWindowTicks() { return value(GUARD_WINDOW); }
    public static int guardInvulnerabilityTicks() { return value(GUARD_IMMUNITY); }
    public static int guardCooldownTicks() { return value(GUARD_COOLDOWN); }
    public static List<? extends String> guardEntityBlacklist() { return value(GUARD_BLACKLIST); }
    private ItemConfig() {}
}
