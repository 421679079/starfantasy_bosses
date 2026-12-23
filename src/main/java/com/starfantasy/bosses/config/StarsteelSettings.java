package com.starfantasy.bosses.config;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.StarsteelSettingsMessage;
import com.starfantasy.library.vfx.api.DimensionalTide;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class StarsteelSettings {
    public record Revival(double healthFraction, int invincibilityTicks, int cooldownTicks) {
        public Revival {
            if (!(healthFraction > 0 && healthFraction <= 1) || invincibilityTicks < 1 || cooldownTicks < 1)
                throw new IllegalArgumentException("Invalid chestplate revival settings");
        }
    }
    public record BootSkill(double teleportDistance, int invincibilityTicks, int cooldownTicks) {
        public boolean dash() { return teleportDistance == 0; }
    }
    public record Leggings(boolean immuneToAll, List<String> whitelist) {
        public Leggings {
            whitelist = List.copyOf(whitelist);
        }
    }
    public record Armor(int defense, double toughness, int durability, double resistance,
                        Revival revival, BootSkill boots, Leggings leggings, Double damageLimit) {}
    private record SkillDefaults(double damageLimit, double healthFraction, int revivalCooldown, BootSkill boots, Leggings leggings) {}
    private static final SkillDefaults STARSTEEL_SKILLS = new SkillDefaults(12, .3, 3600, new BootSkill(0, 10, 300),
            new Leggings(false, List.of("minecraft:darkness", "minecraft:blindness", "minecraft:hunger",
                    "minecraft:nausea", "minecraft:slowness")));
    private static final SkillDefaults THRENODIAN_SKILLS = new SkillDefaults(10, .4, 2400, new BootSkill(10, 10, 300),
            new Leggings(false, List.of("minecraft:darkness", "minecraft:blindness", "minecraft:hunger",
                    "minecraft:nausea", "minecraft:slowness", "minecraft:weakness", "minecraft:poison",
                    "minecraft:wither", "minecraft:levitation")));
    private static final SkillDefaults EXOSTRIDER_SKILLS = new SkillDefaults(8, .5, 1200, new BootSkill(15, 10, 200),
            new Leggings(true, List.of("star_fantasy:broken_heart")));
    public record Staff(double damage, double speed, double reach, int durability) {}
    public record Polearm(double damage, double speed, double reach) {}
    private record PolearmOptions(ForgeConfigSpec.DoubleValue damage, ForgeConfigSpec.DoubleValue speed,
                                 ForgeConfigSpec.DoubleValue reach) {
        static PolearmOptions define(ForgeConfigSpec.Builder builder, String key, String name, double damage, double reach) {
            builder.comment(name).push(key);
            var options = defineStats(builder, damage, reach);
            builder.pop();
            return options;
        }

        static PolearmOptions defineStats(ForgeConfigSpec.Builder builder, double damage, double reach) {
            return new PolearmOptions(
                    builder.comment("攻击力").defineInRange("attackDamage", damage, 1.0, 2048.0),
                    builder.comment("攻击速度").defineInRange("attackSpeed", 1.0, 0.01, 1024.0),
                    builder.comment("实体范围").defineInRange("entityReach", reach, 3.0, 64.0));
        }

        Polearm read() {
            return new Polearm(ItemConfig.value(damage), ItemConfig.value(speed), ItemConfig.value(reach));
        }
    }
    public record Weapon(double damage, double speed, double reach, int durability, double skillDamageMultiplier, int skillCooldownTicks) {}
    public record Lance(double damage, double speed, double reach, int durability,
                        double skillDamageMultiplier, int skillCooldownTicks, double blackHoleRadius) {}
    public record Snapshot(Map<Type, Armor> pieces, Map<Type, Armor> exostrider, Map<Type, Armor> threnodian,
                           Weapon weapon, Lance lance, Staff dreamMaker, Polearm netheriteHalberd, Polearm netheriteSpear,
                           Polearm netheriteStaff, Polearm gravityStaff) {
        public Snapshot {
            pieces = Map.copyOf(pieces);
            exostrider = Map.copyOf(exostrider);
            threnodian = Map.copyOf(threnodian);
        }
    }
    private record HelmetOptions(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue limit) {
        static HelmetOptions define(ForgeConfigSpec.Builder builder, double limit) {
            return new HelmetOptions(
                    builder.comment("是否持有技能").define("hasSpecialSkill", true),
                    builder.comment("伤害限制").defineInRange("damageLimit", limit, 0.0, (double) Float.MAX_VALUE));
        }

        Double read() {
            return ItemConfig.value(enabled) ? ItemConfig.value(limit) : null;
        }
    }
    private record RevivalOptions(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue fraction,
                                  ForgeConfigSpec.IntValue invincibility, ForgeConfigSpec.IntValue cooldown) {
        static RevivalOptions define(ForgeConfigSpec.Builder builder, double fraction, int cooldown) {
            return new RevivalOptions(
                    builder.comment("持有特殊技能").define("hasSpecialSkill", true),
                    builder.comment("触发根性时恢复的最大生命值").defineInRange("revivalHealthFraction", fraction, 0.000001, 1.0),
                    builder.comment("触发根性的无敌时间(tick)").defineInRange("revivalInvincibilityTicks", 40, 1, Integer.MAX_VALUE),
                    builder.comment("根性冷却时间(tick)").defineInRange("revivalCooldownTicks", cooldown, 1, Integer.MAX_VALUE));
        }
        Revival read() {
            if (!ItemConfig.value(enabled)) return null;
            return new Revival(ItemConfig.value(fraction), ItemConfig.value(invincibility), ItemConfig.value(cooldown));
        }
    }
    private record BootOptions(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue distance,
                               ForgeConfigSpec.IntValue invincibility, ForgeConfigSpec.IntValue cooldown) {
        static BootOptions define(ForgeConfigSpec.Builder builder, BootSkill defaults) {
            String action = defaults.dash() ? "冲刺" : "瞬移";
            return new BootOptions(
                    builder.comment("持有特殊技能").define("hasSpecialSkill", true),
                    defaults.dash() ? null : builder.comment("最大瞬移距离")
                            .defineInRange("maxTeleportDistance", defaults.teleportDistance(), 0.1, 1024.0),
                    builder.comment(action + "的无敌时间(tick)").defineInRange(
                            defaults.dash() ? "dashInvincibilityTicks" : "teleportInvincibilityTicks",
                            defaults.invincibilityTicks(), 0, Integer.MAX_VALUE),
                    builder.comment(action + "冷却时间(tick)").defineInRange(
                            defaults.dash() ? "dashCooldownTicks" : "teleportCooldownTicks",
                            defaults.cooldownTicks(), 1, Integer.MAX_VALUE));
        }

        BootSkill read() {
            if (!ItemConfig.value(enabled)) return null;
            return new BootSkill(distance == null ? 0 : ItemConfig.value(distance),
                    ItemConfig.value(invincibility), ItemConfig.value(cooldown));
        }
    }
    private record LeggingsOptions(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.BooleanValue immuneToAll,
                                   ForgeConfigSpec.ConfigValue<List<? extends String>> whitelist) {
        static LeggingsOptions define(ForgeConfigSpec.Builder builder, Leggings defaults) {
            return new LeggingsOptions(
                    builder.comment("持有特殊技能").define("hasSpecialSkill", true),
                    builder.comment("免疫所有负面效果").define("immuneToAllNegativeEffects", defaults.immuneToAll()),
                    builder.comment("免疫白名单，在开启免疫所有负面效果后，这个名单会成为允许放行的负面效果")
                            .defineListAllowEmpty("immunityWhitelist", defaults.whitelist(),
                                    entry -> entry instanceof String id && !id.isBlank() && ResourceLocation.tryParse(id) != null));
        }

        Leggings read() {
            if (!ItemConfig.value(enabled)) return null;
            return new Leggings(ItemConfig.value(immuneToAll), List.copyOf(ItemConfig.value(whitelist)));
        }
    }
    private record ArmorOptions(ForgeConfigSpec.IntValue defense, ForgeConfigSpec.DoubleValue toughness,
                                ForgeConfigSpec.IntValue durability, ForgeConfigSpec.DoubleValue resistance,
                                RevivalOptions revival, BootOptions boots, LeggingsOptions leggings, HelmetOptions helmet) {
        static ArmorOptions define(ForgeConfigSpec.Builder builder, Type piece, int defense, double toughness,
                                   int durability, double resistance, SkillDefaults defaults) {
            return new ArmorOptions(builder.comment("护甲值").defineInRange("armor", defense, 0, 1000),
                    builder.comment("盔甲韧性").defineInRange("toughness", toughness, 0.0, 1000.0),
                    builder.comment("耐久度").defineInRange("durability", durability, 1, Integer.MAX_VALUE),
                    builder.comment("击退抗性").defineInRange("knockbackResistance", resistance, 0.0, 1.0),
                    piece == Type.CHESTPLATE ? RevivalOptions.define(builder, defaults.healthFraction(), defaults.revivalCooldown()) : null,
                    piece == Type.BOOTS ? BootOptions.define(builder, defaults.boots()) : null,
                    piece == Type.LEGGINGS ? LeggingsOptions.define(builder, defaults.leggings()) : null,
                    piece == Type.HELMET ? HelmetOptions.define(builder, defaults.damageLimit()) : null);
        }

        Armor read() {
            return new Armor(ItemConfig.value(defense), ItemConfig.value(toughness), ItemConfig.value(durability),
                    ItemConfig.value(resistance), revival == null ? null : revival.read(), boots == null ? null : boots.read(),
                    leggings == null ? null : leggings.read(), helmet == null ? null : helmet.read());
        }
    }
    private static final Map<Type, ArmorOptions> PIECES = new EnumMap<>(Type.class);
    private static final Map<Type, ArmorOptions> EXOSTRIDER = new EnumMap<>(Type.class);
    private static final Map<Type, ArmorOptions> THRENODIAN = new EnumMap<>(Type.class);
    private static ForgeConfigSpec.DoubleValue damage, speed, reach, skillDamageMultiplier;
    private static ForgeConfigSpec.IntValue durability, skillCooldownTicks;
    private static ForgeConfigSpec.DoubleValue lanceDamage, lanceSpeed, lanceReach, lanceSkillDamageMultiplier, blackHoleRadius;
    private static ForgeConfigSpec.IntValue lanceDurability, lanceSkillCooldownTicks;
    private static ForgeConfigSpec.DoubleValue staffDamage, staffSpeed, staffReach;
    private static ForgeConfigSpec.IntValue staffDurability;
    private static PolearmOptions netheriteHalberd, netheriteSpear, netheriteStaff, gravityStaff;
    private static ForgeConfigSpec.DoubleValue staffClawMultiplier, curtainPullMultiplier, curtainExplosionMultiplier;
    private static ForgeConfigSpec.IntValue staffClawCooldown;
    private static ForgeConfigSpec.IntValue staffCastCooldown, bubblePullDuration;
    private static ForgeConfigSpec.DoubleValue bubbleTotalDamage;
    private static volatile Snapshot client;

    static void define(ForgeConfigSpec.Builder builder) {
        builder.comment("星钢装备").push("starsteel");
        for (Type type : Type.values()) {
            String sectionName = switch (type) {
                case HELMET -> "星钢战盔";
                case CHESTPLATE -> "星钢胸甲";
                case LEGGINGS -> "星钢护腿";
                case BOOTS -> "星钢战靴";
            };
            builder.comment(sectionName).push(type.getName());
            int defense = switch (type) { case CHESTPLATE -> 8; case LEGGINGS -> 6; default -> 5; };
            PIECES.put(type, ArmorOptions.define(builder, type, defense, 4.0, 800, 0.15, STARSTEEL_SKILLS));
            builder.pop();
        }
        builder.comment("星钢长戟").push("halberd");
        durability = builder.comment("耐久度").defineInRange("durability", 1000, 1, Integer.MAX_VALUE);
        damage = builder.comment("攻击力").defineInRange("attackDamage", 12.0, 1.0, 2048.0);
        speed = builder.comment("攻击速度").defineInRange("attackSpeed", 1.0, 0.01, 1024.0);
        reach = builder.comment("实体范围").defineInRange("entityReach", 5.0, 3.0, 64.0);
        skillDamageMultiplier = builder.comment("技能的攻击力倍率").defineInRange("skillDamageMultiplier", 2.0, 0.0, 1024.0);
        skillCooldownTicks = builder.comment("技能冷却（tick）").defineInRange("skillCooldownTicks", 400, 0, Integer.MAX_VALUE);
        builder.pop(2);
    }

    static void defineGravityStaff(ForgeConfigSpec.Builder builder) {
        gravityStaff = PolearmOptions.defineStats(builder, 8.0, 4.0);
    }

    static void defineNetherite(ForgeConfigSpec.Builder builder) {
        netheriteHalberd = PolearmOptions.define(builder, "netherite_halberd", "下界合金战戟", 10.0, 5.0);
        netheriteSpear = PolearmOptions.define(builder, "netherite_spear", "下界合金长枪", 8.0, 5.0);
        netheriteStaff = PolearmOptions.define(builder, "netherite_staff", "下界合金法杖", 8.0, 4.0);
    }

    static void defineMechaArmor(ForgeConfigSpec.Builder builder) {
        defineMechaSet(builder, "threnodian", "鸣式", THRENODIAN, 4.0, 1600, 0.2, THRENODIAN_SKILLS);
        builder.push("threnodian");
        builder.comment("鸣式死棘枪").push("lance");
        lanceDurability = builder.comment("耐久度").defineInRange("durability", 1600, 1, Integer.MAX_VALUE);
        lanceDamage = builder.comment("攻击力").defineInRange("attackDamage", 14.0, 1.0, 2048.0);
        lanceSpeed = builder.comment("攻击速度").defineInRange("attackSpeed", 1.0, 0.01, 1024.0);
        lanceReach = builder.comment("实体范围").defineInRange("entityReach", 5.0, 3.0, 64.0);
        lanceSkillDamageMultiplier = builder.comment("黑洞爆炸的攻击力倍率").defineInRange("skillDamageMultiplier", 5.0, 0.0, 1024.0);
        lanceSkillCooldownTicks = builder.comment("技能冷却（tick）").defineInRange("skillCooldownTicks", 800, 0, Integer.MAX_VALUE);
        blackHoleRadius = builder.comment("黑洞的牵引半径（格），爆炸伤害半径为其一半").defineInRange("blackHoleRadius", 20.0, 1.0, 256.0);
        builder.pop(2);
        defineMechaSet(builder, "exostrider", "救世", EXOSTRIDER, 5.0, 2000, 0.25, EXOSTRIDER_SKILLS);
    }

    static void defineDreamMaker(ForgeConfigSpec.Builder builder) {
        builder.comment("造梦者").push("dream_maker");
        staffDamage = builder.comment("攻击力").defineInRange("attackDamage", 10.0, 1.0, 2048.0);
        staffSpeed = builder.comment("攻击速度").defineInRange("attackSpeed", 1.0, 0.01, 1024.0);
        staffReach = builder.comment("实体范围").defineInRange("entityReach", 4.0, 3.0, 64.0);
        staffDurability = builder.comment("耐久度").defineInRange("durability", 1200, 1, Integer.MAX_VALUE);
        staffCastCooldown = builder.comment("右键技能共享冷却（tick）").defineInRange("castCooldownTicks", 400, 0, Integer.MAX_VALUE);
        curtainPullMultiplier = builder.comment("帷幕终景的牵引伤害倍率").defineInRange("curtainPullDamageMultiplier", 1.0, 0.0, 1024.0);
        curtainExplosionMultiplier = builder.comment("帷幕终景的爆炸伤害倍率").defineInRange("curtainExplosionDamageMultiplier", 4.0, 0.0, 1024.0);
        staffClawMultiplier = builder.comment("长手追击的攻击力倍率").defineInRange("skillDamageMultiplier", 1.0, 0.0, 1024.0);
        staffClawCooldown = builder.comment("长手追击的触发冷却（tick）").defineInRange("skillCooldownTicks", 50, 0, Integer.MAX_VALUE);
        builder.comment("泡沫蜜饵EX").push("bubbles_and_baits");
        bubblePullDuration = builder.comment("牵引时长（tick）").defineInRange("pull_duration", DimensionalTide.DEFAULT_CHARGE_TICKS,
                DimensionalTide.MIN_CHARGE_TICKS, Integer.MAX_VALUE - 7);
        bubbleTotalDamage = builder.comment("总伤害倍率").defineInRange("total_damage", 5.0, 0.0, 1024.0);
        builder.pop(2);
    }

    private static Staff serverStaff() {
        return new Staff(ItemConfig.value(staffDamage), ItemConfig.value(staffSpeed),
                ItemConfig.value(staffReach), ItemConfig.value(staffDurability));
    }

    public static double curtainPullMultiplier() { return ItemConfig.value(curtainPullMultiplier); }
    public static double curtainExplosionMultiplier() { return ItemConfig.value(curtainExplosionMultiplier); }
    public static double staffClawMultiplier() { return ItemConfig.value(staffClawMultiplier); }
    public static int staffClawCooldown() { return ItemConfig.value(staffClawCooldown); }
    public static int staffCastCooldown() { return ItemConfig.value(staffCastCooldown); }
    public static int bubblePullDuration() { return ItemConfig.value(bubblePullDuration); }
    public static double bubbleTotalDamage() { return ItemConfig.value(bubbleTotalDamage); }

    public static Staff dreamMaker() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.dreamMaker : serverStaff();
    }

    private static void defineMechaSet(ForgeConfigSpec.Builder builder, String key, String name,
                                       Map<Type, ArmorOptions> options, double toughness, int durability, double resistance,
                                       SkillDefaults defaults) {
        builder.comment(name + "防具").push(key);
        for (Type type : Type.values()) {
            String sectionName = switch (type) {
                case HELMET -> "头甲";
                case CHESTPLATE -> "胸甲";
                case LEGGINGS -> "腿甲";
                case BOOTS -> "足甲";
            };
            int defense = switch (type) { case CHESTPLATE -> 10; case LEGGINGS -> 8; default -> 6; };
            builder.comment(name + sectionName).push(type.getName());
            options.put(type, ArmorOptions.define(builder, type, defense, toughness, durability, resistance, defaults));
            builder.pop();
        }
        builder.pop();
    }

    private static Weapon serverWeapon() {
        return new Weapon(ItemConfig.value(damage), ItemConfig.value(speed), ItemConfig.value(reach), ItemConfig.value(durability),
                ItemConfig.value(skillDamageMultiplier), ItemConfig.value(skillCooldownTicks));
    }

    private static Lance serverLance() {
        return new Lance(ItemConfig.value(lanceDamage), ItemConfig.value(lanceSpeed), ItemConfig.value(lanceReach),
                ItemConfig.value(lanceDurability), ItemConfig.value(lanceSkillDamageMultiplier),
                ItemConfig.value(lanceSkillCooldownTicks), ItemConfig.value(blackHoleRadius));
    }

    public static Lance lance() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.lance : serverLance();
    }

    public static Polearm netheriteHalberd() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.netheriteHalberd : netheriteHalberd.read();
    }

    public static Polearm netheriteSpear() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.netheriteSpear : netheriteSpear.read();
    }

    public static Polearm netheriteStaff() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.netheriteStaff : netheriteStaff.read();
    }

    public static Polearm gravityStaff() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.gravityStaff : gravityStaff.read();
    }

    public static Armor armor(Type type) {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.pieces.get(type) : PIECES.get(type).read();
    }

    public static Armor exostriderArmor(Type type) {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.exostrider.get(type) : EXOSTRIDER.get(type).read();
    }

    public static Weapon weapon() {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.weapon : serverWeapon();
    }

    public static Armor threnodianArmor(Type type) {
        var snapshot = client;
        return snapshot != null && EffectiveSide.get().isClient() ? snapshot.threnodian.get(type) : THRENODIAN.get(type).read();
    }

    public static void receive(Snapshot values) { client = values; }

    @SubscribeEvent public static void sync(OnDatapackSyncEvent event) {
        Map<Type, Armor> pieces = new EnumMap<>(Type.class);
        Map<Type, Armor> exostrider = new EnumMap<>(Type.class);
        Map<Type, Armor> threnodian = new EnumMap<>(Type.class);
        for (Type type : Type.values()) {
            pieces.put(type, PIECES.get(type).read());
            exostrider.put(type, EXOSTRIDER.get(type).read());
            threnodian.put(type, THRENODIAN.get(type).read());
        }
        var message = new StarsteelSettingsMessage(new Snapshot(pieces, exostrider, threnodian,
                serverWeapon(), serverLance(), serverStaff(), netheriteHalberd.read(), netheriteSpear.read(),
                netheriteStaff.read(), gravityStaff.read()));
        if (event.getPlayer() == null) StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.ALL.noArg(), message);
        else StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(event::getPlayer), message);
    }

    @Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
    public static final class ClientEvents {
        @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { client = null; }
    }

    private StarsteelSettings() {}
}
