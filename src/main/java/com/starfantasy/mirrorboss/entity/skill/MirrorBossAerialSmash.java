package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.library.vfx.StarFantasyVfx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class MirrorBossAerialSmash {
    static final int ACTION_LEAD_TICKS = 3;
    static final int FALL_TICKS = 0;
    static final int AFTERIMAGE_COUNT = 4;
    static final String AERIAL_CLEAVE_COMBO = "slashblade:aerial_cleave_landing";
    static final double DEFAULT_BOSS_LANDING_TARGET_DISTANCE = 1.0D;
    static final double CENTER_BOSS_LANDING_TARGET_DISTANCE = 0.0D;
    private static final double HIT_HEIGHT_TOLERANCE = 5.0D;
    private static final double DEFAULT_LANDING_DAMAGE = 1.0D;

    private MirrorBossAerialSmash() {
    }

    static int actionTick(int prepareStartTick, int prepareTicks) {
        return Math.max(prepareStartTick, landingTick(prepareStartTick, prepareTicks) - ACTION_LEAD_TICKS);
    }

    static int landingTick(int prepareStartTick, int prepareTicks) {
        return prepareStartTick + Math.max(0, prepareTicks);
    }

    static int landingDelayTicks(int prepareTicks) {
        return Math.max(0, prepareTicks);
    }

    static double radiusFromDiameter(double diameter) {
        return Math.max(0.1D, diameter * 0.5D);
    }

    static Vec3 targetGroundedLandingPosition(MirrorBossEntity boss, ServerPlayer target) {
        return MirrorBossMovementHelper.groundedTargetPosition(boss, target);
    }

    static Vec3 airPositionAbove(MirrorBossEntity boss, Vec3 groundPosition, double airHeight) {
        double maxY = boss.level().getMaxBuildHeight() - boss.getBbHeight() - 1.0D;
        double targetY = Math.min(maxY, groundPosition.y + airHeight);
        for (double y = targetY; y >= groundPosition.y + 1.0D; y -= 1.0D) {
            Vec3 candidate = new Vec3(groundPosition.x, y, groundPosition.z);
            if (MirrorBossMovementHelper.canOccupy(boss, candidate)) {
                return candidate;
            }
        }
        return new Vec3(groundPosition.x, targetY, groundPosition.z);
    }

    static Vec3 bossLandingPosition(MirrorBossEntity boss, ServerPlayer target, Vec3 landingPosition,
                                    double targetDistance) {
        double distance = Math.max(0.0D, targetDistance);
        if (distance <= 1.0E-4D) {
            return landingPosition;
        }

        Vec3 directionToTarget = new Vec3(target.getX() - boss.getX(), 0.0D, target.getZ() - boss.getZ());
        if (directionToTarget.lengthSqr() < 1.0E-4D) {
            directionToTarget = new Vec3(landingPosition.x - boss.getX(), 0.0D, landingPosition.z - boss.getZ());
        }
        if (directionToTarget.lengthSqr() < 1.0E-4D) {
            directionToTarget = MirrorBossMovementHelper.horizontalFacingDirection(boss);
        }

        Vec3 offset = directionToTarget.normalize().scale(distance);
        Vec3 candidate = new Vec3(landingPosition.x - offset.x, landingPosition.y, landingPosition.z - offset.z);
        return MirrorBossMovementHelper.groundedPositionAt(boss, candidate.x, landingPosition.y + 2.0D, candidate.z);
    }

    static void spawnTelegraph(MirrorBossEntity boss, Vec3 landingPosition, int lifetimeTicks,
                               int color, double radius) {
        if (lifetimeTicks <= 0) {
            return;
        }
        double clampedRadius = Math.max(0.1D, radius);
        if ((color & 0xFFFFFF) == 0x9B3CFF) {
            StarFantasyVfx.purpleGroundWarningCircle(boss, landingPosition, lifetimeTicks, clampedRadius);
        } else if ((color & 0xFFFFFF) == 0xFF2020) {
            StarFantasyVfx.redGroundWarningCircle(boss, landingPosition, lifetimeTicks, clampedRadius);
        } else {
            StarFantasyVfx.groundWarningCircle(boss, landingPosition, lifetimeTicks, clampedRadius);
        }
    }

    static boolean applyLandingDamage(MirrorBossEntity boss, ServerPlayer target, Vec3 landingPosition,
                                      double radius, MirrorBossSkillConfig.Settings settings, String label) {
        return applyLandingDamage(boss, target, landingPosition, radius, DEFAULT_LANDING_DAMAGE, settings, label);
    }

    static boolean applyLandingDamage(MirrorBossEntity boss, ServerPlayer target, Vec3 landingPosition,
                                      double radius, double damage, MirrorBossSkillConfig.Settings settings,
                                      String label) {
        if (!isInsideCircle(target.position(), landingPosition, radius, HIT_HEIGHT_TOLERANCE)) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} aerial smash missed label={} target={} targetPos={} landing={} radius={} heightTolerance={}.",
                        boss.getUUID(), label, target.getUUID(), target.position(), landingPosition,
                        radius, HIT_HEIGHT_TOLERANCE);
            }
            return false;
        }
        return SlashBladeCompat.applyMirrorDirectDamage(
                boss,
                target,
                Math.max(0.0D, damage),
                settings.knockbackHorizontal,
                settings.knockbackVertical,
                settings,
                settings.debugLog,
                label
        );
    }

    static boolean isInsideCircle(Vec3 target, Vec3 center, double radius, double heightTolerance) {
        return horizontalDistance(target, center) <= radius
                && Math.abs(target.y - center.y) <= heightTolerance;
    }

    private static double horizontalDistance(Vec3 first, Vec3 second) {
        double dx = first.x - second.x;
        double dz = first.z - second.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
