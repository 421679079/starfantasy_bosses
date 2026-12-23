package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.item.StructureEyeItem;
import net.minecraft.world.level.Level;
import com.starfantasy.bosses.item.MilkTeaItem;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.item.BoneChaliceItem;
import com.starfantasy.bosses.item.PerpetualMechanismItem;
import com.starfantasy.bosses.item.DeniaDollItem;
import com.starfantasy.bosses.item.QuestioningUsItem;
import com.starfantasy.bosses.item.ThreeMoonsKeyItem;
import com.starfantasy.bosses.item.MoonFragmentItem;
import com.starfantasy.bosses.item.ExostriderArmorItem;
import com.starfantasy.bosses.item.ThrenodianArmorItem;
import com.starfantasy.bosses.item.ExostriderFigureItem;
import com.starfantasy.bosses.item.BossItemNames;
import com.starfantasy.bosses.item.StarsteelArmorItem;
import com.starfantasy.bosses.item.StarsteelHalberdItem;
import com.starfantasy.bosses.item.NetheritePolearmItem;
import com.starfantasy.bosses.item.ThrenodianLanceItem;
import com.starfantasy.bosses.item.DreamMakerItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossItemRegistry {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, StarFantasyBossesMod.MODID);

    public static final RegistryObject<Item> STARSTEEL_INGOT = ITEMS.register("starsteel_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> THRENODIAN_INGOT = ITEMS.register("threnodian_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STARSTEEL_UPGRADE_TEMPLATE = ITEMS.register("starsteel_upgrade_smithing_template",
            com.starfantasy.bosses.item.StarsteelUpgradeTemplate::new);
    public static final RegistryObject<Item> NETHERITE_HALBERD = ITEMS.register("netherite_halberd", () -> new NetheritePolearmItem(StarsteelSettings::netheriteHalberd));
    public static final RegistryObject<Item> NETHERITE_SPEAR = ITEMS.register("netherite_spear", () -> new NetheritePolearmItem(StarsteelSettings::netheriteSpear));
    public static final RegistryObject<Item> NETHERITE_STAFF = ITEMS.register("netherite_staff",
            () -> new NetheritePolearmItem(StarsteelSettings::netheriteStaff, "weapon/netherite_staff"));
    public static final RegistryObject<Item> STARSTEEL_HALBERD = ITEMS.register("starsteel_halberd", StarsteelHalberdItem::new);
    public static final RegistryObject<Item> STARSTEEL_HELMET = ITEMS.register("starsteel_helmet",
            () -> new StarsteelArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> STARSTEEL_CHESTPLATE = ITEMS.register("starsteel_chestplate",
            () -> new StarsteelArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> STARSTEEL_LEGGINGS = ITEMS.register("starsteel_leggings",
            () -> new StarsteelArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> STARSTEEL_BOOTS = ITEMS.register("starsteel_boots",
            () -> new StarsteelArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> EXOSTRIDER_HELMET = ITEMS.register("exostrider_helmet",
            () -> new ExostriderArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> EXOSTRIDER_CHESTPLATE = ITEMS.register("exostrider_chestplate",
            () -> new ExostriderArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> EXOSTRIDER_LEGGINGS = ITEMS.register("exostrider_leggings",
            () -> new ExostriderArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> EXOSTRIDER_BOOTS = ITEMS.register("exostrider_boots",
            () -> new ExostriderArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> THRENODIAN_LANCE = ITEMS.register("threnodian_lance", ThrenodianLanceItem::new);
    public static final RegistryObject<Item> DREAM_MAKER = ITEMS.register("dream_maker", DreamMakerItem::new);
    public static final RegistryObject<Item> THRENODIAN_HELMET = ITEMS.register("threnodian_helmet",
            () -> new ThrenodianArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> THRENODIAN_CHESTPLATE = ITEMS.register("threnodian_chestplate",
            () -> new ThrenodianArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> THRENODIAN_LEGGINGS = ITEMS.register("threnodian_leggings",
            () -> new ThrenodianArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> THRENODIAN_BOOTS = ITEMS.register("threnodian_boots",
            () -> new ThrenodianArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> MILK_TEA = ITEMS.register("milk_tea", MilkTeaItem::new);

    public static final RegistryObject<Item> FLEURDELYS_SWORD = ITEMS.register("fleurdelys_sword",
            com.starfantasy.bosses.item.FleurdelysSwordItem::new);
    public static final RegistryObject<Item> NETHER_STAR_SWORD = ITEMS.register("nether_star_sword",
            com.starfantasy.bosses.item.NetherStarSwordItem::new);

    public static final RegistryObject<Item> FLYING_CHARM = ITEMS.register("flying_charm",
            () -> new com.starfantasy.bosses.item.FlyingCharmItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> EXOSTRIDER_FIGURE = ITEMS.register("exostrider_figure",
            () -> new ExostriderFigureItem(StarFantasyBossBlockRegistry.EXOSTRIDER_FIGURE.get(),
                    new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant()));

    public static final RegistryObject<Item> RED_MOON_FRAGMENT = ITEMS.register("red_moon_fragment",
            () -> new MoonFragmentItem(new Item.Properties().rarity(Rarity.RARE), StarFantasyBossMobEffectRegistry.RED_MOON_WITNESS,
                    BossItemNames.RED, BossItemNames.ORANGE));
    public static final RegistryObject<Item> BLUE_MOON_FRAGMENT = ITEMS.register("blue_moon_fragment",
            () -> new MoonFragmentItem(new Item.Properties().rarity(Rarity.RARE), StarFantasyBossMobEffectRegistry.BLUE_MOON_BLESSING,
                    BossItemNames.BLUE, BossItemNames.CYAN));
    public static final RegistryObject<Item> YELLOW_MOON_FRAGMENT = ITEMS.register("yellow_moon_fragment",
            () -> new MoonFragmentItem(new Item.Properties().rarity(Rarity.RARE), StarFantasyBossMobEffectRegistry.YELLOW_MOON_GUARD,
                    BossItemNames.YELLOW, BossItemNames.WHITE));
    public static final RegistryObject<Item> GAME_CARTRIDGE = ITEMS.register("game_cartridge",
            () -> new com.starfantasy.bosses.item.GameCartridgeItem(new Item.Properties()));

    public static final RegistryObject<Item> THREE_MOONS_KEY = ITEMS.register(
            "three_moons_key", () -> new ThreeMoonsKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> DISTANT_IDEAL_CITY_NECKLACE = ITEMS.register(
            "distant_ideal_city_necklace", () -> new com.starfantasy.bosses.item.DistantIdealCityNecklaceItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> FRAGILE_DREAM_CITY_NECKLACE = ITEMS.register(
            "fragile_dream_city_necklace", () -> new com.starfantasy.bosses.item.FragileDreamCityNecklaceItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GRAVITY_STAFF = ITEMS.register("gravity_staff",
            () -> new com.starfantasy.bosses.item.GravityStaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VOID_MATTER_FRAGMENT = ITEMS.register("void_matter_fragment",
            () -> new com.starfantasy.bosses.item.VoidMatterFragmentItem(new Item.Properties()));

    public static final RegistryObject<Item> RUIN_GRADER_ALTAR = ITEMS.register("ruin_grader_altar",
            () -> new BlockItem(StarFantasyBossBlockRegistry.RUIN_GRADER_ALTAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHAOS_FURNACE_CORE = ITEMS.register("chaos_furnace_core",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PERPETUAL_MECHANISM = ITEMS.register("perpetual_mechanism",
            () -> new PerpetualMechanismItem(new Item.Properties()));

    public static final RegistryObject<Item> CORRUPTED_KING_ALTAR = ITEMS.register(
            "corrupted_king_altar",
            () -> new BlockItem(StarFantasyBossBlockRegistry.CORRUPTED_KING_ALTAR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> ANTITOWER_LANTERN = ITEMS.register("antitower_lantern",
            () -> new BlockItem(StarFantasyBossBlockRegistry.ANTITOWER_LANTERN.get(), new Item.Properties()));

    public static final RegistryObject<Item> ANTITOWER_PASSAGE = ITEMS.register("antitower_passage",
            () -> new BlockItem(StarFantasyBossBlockRegistry.ANTITOWER_PASSAGE.get(), new Item.Properties()));

    public static final RegistryObject<Item> CORRUPTED_HERO_ARENA_FLOOR = ITEMS.register(
            "corrupted_hero_arena_floor",
            () -> new BlockItem(StarFantasyBossBlockRegistry.CORRUPTED_HERO_ARENA_FLOOR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> OUT_WORLD_SHIELD_GRID = ITEMS.register(
            "out_world_shield_grid",
            () -> new BlockItem(StarFantasyBossBlockRegistry.OUT_WORLD_SHIELD_GRID.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> CREATION_REALM_SHIELD = ITEMS.register(
            "creation_realm_shield",
            () -> new BlockItem(StarFantasyBossBlockRegistry.CREATION_REALM_SHIELD.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> ILLUSORY_BIRTH_ALTAR = ITEMS.register(
            "illusory_birth_altar",
            () -> new BlockItem(StarFantasyBossBlockRegistry.ILLUSORY_BIRTH_ALTAR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> CORRUPTED_HERO_EYE = ITEMS.register("corrupted_hero_eye",
            () -> new StructureEyeItem(StarFantasyBossEntityRegistry.CORRUPTED_HERO, Level.OVERWORLD));
    public static final RegistryObject<Item> DENIA_EYE = ITEMS.register("denia_eye",
            () -> new StructureEyeItem(StarFantasyBossEntityRegistry.DENIA, Level.END));

    public static final RegistryObject<Item> RUIN_GRADER_EYE = ITEMS.register("ruin_grader_eye",
            () -> new StructureEyeItem(StarFantasyBossEntityRegistry.RUIN_GRADER, Level.OVERWORLD));

    public static final RegistryObject<Item> BONE_CHALICE = ITEMS.register(
            "bone_chalice",
            () -> new BoneChaliceItem(new Item.Properties())
    );

    public static final RegistryObject<Item> DENIA_DOLL = ITEMS.register(
            "denia_doll",
            () -> new DeniaDollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public static final RegistryObject<Item> VOID_RESPAWN_ANCHOR = ITEMS.register("void_respawn_anchor",
            () -> new BlockItem(StarFantasyBossBlockRegistry.VOID_RESPAWN_ANCHOR.get(), new Item.Properties()));

    public static final RegistryObject<Item> QUESTIONING_US = ITEMS.register(
            "questioning_us",
            () -> new QuestioningUsItem(new Item.Properties())
    );

    public static final net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item> DIMENSION_MANAGER = ITEMS.register("dimension_manager",
            () -> new net.minecraft.world.item.BlockItem(StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get(), new net.minecraft.world.item.Item.Properties()));

    private StarFantasyBossItemRegistry() {
    }
}
