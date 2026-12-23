package com.starfantasy.mirrorboss.compat.slashblade;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.mirrorboss.combat.MirrorBossDamageSources;
import com.starfantasy.mirrorboss.animation.MirrorBladeMotion;
import com.starfantasy.mirrorboss.item.MirrorBladeItem;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossJudgementCutEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashVisualEntity;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.vfx.StarFantasyVfx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class SlashBladeCompat {
    private static final int DEFAULT_MIRROR_SLASH_COLOR = 21503;
    private static final double MIRROR_BOSS_MODEL_HEIGHT = 1.95D;
    private static final double MIRROR_SLASH_VISUAL_Y_FACTOR = 0.75D;
    private static final double PREDICTION_SHADOW_SLASH_SIZE = 1.5D;
    private static final int PHASE_TWO_FOLLOWUP_DRIVE_LIFETIME_TICKS = 20;
    private static final double PHASE_TWO_FOLLOWUP_DRIVE_SPEED = 2.0D;
    private static final float PHASE_TWO_FOLLOWUP_DRIVE_SIZE = 1.5F;
    private static final double PHASE_TWO_FOLLOWUP_DRIVE_DAMAGE_SCALE = 0.5D;
    private static final double PHASE_TWO_FOLLOWUP_DRIVE_FALLBACK_DAMAGE = 10.0D;
    private static final int JUST_GUARD_SHAKE_TICKS = 10;

    private SlashBladeCompat() {
    }

    public record SlashVisualsResult(boolean primaryVisualSpawned, int primaryColor,
                                     boolean mirroredVisualSpawned, Integer mirroredColor) {
    }

    public record MirrorDamageResult(boolean attempted, boolean hurt) {
    }

    public static boolean hasActiveSlashBladeUntouchable(LivingEntity entity) {
        return MirrorBossOptionalDependencies.isSlashBladeLoaded() && OptionalSlashBladeHooks.hasActiveSlashBladeUntouchable(entity);
    }

    public static boolean clearActiveSlashBladeUntouchable(LivingEntity target, boolean debugLog, String label) {
        return clearSlashBladeJustGuardUntouchable(target, debugLog, label);
    }

    private static float scaledMirrorDamage(double baseDamage, MirrorBossSkillConfig.Settings settings) {
        double multiplier = settings == null ? 1.0D : Mth.clamp(settings.damageMultiplier, 0.0D, 1000.0D);
        return (float) Math.max(0.0D, baseDamage * multiplier);
    }

    public static void addConcentrationRankLevels(LivingEntity entity, double displayedLevels) {
        if (MirrorBossOptionalDependencies.isSlashBladeLoaded()) OptionalSlashBladeHooks.addConcentrationRankLevels(entity, displayedLevels);
    }

    public static void ensureBladeEquipped(MirrorBossEntity boss) {
        if (MirrorBladeItem.isBlade(boss.getMainHandItem())) return;
        boss.setItemSlot(EquipmentSlot.MAINHAND, createBossBlade());
        boss.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static void removeMirrorBlade(MirrorBossEntity boss) {
        if (boss == null || boss.level().isClientSide()) {
            return;
        }
        boss.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        boss.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static void forceMirrorBladeSync(MirrorBossEntity boss) {
        if (boss.level().isClientSide()) {
            return;
        }
        ItemStack mainHand = boss.getMainHandItem();
        if (mainHand.isEmpty()) {
            return;
        }

        boss.setItemSlot(EquipmentSlot.MAINHAND, mainHand.copy());
        boss.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static void playMirrorJustGuard(MirrorBossEntity boss, LivingEntity shakenEntity) {
        ensureBladeEquipped(boss);
        playMirrorCombo(boss, new ResourceLocation("slashblade", "combo_a1"));
        playMirrorJustGuardFeedback(boss, shakenEntity);
    }

    public static void playMirrorJustGuardFeedback(MirrorBossEntity boss, LivingEntity shakenEntity) {
        if (boss.level() instanceof ServerLevel serverLevel) {
            spawnJustGuardFeedback(boss, shakenEntity, serverLevel);
        }

        if (shakenEntity instanceof ServerPlayer serverPlayer) {
            StarFantasyLibraryNetwork.sendShake(serverPlayer, JUST_GUARD_SHAKE_TICKS, 1.0F);
        }
    }

    public static void playMirrorCombo(MirrorBossEntity boss, ResourceLocation comboId) {
        playMirrorComboAnimation(boss, comboId, false);
    }

    public static void playMirrorComboAnimation(MirrorBossEntity boss, ResourceLocation comboId) {
        playMirrorComboAnimation(boss, comboId, false);
    }

    public static void playMirrorComboAnimation(MirrorBossEntity boss, ResourceLocation comboId,
                                                boolean clearAnimationLayer) {
        ensureBladeEquipped(boss);
        MirrorBladeMotion.play(boss, comboId, clearAnimationLayer);
        boss.swing(InteractionHand.MAIN_HAND, true);
    }

    public static boolean spawnMirrorSlashVisuals(MirrorBossEntity boss, MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                  MirrorBossSkillConfig.Settings settings, boolean debugLog) {
        return spawnMirrorSlashVisualsDetailed(boss, hitEvent, settings, debugLog).primaryVisualSpawned();
    }

    public static boolean spawnMirrorSlashVisualsSingle(MirrorBossEntity boss, MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                        MirrorBossSkillConfig.Settings settings, boolean debugLog) {
        return spawnMirrorSlashVisualsDetailed(boss, hitEvent, settings, debugLog, false).primaryVisualSpawned();
    }

    public static SlashVisualsResult spawnMirrorSlashVisualsDetailed(MirrorBossEntity boss,
                                                                     MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                                     MirrorBossSkillConfig.Settings settings,
                                                                     boolean debugLog) {
        return spawnMirrorSlashVisualsDetailed(boss, hitEvent, settings, debugLog, true);
    }

    private static SlashVisualsResult spawnMirrorSlashVisualsDetailed(MirrorBossEntity boss,
                                                                      MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                                      MirrorBossSkillConfig.Settings settings,
                                                                      boolean debugLog,
                                                                      boolean allowMirroredVisual) {
        if (hitEvent == null || boss.level().isClientSide()) {
            return new SlashVisualsResult(false, DEFAULT_MIRROR_SLASH_COLOR, false, null);
        }

        ensureBladeEquipped(boss);
        double size = resolveMirrorSlashVisualSize(boss, hitEvent.resolveSlashSize(settings.slashSize));
        int color = resolveMirrorSlashColor(boss, hitEvent);
        boss.getMainHandItem().getOrCreateTag().putInt("Color", color);

        float yaw = boss.getYRot() + (float) hitEvent.resolveYawOffsetDegrees(0.0D);
        MirrorBossSlashVisualEntity slashEffect = spawnMirrorSlashVisual(boss, yaw, hitEvent.roll, color, size,
                hitEvent.critical, hitEvent.mute);
        boolean followupDriveSpawned = spawnPhaseTwoComboFollowupDrive(boss, hitEvent, slashEffect, yaw, color);
        MirrorBossSlashVisualEntity mirroredSlashEffect = null;
        Integer mirroredColor = null;
        if (allowMirroredVisual && settings.doubleSlashVisual) {
            mirroredColor = resolveMirrorSlashColor(boss, hitEvent);
            mirroredSlashEffect = spawnMirrorSlashVisual(boss, yaw, -hitEvent.roll, mirroredColor, size,
                    hitEvent.critical, true);
        }

        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} slash visual label={} combo={} tick={} roll={} critical={} mute={} damage={} damageDelayTicks={} color={} size={} yaw={} visualSpawned={} mirroredVisualSpawned={} followupDriveSpawned={}.",
                    boss.getUUID(), hitEvent.label, hitEvent.comboId, hitEvent.tick, hitEvent.roll, hitEvent.critical, hitEvent.mute,
                    hitEvent.damage, settings.damageDelayTicks, color, size, yaw, slashEffect != null,
                    mirroredSlashEffect != null, followupDriveSpawned);
        }
        return new SlashVisualsResult(slashEffect != null, color & 0xFFFFFF,
                mirroredSlashEffect != null, mirroredColor == null ? null : mirroredColor & 0xFFFFFF);
    }

    public static int spawnMirrorComboBSlashBurst(MirrorBossEntity boss, int comboIndex, double slashSize,
                                                  boolean debugLog) {
        if (boss == null || !boss.isAlive() || boss.level().isClientSide()) {
            return 0;
        }

        ensureBladeEquipped(boss);
        int spawned = 0;
        if (comboIndex <= 0) {
            if (spawnMirrorComboBSlash(boss, -30.0F, Vec3.ZERO, false, false, slashSize)) {
                spawned++;
            }
            if (spawnMirrorComboBSlash(boss, 145.0F, Vec3.ZERO, true, false, slashSize)) {
                spawned++;
            }
            spawned += spawnMirrorComboBRushSlashes(boss, 8, slashSize);
        } else {
            spawned += spawnMirrorComboBRushSlashes(boss, 7, slashSize);
        }

        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_b slash burst comboIndex={} spawned={} size={} yaw={}.",
                    boss.getUUID(), comboIndex, spawned, slashSize, boss.getYRot());
        }
        return spawned;
    }

    public static int spawnMirrorComboBRushSlash(MirrorBossEntity boss, int slashIndex, double slashSize,
                                                 boolean debugLog) {
        if (boss == null || !boss.isAlive() || boss.level().isClientSide()) {
            return 0;
        }

        ensureBladeEquipped(boss);
        float baseRoll = slashIndex % 2 == 0 ? -90.0F : 90.0F;
        float roll = baseRoll + 180.0F * boss.getRandom().nextFloat();
        boolean mute = slashIndex % 2 != 0;
        boolean spawned = spawnMirrorComboBSlash(boss, roll, randomMirrorComboBRushOffset(boss),
                mute, false, slashSize);
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_b rush slash slashIndex={} spawned={} size={} yaw={}.",
                    boss.getUUID(), slashIndex, spawned, slashSize, boss.getYRot());
        }
        return spawned ? 1 : 0;
    }

    public static boolean spawnMirrorJudgementCutVisual(MirrorBossEntity boss, Vec3 position, int lifetimeTicks,
                                                        int color, double scale, boolean playSound,
                                                        boolean debugLog) {
        if (boss.level().isClientSide()) {
            return false;
        }

        ensureBladeEquipped(boss);
        int finalColor = color <= 0 ? resolveMirrorBladeColor(boss, DEFAULT_MIRROR_SLASH_COLOR) : color & 0xFFFFFF;
        boss.getMainHandItem().getOrCreateTag().putInt("Color", finalColor);

        MirrorBossJudgementCutEntity visual = new MirrorBossJudgementCutEntity(
                boss.level(),
                position,
                Math.max(1, lifetimeTicks),
                finalColor,
                (float) Math.max(0.1D, scale)
        );
        boolean spawned = boss.level().addFreshEntity(visual);
        if (spawned && playSound) {
            boss.level().playSound(null, position.x, position.y, position.z,
                    StarFantasyBossSoundRegistry.DIMENSIONAL_SLASH_2.get(), SoundSource.PLAYERS, 1.3F, 1.0F);
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} judgement cut visual position={} lifetime={} color={} scale={} spawned={}.",
                    boss.getUUID(), position, lifetimeTicks, finalColor, scale, spawned);
        }
        return spawned;
    }

    public static void playMirrorSummonedSwordSpawnEffect(MirrorBossEntity boss, Vec3 position, boolean debugLog) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        level.playSound(null, position.x, position.y, position.z,
                SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.2F, 1.45F);
        level.sendParticles(ParticleTypes.CRIT,
                position.x, position.y, position.z,
                16,
                0.5D, 0.5D, 0.5D,
                0.25D);

        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} played summoned sword spawn effect at {}.",
                    boss.getUUID(), position);
        }
    }

    private static MirrorBossSlashVisualEntity spawnMirrorSlashVisual(MirrorBossEntity boss, float yaw, float roll,
                                                           int color, double size, boolean critical, boolean mute) {
        return spawnMirrorSlashVisual(boss, yaw, roll, color, size, critical, mute, Vec3.ZERO);
    }

    private static MirrorBossSlashVisualEntity spawnMirrorSlashVisual(MirrorBossEntity boss, float yaw, float roll,
                                                           int color, double size, boolean critical, boolean mute,
                                                           Vec3 centerOffset) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 side = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        Vec3 offset = centerOffset == null ? Vec3.ZERO : centerOffset;
        Vec3 pos = boss.position()
                .add(0.0D, resolveMirrorSlashVisualYOffset(boss), 0.0D)
                .add(forward.scale(0.3D + offset.z))
                .add(side.scale(offset.x))
                .add(0.0D, offset.y, 0.0D);
        MirrorBossSlashVisualEntity slashEffect = new MirrorBossSlashVisualEntity(boss.level(), pos, yaw, roll,
                color, (float) resolveMirrorSlashVisualSize(boss, size), critical, mute);
        return boss.level().addFreshEntity(slashEffect) ? slashEffect : null;
    }

    private static double resolveMirrorSlashVisualYOffset(MirrorBossEntity boss) {
        double visualHeight = boss.isMirrorPredictionShadow() ? MIRROR_BOSS_MODEL_HEIGHT : boss.getBbHeight();
        return visualHeight * MIRROR_SLASH_VISUAL_Y_FACTOR;
    }

    private static double resolveMirrorSlashVisualSize(MirrorBossEntity boss, double requestedSize) {
        if (boss.isMirrorPredictionShadow()) {
            return Math.min(requestedSize, PREDICTION_SHADOW_SLASH_SIZE);
        }
        return requestedSize;
    }

    private static boolean spawnPhaseTwoComboFollowupDrive(MirrorBossEntity boss,
                                                           MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                           MirrorBossSlashVisualEntity slashEffect,
                                                           float yaw,
                                                           int color) {
        if (!(boss.level() instanceof ServerLevel level) || slashEffect == null
                || boss.getMirrorPhase() < 2 || !isPhaseTwoFollowupDriveCombo(hitEvent)) {
            return false;
        }

        Vec3 direction = Vec3.directionFromRotation(0.0F, yaw);
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = boss.getLookAngle();
        }
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        double damage = hitEvent.damage > 0.0D
                ? hitEvent.damage * PHASE_TWO_FOLLOWUP_DRIVE_DAMAGE_SCALE
                : PHASE_TWO_FOLLOWUP_DRIVE_FALLBACK_DAMAGE;
        MirrorBossSlashDriveEntity drive = new MirrorBossSlashDriveEntity(
                level,
                boss,
                slashEffect.position(),
                direction.normalize(),
                color,
                PHASE_TWO_FOLLOWUP_DRIVE_SIZE,
                PHASE_TWO_FOLLOWUP_DRIVE_SIZE,
                PHASE_TWO_FOLLOWUP_DRIVE_SPEED,
                PHASE_TWO_FOLLOWUP_DRIVE_LIFETIME_TICKS,
                damage,
                hitEvent.roll,
                true,
                "phase2_followup_drive_" + safeHitLabel(hitEvent),
                false
        );
        return level.addFreshEntity(drive);
    }

    private static boolean isPhaseTwoFollowupDriveCombo(MirrorBossSkillConfig.SlashHitEvent hitEvent) {
        if (hitEvent == null) {
            return false;
        }
        String comboId = normalizeComboId(hitEvent.comboId);
        return switch (comboId) {
            case "slashblade:combo_a1",
                    "slashblade:combo_a2",
                    "slashblade:combo_a3",
                    "slashblade:combo_a4",
                    "slashblade:combo_a4_ex",
                    "slashblade:combo_a5ex",
                    "slashblade:combo_a5_ex",
                    "slashblade:combo_c" -> true;
            default -> false;
        };
    }

    private static String normalizeComboId(String comboId) {
        return comboId == null ? "" : comboId.toLowerCase(Locale.ROOT).trim();
    }

    private static String safeHitLabel(MirrorBossSkillConfig.SlashHitEvent hitEvent) {
        if (hitEvent == null || hitEvent.label == null || hitEvent.label.isBlank()) {
            return "hit";
        }
        return hitEvent.label;
    }

    private static int spawnMirrorComboBRushSlashes(MirrorBossEntity boss, int count, double slashSize) {
        int spawned = 0;
        for (int index = 0; index < count; index++) {
            float baseRoll = index % 2 == 0 ? -90.0F : 90.0F;
            float roll = baseRoll + 180.0F * boss.getRandom().nextFloat();
            boolean mute = index % 2 != 0;
            if (spawnMirrorComboBSlash(boss, roll, randomMirrorComboBRushOffset(boss),
                    mute, false, slashSize)) {
                spawned++;
            }
        }
        return spawned;
    }

    private static boolean spawnMirrorComboBSlash(MirrorBossEntity boss, float roll, Vec3 centerOffset,
                                                 boolean mute, boolean critical, double slashSize) {
        int color = resolveMirrorSlashColor(boss, null);
        boss.getMainHandItem().getOrCreateTag().putInt("Color", color);
        MirrorBossSlashVisualEntity slashEffect = spawnMirrorSlashVisual(boss, boss.getYRot(), roll, color, slashSize,
                critical, mute, centerOffset);
        if (slashEffect == null) {
            return false;
        }
        return true;
    }

    private static Vec3 randomMirrorComboBRushOffset(MirrorBossEntity boss) {
        return new Vec3(
                (boss.getRandom().nextFloat() - 0.5F) * 2.0D,
                (boss.getRandom().nextFloat() - 0.5F) * 2.0D,
                0.0D
        );
    }

    public static boolean applyMirrorSlashDamage(MirrorBossEntity boss, LivingEntity target,
                                                 MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                 MirrorBossSkillConfig.Settings settings, boolean debugLog) {
        return applyMirrorSlashDamage(boss, target, hitEvent, settings, debugLog, false);
    }

    public static boolean applyMirrorSlashDamage(MirrorBossEntity boss, LivingEntity target,
                                                 MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                 MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                 boolean rearOrigin) {
        if (target == null || !target.isAlive()) {
            return false;
        }
        HitCheck hitCheck = checkMirrorTargetHit(boss, target, hitEvent, settings);
        if (!hitCheck.hit()) {
            if (debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} custom slash missed target={} reason={} distance={} range={} angle={} maxAngle={} vertical={} heightTolerance={}.",
                        boss.getUUID(), target.getUUID(), hitCheck.reason(), hitCheck.distance(), hitCheck.range(),
                        hitCheck.angle(), hitCheck.maxAngle(), hitCheck.vertical(), hitCheck.heightTolerance());
            }
            return false;
        }

        float damage = scaledMirrorDamage(hitEvent.damage, settings);
        float healthBefore = target.getHealth();
        Vec3 motionBeforeDamage = target.getDeltaMovement();
        clearPreDamageInvulnerability(target, settings, debugLog, hitEvent.label);
        var source = boss.damageSources().mobAttack(boss);
        boolean hurt = target.hurt(rearOrigin ? MirrorBossDamageSources.rear(target, source) : source, damage);
        if (hurt) {
            if (boss.applyDivineShacklesOnAcceptedDamage(target)) {
                return true;
            }
            applyMirrorTargetKnockback(boss, target, hitEvent, settings, motionBeforeDamage);
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} custom slash damage target={} damage={} hurt={} healthBefore={} healthAfter={} distance={} angle={} vertical={}.",
                    boss.getUUID(), target.getUUID(), damage, hurt, healthBefore, target.getHealth(),
                    hitCheck.distance(), hitCheck.angle(), hitCheck.vertical());
        }
        return hurt;
    }

    public static MirrorDamageResult applyMirrorSlashVoidDamage(MirrorBossEntity boss, LivingEntity target,
                                                                MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                                double damage,
                                                                MirrorBossSkillConfig.Settings settings,
                                                                boolean debugLog,
                                                                String label) {
        if (target == null || !target.isAlive()) {
            return new MirrorDamageResult(false, false);
        }
        HitCheck hitCheck = checkMirrorTargetHit(boss, target, hitEvent, settings);
        if (!hitCheck.hit()) {
            if (debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} void slash missed target={} label={} reason={} distance={} range={} angle={} maxAngle={} vertical={} heightTolerance={}.",
                        boss.getUUID(), target.getUUID(), label, hitCheck.reason(), hitCheck.distance(), hitCheck.range(),
                        hitCheck.angle(), hitCheck.maxAngle(), hitCheck.vertical(), hitCheck.heightTolerance());
            }
            return new MirrorDamageResult(false, false);
        }

        float finalDamage = scaledMirrorDamage(damage, settings);
        float healthBefore = target.getHealth();
        clearPreDamageInvulnerability(target, settings, debugLog, label);
        boolean hurt = target.hurt(target.damageSources().fellOutOfWorld(), finalDamage);
        if (hurt) {
            boss.applyDivineShacklesOnAcceptedDamage(target);
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} void slash damage target={} label={} damage={} attempted=true hurt={} healthBefore={} healthAfter={} distance={} angle={} vertical={}.",
                    boss.getUUID(), target.getUUID(), label, finalDamage, hurt, healthBefore, target.getHealth(),
                    hitCheck.distance(), hitCheck.angle(), hitCheck.vertical());
        }
        return new MirrorDamageResult(true, hurt);
    }

    public static boolean applyMirrorDirectVoidDamage(MirrorBossEntity boss, LivingEntity target, double damage,
                                                      MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                      String label) {
        if (target == null || !target.isAlive()) {
            return false;
        }

        float finalDamage = scaledMirrorDamage(damage, settings);
        float healthBefore = target.getHealth();
        clearPreDamageInvulnerability(target, settings, debugLog, label);
        boolean hurt = target.hurt(target.damageSources().fellOutOfWorld(), finalDamage);
        if (hurt && boss.applyDivineShacklesOnAcceptedDamage(target)) {
            return true;
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} direct void damage label={} target={} damage={} hurt={} healthBefore={} healthAfter={}.",
                    boss.getUUID(), label, target.getUUID(), finalDamage, hurt, healthBefore, target.getHealth());
        }
        return hurt;
    }

    public static boolean applyMirrorDirectDamage(MirrorBossEntity boss, LivingEntity target, double damage,
                                                   double knockbackHorizontal, double knockbackVertical,
                                                   MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                   String label) {
        return applyMirrorDirectDamageFrom(boss, boss, target, damage, knockbackHorizontal, knockbackVertical,
                settings, debugLog, label);
    }

    public static boolean applyMirrorDirectDamageFrom(MirrorBossEntity knockbackOrigin, MirrorBossEntity damageSourceBoss,
                                                       LivingEntity target, double damage,
                                                       double knockbackHorizontal, double knockbackVertical,
                                                       MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                       String label) {
        return applyMirrorDirectDamageFrom(knockbackOrigin, damageSourceBoss, target, damage,
                knockbackHorizontal, knockbackVertical, settings, debugLog, label, false);
    }

    public static boolean applyMirrorRearDamage(MirrorBossEntity boss, LivingEntity target, double damage,
                                                double knockbackHorizontal, double knockbackVertical,
                                                MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                String label) {
        return applyMirrorDirectDamageFrom(boss, boss, target, damage, knockbackHorizontal, knockbackVertical,
                settings, debugLog, label, true);
    }

    private static boolean applyMirrorDirectDamageFrom(MirrorBossEntity knockbackOrigin, MirrorBossEntity damageSourceBoss,
                                                        LivingEntity target, double damage,
                                                        double knockbackHorizontal, double knockbackVertical,
                                                        MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                        String label, boolean rearOrigin) {
        if (target == null || !target.isAlive()) {
            return false;
        }

        float finalDamage = scaledMirrorDamage(damage, settings);
        float healthBefore = target.getHealth();
        Vec3 motionBeforeDamage = target.getDeltaMovement();
        clearPreDamageInvulnerability(target, settings, debugLog, label);
        MirrorBossEntity source = damageSourceBoss == null ? knockbackOrigin : damageSourceBoss;
        if (source == null) {
            return false;
        }
        var damageSource = source.damageSources().mobAttack(source);
        boolean hurt = target.hurt(rearOrigin ? MirrorBossDamageSources.rear(target, damageSource) : damageSource,
                finalDamage);
        if (hurt) {
            if (source.applyDivineShacklesOnAcceptedDamage(target)) {
                return true;
            }
            applyMirrorTargetKnockback(knockbackOrigin == null ? source : knockbackOrigin, target,
                    knockbackHorizontal, knockbackVertical, motionBeforeDamage);
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} direct damage label={} target={} damage={} hurt={} healthBefore={} healthAfter={} knockbackOrigin={} knockbackHorizontal={} knockbackVertical={}.",
                    source.getUUID(), label, target.getUUID(), finalDamage, hurt, healthBefore, target.getHealth(),
                    knockbackOrigin == null ? "null" : knockbackOrigin.getUUID(), knockbackHorizontal, knockbackVertical);
        }
        return hurt;
    }

    public static boolean applyMirrorDirectMagicDamage(MirrorBossEntity boss, LivingEntity target, double damage,
                                                       double knockbackHorizontal, double knockbackVertical,
                                                       MirrorBossSkillConfig.Settings settings, boolean debugLog,
                                                       String label) {
        if (target == null || !target.isAlive()) {
            return false;
        }

        float finalDamage = scaledMirrorDamage(damage, settings);
        float healthBefore = target.getHealth();
        Vec3 motionBeforeDamage = target.getDeltaMovement();
        clearPreDamageInvulnerability(target, settings, debugLog, label);
        boolean hurt = target.hurt(boss.damageSources().indirectMagic(boss, boss), finalDamage);
        if (hurt) {
            if (boss.applyDivineShacklesOnAcceptedDamage(target)) {
                return true;
            }
            applyMirrorTargetKnockback(boss, target, knockbackHorizontal, knockbackVertical, motionBeforeDamage);
        }
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} direct magic damage label={} target={} damage={} hurt={} healthBefore={} healthAfter={} knockbackHorizontal={} knockbackVertical={}.",
                    boss.getUUID(), label, target.getUUID(), finalDamage, hurt, healthBefore, target.getHealth(),
                    knockbackHorizontal, knockbackVertical);
        }
        return hurt;
    }

    private static void clearPreDamageInvulnerability(LivingEntity target, MirrorBossSkillConfig.Settings settings,
                                                      boolean debugLog, String label) {
        if (settings.resetTargetInvulnerability) {
            target.invulnerableTime = 0;
            com.starfantasy.bosses.item.WeaponGuard.clearImmunity(target);
            com.starfantasy.mirrorboss.compat.GuardFocusCompat.clearExtraInvulnerability(target);
        }
        if (settings.clearSlashBladeJustGuardUntouchable) {
            clearSlashBladeJustGuardUntouchable(target, debugLog, label);
        }
    }

    private static boolean clearSlashBladeJustGuardUntouchable(LivingEntity target, boolean debugLog, String label) {
        return MirrorBossOptionalDependencies.isSlashBladeLoaded()
                && OptionalSlashBladeHooks.clearSlashBladeJustGuardUntouchable(target, debugLog, label);
    }



    private static HitCheck checkMirrorTargetHit(MirrorBossEntity boss, LivingEntity target,
                                                 MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                 MirrorBossSkillConfig.Settings settings) {
        double range = hitEvent.resolveHitRange(settings.hitRange);
        double maxAngle = hitEvent.resolveHitAngleDegrees(settings.hitAngleDegrees) * 0.5D;
        double heightTolerance = hitEvent.resolveHitHeightTolerance(settings.hitHeightTolerance);

        Vec3 origin = boss.position().add(0.0D, boss.getBbHeight() * 0.55D, 0.0D);
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 delta = targetCenter.subtract(origin);
        Vec3 horizontalDelta = new Vec3(delta.x, 0.0D, delta.z);
        double distance = horizontalDelta.length();
        double vertical = Math.abs(delta.y);

        if (distance > range) {
            return new HitCheck(false, "range", distance, range, 0.0D, maxAngle, vertical, heightTolerance);
        }
        if (vertical > heightTolerance) {
            return new HitCheck(false, "height", distance, range, 0.0D, maxAngle, vertical, heightTolerance);
        }
        if (distance < 1.0E-4D) {
            return new HitCheck(true, "inside", distance, range, 0.0D, maxAngle, vertical, heightTolerance);
        }

        Vec3 forward = boss.getLookAngle();
        Vec3 horizontalForward = new Vec3(forward.x, 0.0D, forward.z);
        if (horizontalForward.lengthSqr() < 1.0E-4D) {
            return new HitCheck(true, "no_forward", distance, range, 0.0D, maxAngle, vertical, heightTolerance);
        }

        double dot = horizontalForward.normalize().dot(horizontalDelta.normalize());
        double angle = Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, dot))));
        if (angle > maxAngle) {
            return new HitCheck(false, "angle", distance, range, angle, maxAngle, vertical, heightTolerance);
        }
        return new HitCheck(true, "hit", distance, range, angle, maxAngle, vertical, heightTolerance);
    }

    private static void applyMirrorTargetKnockback(MirrorBossEntity boss, LivingEntity target,
                                                   MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                   MirrorBossSkillConfig.Settings settings) {
        double horizontal = hitEvent.resolveKnockbackHorizontal(settings.knockbackHorizontal);
        double vertical = hitEvent.resolveKnockbackVertical(settings.knockbackVertical);
        applyMirrorTargetKnockback(boss, target, horizontal, vertical, target.getDeltaMovement());
    }

    private static void applyMirrorTargetKnockback(MirrorBossEntity boss, LivingEntity target,
                                                   MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                   MirrorBossSkillConfig.Settings settings,
                                                   Vec3 baseMotion) {
        double horizontal = hitEvent.resolveKnockbackHorizontal(settings.knockbackHorizontal);
        double vertical = hitEvent.resolveKnockbackVertical(settings.knockbackVertical);
        applyMirrorTargetKnockback(boss, target, horizontal, vertical, baseMotion);
    }

    private static void applyMirrorTargetKnockback(MirrorBossEntity boss, LivingEntity target,
                                                   double horizontal, double vertical) {
        applyMirrorTargetKnockback(boss, target, horizontal, vertical, target.getDeltaMovement());
    }

    private static void applyMirrorTargetKnockback(MirrorBossEntity boss, LivingEntity target,
                                                   double horizontal, double vertical, Vec3 baseMotion) {
        Vec3 base = baseMotion == null ? Vec3.ZERO : baseMotion;
        if (horizontal <= 0.0D && vertical <= 0.0D) {
            setMirrorTargetMotion(target, base);
            return;
        }

        Vec3 away = target.position().subtract(boss.position());
        Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z);
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            Vec3 look = boss.getLookAngle();
            horizontalAway = new Vec3(look.x, 0.0D, look.z);
        }
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            horizontalAway = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 push = horizontalAway.normalize().scale(horizontal).add(0.0D, vertical, 0.0D);
        setMirrorTargetMotion(target, base.add(push));
    }

    private static void setMirrorTargetMotion(LivingEntity target, Vec3 motion) {
        target.setDeltaMovement(motion);
        target.hurtMarked = true;
        if (target instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }
    }

    private static int resolveMirrorSlashColor(MirrorBossEntity boss, MirrorBossSkillConfig.SlashHitEvent hitEvent) {
        if (hitEvent != null && hitEvent.color != null) {
            return hitEvent.resolveColor(DEFAULT_MIRROR_SLASH_COLOR);
        }

        float hue = boss.getRandom().nextFloat();
        float saturation = 0.68F + boss.getRandom().nextFloat() * 0.28F;
        float value = 0.82F + boss.getRandom().nextFloat() * 0.18F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private static int resolveMirrorBladeColor(MirrorBossEntity boss, int fallback) {
        var tag = boss.getMainHandItem().getTag();
        return tag != null && tag.contains("Color") ? tag.getInt("Color") & 0xFFFFFF : fallback;
    }

    private record HitCheck(boolean hit, String reason, double distance, double range, double angle, double maxAngle,
                            double vertical, double heightTolerance) {
    }

    public static ResourceLocation getMirrorCombo(MirrorBossEntity boss) {
        return new ResourceLocation(MirrorBladeMotion.combo(boss));
    }

    public static void resetMirrorCombo(MirrorBossEntity boss) {
        MirrorBladeMotion.play(boss, new ResourceLocation("slashblade", "standby"), false);
    }

    public static void clearMirrorComboSilently(MirrorBossEntity boss) {
        MirrorBladeMotion.play(boss, new ResourceLocation("slashblade", "none"), false);
    }

    public static void interruptMirrorComboForRecoveryHurt(MirrorBossEntity boss) {
        ensureBladeEquipped(boss);
        MirrorBladeMotion.play(boss, new ResourceLocation("slashblade", "none"),
                MirrorBossSkillConfig.settings().recoveryHurtClearClientSlashBladeAnimation);
    }

    public static void playMirrorQuickSheathSound(MirrorBossEntity boss) {
        MirrorBladeMotion.playQuickSheathSound(boss);
    }

    private static void spawnJustGuardFeedback(MirrorBossEntity boss, LivingEntity opponent, ServerLevel serverLevel) {
        Vec3 bossPosition = boss.position();
        Vec3 opponentPosition = opponent == null ? bossPosition : opponent.position();
        Vec3 midpoint = bossPosition.add(opponentPosition).scale(0.5D);
        Vec3 origin = new Vec3(midpoint.x, boss.getY() + 1.5D, midpoint.z);

        float pitch = 1.0F + (boss.getRandom().nextFloat() - 0.5F) * 0.2F;
        StarFantasyVfx.guardClash(boss, origin, 3.0D, false);
        serverLevel.playSound(null, origin.x, origin.y, origin.z,
                com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry.JUST_GUARD.get(),
                SoundSource.PLAYERS,
                1.5F,
                pitch);
    }

    private static ItemStack createBossBlade() {
        return new ItemStack(com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry.MIRROR_BLADE.get());
    }



}
