package com.starfantasy.mirrorboss.registry;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossWorldWillEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossBlackHoleRiftEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossComboSwordFormationEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossFallingBlockEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossJudgementCutEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossOrbitalCannonEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossPhantomSwordEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossShockwaveRingEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashVisualEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossStarArrowEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossTelegraphEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MirrorBossEntityRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, StarFantasyMirrorBossMod.MODID);

    public static final RegistryObject<EntityType<MirrorBossEntity>> MIRROR_BOSS = ENTITY_TYPES.register(
            "mirror_boss",
            () -> EntityType.Builder.of(MirrorBossEntity::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(64)
                    .updateInterval(3)
                    .build("mirror_boss")
    );

    public static final RegistryObject<EntityType<MirrorBossFutureShadowEntity>> FUTURE_SHADOW = ENTITY_TYPES.register(
            "future_shadow",
            () -> EntityType.Builder.<MirrorBossFutureShadowEntity>of(MirrorBossFutureShadowEntity::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("future_shadow")
    );

    public static final RegistryObject<EntityType<MirrorBossWorldWillEntity>> WORLD_WILL = ENTITY_TYPES.register(
            "world_will",
            () -> EntityType.Builder.of(MirrorBossWorldWillEntity::new, MobCategory.MONSTER)
                    .sized(1.5F, 1.5F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("world_will")
    );

    public static final RegistryObject<EntityType<MirrorBossTelegraphEntity>> TELEGRAPH = ENTITY_TYPES.register(
            "telegraph",
            () -> EntityType.Builder.<MirrorBossTelegraphEntity>of(MirrorBossTelegraphEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("telegraph")
    );

    public static final RegistryObject<EntityType<MirrorBossShockwaveRingEntity>> SHOCKWAVE_RING = ENTITY_TYPES.register(
            "shockwave_ring",
            () -> EntityType.Builder.<MirrorBossShockwaveRingEntity>of(MirrorBossShockwaveRingEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.1F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("shockwave_ring")
    );

    public static final RegistryObject<EntityType<MirrorBossFallingBlockEntity>> VISUAL_FALLING_BLOCK = ENTITY_TYPES.register(
            "visual_falling_block",
            () -> EntityType.Builder.<MirrorBossFallingBlockEntity>of(MirrorBossFallingBlockEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("visual_falling_block")
    );

    public static final RegistryObject<EntityType<MirrorBossJudgementCutEntity>> JUDGEMENT_CUT_VISUAL = ENTITY_TYPES.register(
            "judgement_cut_visual",
            () -> EntityType.Builder.<MirrorBossJudgementCutEntity>of(MirrorBossJudgementCutEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build("judgement_cut_visual")
    );

    public static final RegistryObject<EntityType<MirrorBossSlashVisualEntity>> SLASH_VISUAL = ENTITY_TYPES.register(
            "slash_visual",
            () -> EntityType.Builder.<MirrorBossSlashVisualEntity>of(MirrorBossSlashVisualEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(12)
                    .updateInterval(Integer.MAX_VALUE)
                    .setShouldReceiveVelocityUpdates(false)
                    .noSave()
                    .build("slash_visual")
    );

    public static final RegistryObject<EntityType<MirrorBossSlashDriveEntity>> SLASH_DRIVE = ENTITY_TYPES.register(
            "slash_drive",
            () -> EntityType.Builder.<MirrorBossSlashDriveEntity>of(MirrorBossSlashDriveEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build("slash_drive")
    );

    public static final RegistryObject<EntityType<MirrorBossStarArrowEntity>> STAR_ARROW = ENTITY_TYPES.register(
            "star_arrow",
            () -> EntityType.Builder.<MirrorBossStarArrowEntity>of(MirrorBossStarArrowEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("star_arrow")
    );

    public static final RegistryObject<EntityType<MirrorBossPhantomSwordEntity>> PHANTOM_SWORD = ENTITY_TYPES.register(
            "phantom_sword",
            () -> EntityType.Builder.<MirrorBossPhantomSwordEntity>of(MirrorBossPhantomSwordEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("phantom_sword")
    );

    public static final RegistryObject<EntityType<MirrorBossComboSwordFormationEntity>> COMBO_SWORD_FORMATION =
            ENTITY_TYPES.register(
                    "combo_sword_formation",
                    () -> EntityType.Builder.<MirrorBossComboSwordFormationEntity>of(
                                    MirrorBossComboSwordFormationEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(160)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("combo_sword_formation")
            );

    public static final RegistryObject<EntityType<MirrorBossOrbitalCannonEntity>> ORBITAL_CANNON =
            ENTITY_TYPES.register(
                    "orbital_cannon",
                    () -> EntityType.Builder.<MirrorBossOrbitalCannonEntity>of(
                                    MirrorBossOrbitalCannonEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("orbital_cannon")
            );

    public static final RegistryObject<EntityType<MirrorBossBlackHoleRiftEntity>> BLACK_HOLE_RIFT =
            ENTITY_TYPES.register(
                    "black_hole_rift",
                    () -> EntityType.Builder.<MirrorBossBlackHoleRiftEntity>of(
                                    MirrorBossBlackHoleRiftEntity::new,
                                    MobCategory.MISC
                            )
                            .sized(8.0F, 8.0F)
                            .clientTrackingRange(128)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
                            .build("black_hole_rift")
            );

    private MirrorBossEntityRegistry() {
    }
}
