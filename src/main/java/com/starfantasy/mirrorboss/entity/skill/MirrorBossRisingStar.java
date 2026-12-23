package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class MirrorBossRisingStar {
    private static final float ROLL = -57.0F;

    private MirrorBossRisingStar() {
    }

    static void startVerticalMotion(MirrorBossEntity boss, double verticalMotion, boolean keepCurrentVerticalWhenDisabled) {
        if (verticalMotion <= 0.0D) {
            double yMotion = keepCurrentVerticalWhenDisabled ? boss.getDeltaMovement().y : 0.0D;
            boss.setDeltaMovement(0.0D, yMotion, 0.0D);
            return;
        }
        boss.setDeltaMovement(0.0D, verticalMotion, 0.0D);
        boss.fallDistance = 0.0F;
        boss.hasImpulse = true;
    }

    static void holdAnchor(MirrorBossEntity boss, Vec3 anchorPosition, boolean forceSync, Runnable syncPositionAndMotion) {
        Vec3 motion = boss.getDeltaMovement();
        double dx = boss.getX() - anchorPosition.x;
        double dz = boss.getZ() - anchorPosition.z;
        boolean moved = false;
        if (dx * dx + dz * dz > 1.0E-4D) {
            boss.teleportTo(anchorPosition.x, boss.getY(), anchorPosition.z);
            moved = true;
        }
        boss.setDeltaMovement(0.0D, motion.y, 0.0D);
        boss.fallDistance = 0.0F;
        boss.hasImpulse = true;
        if ((moved || forceSync) && syncPositionAndMotion != null) {
            syncPositionAndMotion.run();
        }
    }

    static boolean spawnSlash(MirrorBossEntity boss, ServerPlayer target, MirrorBossSkillConfig.Settings settings,
                              int skillTick, Params params, String label, String ownerLabel) {
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                label,
                skillTick,
                ROLL,
                params.damage(),
                false,
                false
        );
        hitEvent.slashSize = params.slashSize();
        hitEvent.hitRange = params.hitRange();
        hitEvent.hitAngleDegrees = params.hitAngleDegrees();
        hitEvent.hitHeightTolerance = params.heightTolerance();
        boolean spawned = SlashBladeCompat.spawnMirrorSlashVisuals(boss, hitEvent, settings, settings.debugLog);
        boolean damaged = SlashBladeCompat.applyMirrorSlashDamage(boss, target, hitEvent, settings, settings.debugLog);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} {} rising_star hit label={} spawned={} damaged={}.",
                    boss.getUUID(), ownerLabel, label, spawned, damaged);
        }
        return damaged;
    }

    record Params(double damage, double hitRange, double hitAngleDegrees, double heightTolerance, double slashSize) {
    }
}
