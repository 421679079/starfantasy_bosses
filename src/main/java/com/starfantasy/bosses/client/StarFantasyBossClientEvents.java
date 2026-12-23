package com.starfantasy.bosses.client;

import com.starfantasy.library.vfx.client.blackhole.BlackHoleRenderer;
import com.starfantasy.bosses.client.yaya.YayaRenderer;
import com.starfantasy.bosses.client.yaya.YayaFishingHookRenderer;
import com.starfantasy.bosses.client.yaya.YayaScreen;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.entity.yaya.YayaMenuType;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.outworld.client.MoonRiftRenderer;
import com.starfantasy.bosses.client.corruptedhero.CorruptedHeroRageImpactRenderer;
import com.starfantasy.bosses.client.corruptedhero.CorruptedHeroRenderer;
import com.starfantasy.bosses.client.ruingrader.RuinGraderRenderer;
import com.starfantasy.bosses.client.corruptedhero.CorruptedKingAltarRenderer;
import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import com.starfantasy.bosses.client.corruptedhero.CorruptedHeroSk4EchoRenderer;
import com.starfantasy.bosses.client.denia.DeniaIllusionRenderer;
import com.starfantasy.bosses.client.denia.DeniaInstantTeleportParticle;
import com.starfantasy.library.vfx.client.WhiteRingParticle;
import com.starfantasy.library.vfx.client.WhiteRingParticle.Ring;
import com.starfantasy.bosses.client.denia.DeniaFinalArtLongHandRenderer;
import com.starfantasy.bosses.client.denia.DeniaArcBladeRenderer;
import com.starfantasy.bosses.client.denia.DeniaBlackHoleRenderer;
import com.starfantasy.bosses.client.denia.DeniaEnergyWallRenderer;
import com.starfantasy.bosses.client.denia.DeniaLaserNetRenderer;
import com.starfantasy.bosses.client.denia.DeniaLaserRenderer;
import com.starfantasy.bosses.client.denia.DeniaMiniBlackHoleProjectileRenderer;
import com.starfantasy.bosses.client.denia.DeniaRenderer;
import com.starfantasy.bosses.client.denia.DeniaSpaceRiftRenderer;
import com.starfantasy.bosses.client.denia.DeniaGoldenScaleRenderer;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.vfx.client.finalcurtain.FinalCurtainRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StarFantasyBossClientEvents {
    private StarFantasyBossClientEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(StarFantasyBossBlockRegistry.ANTITOWER_LANTERN.get(), RenderType.cutout());
            MenuScreens.register(YayaMenuType.MENU.get(), YayaScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerFishingModels(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> {
            var cast = new ResourceLocation("cast");
            for (var item : ForgeRegistries.ITEMS) {
                if (!item.getDefaultInstance().canPerformAction(ToolActions.FISHING_ROD_CAST)) continue;
                var original = ItemProperties.getProperty(item, cast);
                if (original == null) continue;
                ItemProperties.register(item, cast, (stack, level, holder, seed) ->
                        holder instanceof YayaEntity yaya && yaya.fishingPhase() != 0 && stack == yaya.getMainHandItem()
                                ? 1F : original.call(stack, level, holder, seed));
            }
        });
    }

    @SubscribeEvent
    public static void registerParticles(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.THREE_REALMS_EXPLOSION.get(),
                com.starfantasy.bosses.client.voidworm.ThreeRealmsExplosionParticle.Provider::new);
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.VOID_WORM_ROAR.get(),
                com.starfantasy.bosses.client.voidworm.VoidWormRoarParticle.Provider::new);
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.VOID_WORM_CHARGE_TRAIL.get(),
                com.starfantasy.bosses.client.voidworm.VoidWormRoarParticle.TrailProvider::new);
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.DENIA_INSTANT_TELEPORT.get(),
                DeniaInstantTeleportParticle.Provider::new);
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.WHITE_RING.get(),
                sprites -> WhiteRingParticle.horizontalSequence(sprites,
                        new Ring(.59375, 1.275), new Ring(1.0625, 1.02), new Ring(1.625, .765)));
        event.registerSpriteSet(com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.SPEAR_DASH_RING.get(),
                sprites -> WhiteRingParticle.horizontalSequence(sprites, new Ring(0, 1.02)));
    }

    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer)
                playerRenderer.addLayer(new com.starfantasy.bosses.client.halo.ThreeRealmsHaloLayer(playerRenderer));
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.STRUCTURE_EYE.get(),
                context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 2.0F, true));
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.THRENODIAN_BLACK_HOLE.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.THROWN_THRENODIAN_LANCE.get(), ThrownThrenodianLanceRenderer::new);
        event.registerBlockEntityRenderer(StarFantasyBossBlockEntityRegistry.VOID_RESPAWN_ANCHOR.get(), VoidRespawnAnchorRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.CREATION_HALO_ITEM.get(), net.minecraft.client.renderer.entity.ItemEntityRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WEB.get(),com.starfantasy.bosses.client.voidworm.VoidWormWebRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WEB_ANCHOR.get(),InvisibleEntityRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WEB_BOUNDARY.get(),com.starfantasy.bosses.client.voidworm.VoidWormWebBoundaryRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM.get(), com.starfantasy.bosses.client.voidworm.VoidWormRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.ALEPH_ONE_LOOT_DISPLAY.get(), com.starfantasy.bosses.client.voidworm.AlephOneLootDisplayRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.THREE_REALMS_ATTACK.get(), com.starfantasy.bosses.client.voidworm.ThreeRealmsAttackRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.THREE_REALMS_ARROW.get(), com.starfantasy.bosses.client.voidworm.ThreeRealmsArrowRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.THREE_REALMS_EXOSTRIDER.get(), com.starfantasy.bosses.client.voidworm.ThreeRealmsExostriderRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DISTANT_IDEAL_CITY_SHIELD.get(), com.starfantasy.bosses.client.voidworm.DistantIdealCityShieldRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.IDEAL_CITY_NECKLACE_ITEM.get(), net.minecraft.client.renderer.entity.ItemEntityRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_BODY.get(), com.starfantasy.bosses.client.voidworm.VoidWormRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_TAIL.get(), com.starfantasy.bosses.client.voidworm.VoidWormRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_RITUAL.get(), com.starfantasy.bosses.client.voidworm.VoidWormRitualRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.ALEPH1.get(), com.starfantasy.bosses.client.voidworm.VoidWormEffectRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_EXECUTION.get(),com.starfantasy.bosses.client.voidworm.VoidWormExecutionRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORMHOLE.get(), com.starfantasy.bosses.client.voidworm.VoidWormEffectRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_DEATH_BURST.get(), com.starfantasy.bosses.client.voidworm.VoidWormEffectRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_CORE_LASER.get(), com.starfantasy.bosses.client.voidworm.VoidWormCoreLaserRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STRIKE.get(), com.starfantasy.bosses.client.voidworm.VoidWormCoreStrikeRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_FINAL_ATTACK.get(), com.starfantasy.bosses.client.voidworm.VoidWormFinalAttackRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_FINAL_CORE.get(), com.starfantasy.bosses.client.voidworm.VoidWormFinalCoreRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STAR_WAVE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STAR_ARROW.get(), com.starfantasy.bosses.client.voidworm.VoidWormCoreStarArrowRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_DIVE_WAVE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(), com.starfantasy.bosses.client.voidworm.VoidWormBarrageRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WORMHOLE_ARROW.get(), com.starfantasy.bosses.client.voidworm.VoidWormWormholeArrowRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WORMHOLE_SWORD.get(), com.starfantasy.bosses.client.voidworm.VoidWormWormholeSwordRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_CHARGE_LINK.get(), com.starfantasy.bosses.client.voidworm.VoidWormChargeLinkRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_WHITE_HOLE.get(), com.starfantasy.bosses.client.voidworm.VoidWormWhiteHoleRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.VOID_WORM_ELECTROMAGNETIC_BLAST.get(), com.starfantasy.bosses.client.voidworm.VoidWormElectromagneticBlastRenderer::new);
        event.registerBlockEntityRenderer(StarFantasyBossBlockEntityRegistry.CORRUPTED_KING_ALTAR.get(),
                CorruptedKingAltarRenderer::new);
        event.registerBlockEntityRenderer(StarFantasyBossBlockEntityRegistry.EXOSTRIDER_FIGURE.get(),
                com.starfantasy.bosses.client.figure.ExostriderFigureRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.MOON_RIFT.get(), MoonRiftRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.GRAVITY_FIELD.get(), com.starfantasy.bosses.client.gravity.GravityFieldRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.CORRUPTED_HERO.get(), CorruptedHeroRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.RUIN_GRADER.get(), RuinGraderRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.YAYA.get(), YayaRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.YAYA_FISHING_HOOK.get(), YayaFishingHookRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA.get(), DeniaRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_DEVOUR.get(), com.starfantasy.bosses.client.voidworm.DeniaDevourRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_SLAM_ECHO.get(),
                com.starfantasy.bosses.client.denia.DeniaSlamEchoRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_ILLUSION.get(), DeniaIllusionRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_LASER.get(), DeniaLaserRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_LASER_NET.get(), DeniaLaserNetRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(),
                DeniaBlackHoleRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_ENERGY_WALL.get(),
                DeniaEnergyWallRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_SPACE_RIFT.get(),
                DeniaSpaceRiftRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_MINI_BLACK_HOLE_PROJECTILE.get(),
                DeniaMiniBlackHoleProjectileRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_ARC_BLADE.get(),
                DeniaArcBladeRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_TRACKING_WARNING_ANCHOR.get(),
                InvisibleEntityRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_GOLDEN_SCALE.get(),
                DeniaGoldenScaleRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_FINAL_ART.get(),
                context -> new FinalCurtainRenderer<>(context));
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_FINAL_ART_CORE.get(),
                InvisibleEntityRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.DENIA_FINAL_ART_LONG_HAND.get(),
                DeniaFinalArtLongHandRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.STARSTEEL_CAST.get(),
                com.starfantasy.bosses.client.corruptedhero.StarsteelCastRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.CORRUPTED_HERO_SK4_ECHO.get(),
                CorruptedHeroSk4EchoRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.CORRUPTED_HERO_RAGE_IMPACT.get(),
                CorruptedHeroRageImpactRenderer::new);
        event.registerEntityRenderer(StarFantasyBossEntityRegistry.GRAB_ANCHOR.get(), InvisibleEntityRenderer::new);
    }
}
