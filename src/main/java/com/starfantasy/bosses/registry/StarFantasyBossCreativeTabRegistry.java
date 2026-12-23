package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StarFantasyBossCreativeTabRegistry {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StarFantasyBossesMod.MODID);

    public static final RegistryObject<CreativeModeTab> STAR_FANTASY_BOSSES = CREATIVE_MODE_TABS.register(
            "starfantasy_bosses",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.starfantasy_bosses"))
                    .icon(() -> new ItemStack(StarFantasyBossItemRegistry.BONE_CHALICE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(StarFantasyBossItemRegistry.CORRUPTED_HERO_EYE.get());
                        output.accept(StarFantasyBossItemRegistry.BONE_CHALICE.get());
                        output.accept(StarFantasyBossItemRegistry.GRAVITY_STAFF.get());
                        output.accept(StarFantasyBossItemRegistry.DENIA_EYE.get());
                        output.accept(StarFantasyBossItemRegistry.RUIN_GRADER_EYE.get());
                        output.accept(StarFantasyBossItemRegistry.QUESTIONING_US.get());
                        output.accept(StarFantasyBossItemRegistry.VOID_RESPAWN_ANCHOR.get());
                        output.accept(StarFantasyBossItemRegistry.DENIA_DOLL.get());
                        output.accept(StarFantasyBossItemRegistry.EXOSTRIDER_FIGURE.get());
                        output.accept(StarFantasyBossItemRegistry.FLYING_CHARM.get());
                        output.accept(StarFantasyBossItemRegistry.FLEURDELYS_SWORD.get());
                        output.accept(StarFantasyBossItemRegistry.NETHER_STAR_SWORD.get());
                        output.accept(StarFantasyBossItemRegistry.NETHERITE_HALBERD.get());
                        output.accept(StarFantasyBossItemRegistry.NETHERITE_SPEAR.get());
                        output.accept(StarFantasyBossItemRegistry.NETHERITE_STAFF.get());
                        output.accept(StarFantasyBossItemRegistry.THREE_MOONS_KEY.get());
                        output.accept(StarFantasyBossItemRegistry.FRAGILE_DREAM_CITY_NECKLACE.get());
                        output.accept(StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get());
                        output.accept(StarFantasyBossItemRegistry.RED_MOON_FRAGMENT.get());
                        output.accept(StarFantasyBossItemRegistry.MILK_TEA.get());
                        output.accept(StarFantasyBossItemRegistry.BLUE_MOON_FRAGMENT.get());
                        output.accept(StarFantasyBossItemRegistry.YELLOW_MOON_FRAGMENT.get());
                        output.accept(StarFantasyBossItemRegistry.VOID_MATTER_FRAGMENT.get());
                        output.accept(StarFantasyBossItemRegistry.GAME_CARTRIDGE.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_INGOT.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_INGOT.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_UPGRADE_TEMPLATE.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_HALBERD.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_HELMET.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_CHESTPLATE.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_LEGGINGS.get());
                        output.accept(StarFantasyBossItemRegistry.STARSTEEL_BOOTS.get());
                        output.accept(StarFantasyBossItemRegistry.EXOSTRIDER_HELMET.get());
                        output.accept(StarFantasyBossItemRegistry.EXOSTRIDER_CHESTPLATE.get());
                        output.accept(StarFantasyBossItemRegistry.EXOSTRIDER_LEGGINGS.get());
                        output.accept(StarFantasyBossItemRegistry.EXOSTRIDER_BOOTS.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_LANCE.get());
                        output.accept(StarFantasyBossItemRegistry.DREAM_MAKER.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_HELMET.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_CHESTPLATE.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_LEGGINGS.get());
                        output.accept(StarFantasyBossItemRegistry.THRENODIAN_BOOTS.get());
                        output.accept(StarFantasyBossItemRegistry.CORRUPTED_KING_ALTAR.get());
                        output.accept(StarFantasyBossItemRegistry.RUIN_GRADER_ALTAR.get());
                        output.accept(StarFantasyBossItemRegistry.CHAOS_FURNACE_CORE.get());
                        output.accept(StarFantasyBossItemRegistry.PERPETUAL_MECHANISM.get());
                        output.accept(StarFantasyBossItemRegistry.ANTITOWER_LANTERN.get());
                        output.accept(StarFantasyBossItemRegistry.ANTITOWER_PASSAGE.get());
                        output.accept(StarFantasyBossItemRegistry.ILLUSORY_BIRTH_ALTAR.get());
                        output.accept(StarFantasyBossItemRegistry.CORRUPTED_HERO_ARENA_FLOOR.get());
                        output.accept(MirrorBossItemRegistry.POWER_CHAIR.get());
                        output.accept(MirrorBossItemRegistry.KAMIYO_EYE.get());
                        output.accept(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get());
                    })
                    .build()
    );

    @SubscribeEvent
    public static void addFoods(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FOOD_AND_DRINKS)) {
            event.accept(StarFantasyBossItemRegistry.RED_MOON_FRAGMENT.get());
            event.accept(StarFantasyBossItemRegistry.MILK_TEA.get());
            event.accept(StarFantasyBossItemRegistry.BLUE_MOON_FRAGMENT.get());
            event.accept(StarFantasyBossItemRegistry.YELLOW_MOON_FRAGMENT.get());
        }
    }

    private StarFantasyBossCreativeTabRegistry() {
    }
}
