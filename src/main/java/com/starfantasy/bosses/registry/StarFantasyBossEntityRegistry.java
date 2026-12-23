package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.entity.yaya.YayaFishingHook;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.StructureEyeEntity;
import com.starfantasy.bosses.entity.ThrenodianBlackHoleEntity;
import com.starfantasy.bosses.entity.ThrownThrenodianLance;
import com.starfantasy.bosses.outworld.MoonRiftEntity;
import com.starfantasy.bosses.entity.control.BossGrabAnchorEntity;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroRageImpactEntity;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroSk4EchoEntity;
import com.starfantasy.bosses.entity.corruptedhero.StarsteelCastEntity;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.denia.DeniaSlamEchoEntity;
import com.starfantasy.bosses.entity.denia.DeniaGoldenScaleEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtCoreEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtLongHandEntity;
import com.starfantasy.bosses.entity.denia.DeniaArcBladeEntity;
import com.starfantasy.bosses.entity.denia.DeniaBlackHoleEntity;
import com.starfantasy.bosses.entity.denia.DeniaEnergyWallEntity;
import com.starfantasy.bosses.entity.denia.DeniaIllusionEntity;
import com.starfantasy.bosses.entity.denia.DeniaLaserEntity;
import com.starfantasy.bosses.entity.denia.DeniaLaserNetEntity;
import com.starfantasy.bosses.entity.denia.DeniaMiniBlackHoleProjectileEntity;
import com.starfantasy.bosses.entity.denia.DeniaSpaceRiftEntity;
import com.starfantasy.bosses.entity.denia.DeniaTrackingWarningAnchorEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossEntityRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, StarFantasyBossesMod.MODID);
    public static final RegistryObject<EntityType<StructureEyeEntity>> STRUCTURE_EYE =
            ENTITY_TYPES.register("structure_eye", () -> EntityType.Builder
                    .<StructureEyeEntity>of(StructureEyeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(Integer.MAX_VALUE)
                    .setShouldReceiveVelocityUpdates(false).noSave().noSummon().fireImmune()
                    .build(StarFantasyBossesMod.id("structure_eye").toString()));
    public static final RegistryObject<EntityType<ThrownThrenodianLance>> THROWN_THRENODIAN_LANCE =
            ENTITY_TYPES.register("thrown_threnodian_lance", () -> EntityType.Builder
                    .<ThrownThrenodianLance>of(ThrownThrenodianLance::new, MobCategory.MISC)
                    .sized(.25F, .25F).clientTrackingRange(12).updateInterval(1).noSave().noSummon().fireImmune()
                    .build(StarFantasyBossesMod.id("thrown_threnodian_lance").toString()));
    public static final RegistryObject<EntityType<ThrenodianBlackHoleEntity>> THRENODIAN_BLACK_HOLE =
            ENTITY_TYPES.register("threnodian_black_hole", () -> EntityType.Builder
                    .<ThrenodianBlackHoleEntity>of(ThrenodianBlackHoleEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(16).updateInterval(20).noSave().noSummon().fireImmune()
                    .build(StarFantasyBossesMod.id("threnodian_black_hole").toString()));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.fleurdelys.FleurdelysBladeEntity>> FLEURDELYS_BLADE = ENTITY_TYPES.register(
            "fleurdelys_blade", () -> EntityType.Builder.<com.starfantasy.bosses.entity.fleurdelys.FleurdelysBladeEntity>of(
                    com.starfantasy.bosses.entity.fleurdelys.FleurdelysBladeEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(192).updateInterval(20).noSave().noSummon().fireImmune()
                    .build(StarFantasyBossesMod.id("fleurdelys_blade").toString()));

    public static final RegistryObject<EntityType<YayaEntity>> YAYA = ENTITY_TYPES.register("yaya",
            () -> EntityType.Builder.of(YayaEntity::new, MobCategory.CREATURE).sized(.65F, 1.06F)
                    .clientTrackingRange(10).build("yaya"));
    public static final RegistryObject<EntityType<YayaFishingHook>> YAYA_FISHING_HOOK = ENTITY_TYPES.register(
            "yaya_fishing_hook", () -> EntityType.Builder.<YayaFishingHook>of(YayaFishingHook::new, MobCategory.MISC)
                    .sized(.2F, .2F).clientTrackingRange(6).updateInterval(2)
                    .noSave().noSummon().fireImmune().build("yaya_fishing_hook"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.gravity.GravityFieldEntity>> GRAVITY_FIELD = ENTITY_TYPES.register(
            "gravity_field", () -> EntityType.Builder.<com.starfantasy.bosses.gravity.GravityFieldEntity>of(
                    com.starfantasy.bosses.gravity.GravityFieldEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(32).updateInterval(2).noSave().noSummon().build("gravity_field"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.ThreeRealmsAttackEntity>> THREE_REALMS_ATTACK=ENTITY_TYPES.register(
            "three_realms_attack",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.ThreeRealmsAttackEntity>of(
                    com.starfantasy.bosses.entity.voidworm.ThreeRealmsAttackEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(512).updateInterval(20).noSave().noSummon().build("three_realms_attack"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.ThreeRealmsArrowEntity>> THREE_REALMS_ARROW=ENTITY_TYPES.register(
            "three_realms_arrow",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.ThreeRealmsArrowEntity>of(
                    com.starfantasy.bosses.entity.voidworm.ThreeRealmsArrowEntity::new,MobCategory.MISC)
                    .setCustomClientFactory(com.starfantasy.bosses.entity.voidworm.ThreeRealmsArrowEntity::new)
                    .sized(.1F,.1F).clientTrackingRange(512).updateInterval(20).noSave().noSummon().build("three_realms_arrow"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.ThreeRealmsExostriderEntity>> THREE_REALMS_EXOSTRIDER=ENTITY_TYPES.register(
            "three_realms_exostrider",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.ThreeRealmsExostriderEntity>of(
                    com.starfantasy.bosses.entity.voidworm.ThreeRealmsExostriderEntity::new,MobCategory.MISC)
                    .sized(1F,1F).clientTrackingRange(128).updateInterval(20).noSave().noSummon().build("three_realms_exostrider"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.DistantIdealCityShieldEntity>> DISTANT_IDEAL_CITY_SHIELD=ENTITY_TYPES.register(
            "distant_ideal_city_shield",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.DistantIdealCityShieldEntity>of(
                    com.starfantasy.bosses.entity.voidworm.DistantIdealCityShieldEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(16).updateInterval(20).noSave().noSummon().build("distant_ideal_city_shield"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.item.CreationHaloItemEntity>> CREATION_HALO_ITEM = ENTITY_TYPES.register(
            "creation_halo_item", () -> EntityType.Builder.<com.starfantasy.bosses.item.CreationHaloItemEntity>of(
                    com.starfantasy.bosses.item.CreationHaloItemEntity::new, MobCategory.MISC)
                    .sized(.25F, .25F).clientTrackingRange(6).updateInterval(20).fireImmune().build("creation_halo_item"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.item.IdealCityNecklaceItemEntity>> IDEAL_CITY_NECKLACE_ITEM=ENTITY_TYPES.register(
            "ideal_city_necklace_item",()->EntityType.Builder.<com.starfantasy.bosses.item.IdealCityNecklaceItemEntity>of(
                    com.starfantasy.bosses.item.IdealCityNecklaceItemEntity::new,MobCategory.MISC)
                    .sized(.25F,.25F).clientTrackingRange(6).updateInterval(20).build("ideal_city_necklace_item"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.AlephOneLootDisplayEntity>> ALEPH_ONE_LOOT_DISPLAY = ENTITY_TYPES.register(
            "aleph_one_loot_display", () -> EntityType.Builder.of(
                    com.starfantasy.bosses.entity.voidworm.AlephOneLootDisplayEntity::new, MobCategory.MONSTER)
                    .sized(5F, 5F).noSave().noSummon().build("aleph_one_loot_display"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEntity>> VOID_WORM = worm("void_worm", false);
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEntity>> VOID_WORM_BODY = worm("void_worm_body", true);
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEntity>> VOID_WORM_TAIL = worm("void_worm_tail", true);
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormRitualEntity>> VOID_WORM_RITUAL = ENTITY_TYPES.register(
            "void_worm_ritual", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormRitualEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormRitualEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_ritual"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity>> ALEPH1 = wormEffect("aleph1");
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormExecutionEntity>> VOID_WORM_EXECUTION=ENTITY_TYPES.register(
            "void_worm_execution",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormExecutionEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormExecutionEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("void_worm_execution"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity>> VOID_WORMHOLE = wormEffect("void_wormhole");
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity>> VOID_WORM_DEATH_BURST = wormEffect("void_worm_death_burst");
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaserEntity>> VOID_WORM_CORE_LASER = ENTITY_TYPES.register(
            "void_worm_core_laser", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaserEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaserEntity::new, MobCategory.MISC)
                    .sized(1, 1).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_core_laser"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStrikeEntity>> VOID_WORM_CORE_STRIKE = ENTITY_TYPES.register(
            "void_worm_core_strike", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStrikeEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormCoreStrikeEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_core_strike"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity>> VOID_WORM_FINAL_CORE = ENTITY_TYPES.register(
            "void_worm_final_core", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity::new, MobCategory.MISC)
                    .sized(8,8).clientTrackingRange(128).updateInterval(1).fireImmune().noSave().noSummon().build("void_worm_final_core"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarWaveEntity>> VOID_WORM_CORE_STAR_WAVE = ENTITY_TYPES.register(
            "void_worm_core_star_wave", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarWaveEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarWaveEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("void_worm_core_star_wave"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarArrowEntity>> VOID_WORM_CORE_STAR_ARROW = ENTITY_TYPES.register(
            "void_worm_core_star_arrow", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarArrowEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarArrowEntity::new, MobCategory.MISC)
                    .sized(.5F,.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("void_worm_core_star_arrow"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormFinalAttackEntity>> VOID_WORM_FINAL_ATTACK = ENTITY_TYPES.register(
            "void_worm_final_attack", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormFinalAttackEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormFinalAttackEntity::new, MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("void_worm_final_attack"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormBarrageEntity>> VOID_WORM_BARRAGE = ENTITY_TYPES.register(
            "void_worm_barrage", () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormBarrageEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormBarrageEntity::new, MobCategory.MISC)
                    .sized(.5F, .5F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_barrage"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleEntity>> VOID_WORM_WHITE_HOLE=ENTITY_TYPES.register(
            "void_worm_white_hole",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleEntity::new,MobCategory.MISC)
                    .sized(1,1).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_white_hole"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormElectromagneticBlastEntity>> VOID_WORM_ELECTROMAGNETIC_BLAST=ENTITY_TYPES.register(
            "void_worm_electromagnetic_blast",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormElectromagneticBlastEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormElectromagneticBlastEntity::new,MobCategory.MISC)
                    .sized(1,1).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_electromagnetic_blast"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity>> VOID_WORM_DIVE_WAVE=ENTITY_TYPES.register(
            "void_worm_dive_wave",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity::new,MobCategory.MISC)
                    .sized(1,.2F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_dive_wave"));

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWormholeArrowEntity>> VOID_WORM_WORMHOLE_ARROW=ENTITY_TYPES.register(
            "void_worm_wormhole_arrow",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWormholeArrowEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWormholeArrowEntity::new,MobCategory.MISC)
                    .sized(.5F,.5F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_wormhole_arrow"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormChargeLinkEntity>> VOID_WORM_CHARGE_LINK=ENTITY_TYPES.register(
            "void_worm_charge_link",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormChargeLinkEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormChargeLinkEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_charge_link"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWormholeSwordEntity>> VOID_WORM_WORMHOLE_SWORD=ENTITY_TYPES.register(
            "void_worm_wormhole_sword",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWormholeSwordEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWormholeSwordEntity::new,MobCategory.MISC)
                    .sized(1.5F,1.5F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_wormhole_sword"));

    private static RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEntity>> worm(String name, boolean part) {
        return ENTITY_TYPES.register(name, () -> {
            var builder = EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormEntity::new, MobCategory.MISC)
                    .sized((!part ? 52F : name.endsWith("tail") ? 45.2F : 54.8F) / 16F * com.starfantasy.bosses.entity.voidworm.VoidWormTuning.MODEL_SCALE,
                            (!part ? 46F : name.endsWith("tail") ? 22.457F : 25.5F) / 16F * com.starfantasy.bosses.entity.voidworm.VoidWormTuning.MODEL_SCALE)
                    .clientTrackingRange(32).updateInterval(1).fireImmune();
            if (part) builder.noSave().noSummon();
            return builder.build(name);
        });
    }
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWebBoundaryEntity>> VOID_WORM_WEB_BOUNDARY=ENTITY_TYPES.register(
            "void_worm_web_boundary",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWebBoundaryEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWebBoundaryEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_web_boundary"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWebEntity>> VOID_WORM_WEB=ENTITY_TYPES.register(
            "void_worm_web",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWebEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWebEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_web"));
    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormWebAnchorEntity>> VOID_WORM_WEB_ANCHOR=ENTITY_TYPES.register(
            "void_worm_web_anchor",()->EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormWebAnchorEntity>of(
                    com.starfantasy.bosses.entity.voidworm.VoidWormWebAnchorEntity::new,MobCategory.MISC)
                    .sized(.1F,.1F).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build("void_worm_web_anchor"));
    private static RegistryObject<EntityType<com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity>> wormEffect(String name) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.<com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity>of(
                com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity::new, MobCategory.MISC)
                .sized(1, 1).clientTrackingRange(32).updateInterval(1).noSave().noSummon().build(name));
    }

    public static final RegistryObject<EntityType<MoonRiftEntity>> MOON_RIFT = ENTITY_TYPES.register(
            "moon_rift", () -> EntityType.Builder.<MoonRiftEntity>of(MoonRiftEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(20).noSave().noSummon().build("moon_rift"));

    public static final RegistryObject<EntityType<CorruptedHeroEntity>> CORRUPTED_HERO = ENTITY_TYPES.register(
            "corrupted_hero",
            () -> EntityType.Builder.of(CorruptedHeroEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.6F)
                    .clientTrackingRange(12)
                    .updateInterval(3)
                    .build("corrupted_hero")
    );

    public static final RegistryObject<EntityType<RuinGraderEntity>> RUIN_GRADER = ENTITY_TYPES.register(
            "ruin_grader",
            () -> EntityType.Builder.of(RuinGraderEntity::new, MobCategory.MONSTER)
                    .sized(2.8F * RuinGraderEntity.SCALE, 5.25F * RuinGraderEntity.SCALE)
                    .clientTrackingRange(12)
                    .updateInterval(3)
                    .build("ruin_grader")
    );

    public static final RegistryObject<EntityType<DeniaEntity>> DENIA = ENTITY_TYPES.register(
            "denia",
            () -> EntityType.Builder.of(DeniaEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.0F)
                    .clientTrackingRange(12)
                    .updateInterval(3)
                    .build("denia")
    );

    public static final RegistryObject<EntityType<com.starfantasy.bosses.entity.denia.DeniaDevourEntity>> DENIA_DEVOUR = ENTITY_TYPES.register(
            "denia_devour", () -> EntityType.Builder.<com.starfantasy.bosses.entity.denia.DeniaDevourEntity>of(
                    com.starfantasy.bosses.entity.denia.DeniaDevourEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(128).updateInterval(20).noSummon().build("denia_devour"));

    public static final RegistryObject<EntityType<DeniaSlamEchoEntity>> DENIA_SLAM_ECHO = ENTITY_TYPES.register(
            "denia_slam_echo", () -> EntityType.Builder.<DeniaSlamEchoEntity>of(DeniaSlamEchoEntity::new, MobCategory.MISC)
                    .sized(.1F, .1F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("denia_slam_echo"));

    public static final RegistryObject<EntityType<DeniaIllusionEntity>> DENIA_ILLUSION = ENTITY_TYPES.register(
            "denia_illusion",
            () -> EntityType.Builder.of(DeniaIllusionEntity::new, MobCategory.MISC)
                    .sized(0.8F, 2.0F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_illusion")
    );

    public static final RegistryObject<EntityType<DeniaLaserEntity>> DENIA_LASER = ENTITY_TYPES.register(
            "denia_laser",
            () -> EntityType.Builder.<DeniaLaserEntity>of(DeniaLaserEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_laser")
    );

    public static final RegistryObject<EntityType<DeniaLaserNetEntity>> DENIA_LASER_NET = ENTITY_TYPES.register(
            "denia_laser_net",
            () -> EntityType.Builder.<DeniaLaserNetEntity>of(DeniaLaserNetEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_laser_net")
    );

    public static final RegistryObject<EntityType<DeniaBlackHoleEntity>> DENIA_BLACK_HOLE = ENTITY_TYPES.register(
            "denia_black_hole",
            () -> EntityType.Builder.<DeniaBlackHoleEntity>of(DeniaBlackHoleEntity::new, MobCategory.MISC)
                    .sized(4.0F, 4.0F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_black_hole")
    );

    public static final RegistryObject<EntityType<DeniaEnergyWallEntity>> DENIA_ENERGY_WALL = ENTITY_TYPES.register(
            "denia_energy_wall",
            () -> EntityType.Builder.<DeniaEnergyWallEntity>of(DeniaEnergyWallEntity::new, MobCategory.MISC)
                    .sized(DeniaEnergyWallEntity.WIDTH, DeniaEnergyWallEntity.HEIGHT)
                    .clientTrackingRange(256)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_energy_wall")
    );

    public static final RegistryObject<EntityType<DeniaSpaceRiftEntity>> DENIA_SPACE_RIFT = ENTITY_TYPES.register(
            "denia_space_rift",
            () -> EntityType.Builder.<DeniaSpaceRiftEntity>of(DeniaSpaceRiftEntity::new, MobCategory.MISC)
                    .sized(DeniaSpaceRiftEntity.TOTAL_WIDTH, DeniaSpaceRiftEntity.TOTAL_HEIGHT)
                    .clientTrackingRange(512)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_space_rift")
    );

    public static final RegistryObject<EntityType<DeniaMiniBlackHoleProjectileEntity>>
            DENIA_MINI_BLACK_HOLE_PROJECTILE = ENTITY_TYPES.register(
            "denia_mini_black_hole_projectile",
            () -> EntityType.Builder.<DeniaMiniBlackHoleProjectileEntity>of(
                            DeniaMiniBlackHoleProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_mini_black_hole_projectile")
    );

    public static final RegistryObject<EntityType<DeniaArcBladeEntity>> DENIA_ARC_BLADE = ENTITY_TYPES.register(
            "denia_arc_blade",
            () -> EntityType.Builder.<DeniaArcBladeEntity>of(DeniaArcBladeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_arc_blade")
    );

    public static final RegistryObject<EntityType<DeniaTrackingWarningAnchorEntity>> DENIA_TRACKING_WARNING_ANCHOR =
            ENTITY_TYPES.register(
                    "denia_tracking_warning_anchor",
                    () -> EntityType.Builder.<DeniaTrackingWarningAnchorEntity>of(
                                    DeniaTrackingWarningAnchorEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("denia_tracking_warning_anchor")
            );

    public static final RegistryObject<EntityType<DeniaGoldenScaleEntity>> DENIA_GOLDEN_SCALE = ENTITY_TYPES.register(
            "denia_golden_scale",
            () -> EntityType.Builder.<DeniaGoldenScaleEntity>of(DeniaGoldenScaleEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(512)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_golden_scale")
    );

    public static final RegistryObject<EntityType<DeniaFinalArtEntity>> DENIA_FINAL_ART = ENTITY_TYPES.register(
            "denia_final_art",
            () -> EntityType.Builder.<DeniaFinalArtEntity>of(DeniaFinalArtEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(512)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("denia_final_art")
    );

    public static final RegistryObject<EntityType<DeniaFinalArtCoreEntity>> DENIA_FINAL_ART_CORE =
            ENTITY_TYPES.register(
                    "denia_final_art_core",
                    () -> EntityType.Builder.of(DeniaFinalArtCoreEntity::new, MobCategory.MONSTER)
                            .sized(5.0F, 1.8F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("denia_final_art_core")
            );

    public static final RegistryObject<EntityType<DeniaFinalArtLongHandEntity>> DENIA_FINAL_ART_LONG_HAND =
            ENTITY_TYPES.register(
                    "denia_final_art_long_hand",
                    () -> EntityType.Builder.<DeniaFinalArtLongHandEntity>of(
                                    DeniaFinalArtLongHandEntity::new, MobCategory.MISC)
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("denia_final_art_long_hand")
            );

    public static final RegistryObject<EntityType<StarsteelCastEntity>> STARSTEEL_CAST = ENTITY_TYPES.register("starsteel_cast",
            () -> EntityType.Builder.of(StarsteelCastEntity::new, MobCategory.MISC).sized(1.2F, 3.6F)
                    .clientTrackingRange(64).updateInterval(1).noSave().noSummon().build("starsteel_cast"));

    public static final RegistryObject<EntityType<CorruptedHeroSk4EchoEntity>> CORRUPTED_HERO_SK4_ECHO =
            ENTITY_TYPES.register(
                    "corrupted_hero_sk4_echo",
                    () -> EntityType.Builder.of(CorruptedHeroSk4EchoEntity::new, MobCategory.MISC)
                            .sized(1.2F, 3.6F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSave()
                            .build("corrupted_hero_sk4_echo")
            );

    public static final RegistryObject<EntityType<CorruptedHeroRageImpactEntity>> CORRUPTED_HERO_RAGE_IMPACT =
            ENTITY_TYPES.register(
                    "corrupted_hero_rage_impact",
                    () -> EntityType.Builder.<CorruptedHeroRageImpactEntity>of(
                                    CorruptedHeroRageImpactEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(96)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("corrupted_hero_rage_impact")
            );

    public static final RegistryObject<EntityType<BossGrabAnchorEntity>> GRAB_ANCHOR = ENTITY_TYPES.register(
            "grab_anchor",
            () -> EntityType.Builder.<BossGrabAnchorEntity>of(BossGrabAnchorEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("grab_anchor")
    );

    private StarFantasyBossEntityRegistry() {
    }
}
