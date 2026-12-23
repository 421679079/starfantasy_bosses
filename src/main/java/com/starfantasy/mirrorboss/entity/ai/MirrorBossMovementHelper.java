package com.starfantasy.mirrorboss.entity.ai;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class MirrorBossMovementHelper {
    public static final double MIN_DISTANCE = 5.0D;
    public static final double MAX_DISTANCE = 15.0D;
    public static final double TELEPORT_DISTANCE = 10.0D;
    public static final double ORBIT_SPEED = 1.05D;
    public static final int DISTANCE_CHECK_INTERVAL = 20;
    public static final int PATH_RECALC_INTERVAL = 4;
    public static final double ORBIT_ANGLE_STEP = Math.toRadians(28.0D);

    private MirrorBossMovementHelper() {
    }

    public static int getOrbitSign(MirrorBossEntity boss) {
        return boss.getMirrorOrbitSign();
    }

    public static Vec3 horizontalOffsetFromTarget(MirrorBossEntity boss, ServerPlayer target) {
        return new Vec3(boss.getX() - target.getX(), 0.0D, boss.getZ() - target.getZ());
    }

    public static Vec3 horizontalFallbackDirection(MirrorBossEntity boss) {
        double angle = Math.toRadians(boss.getYRot());
        return new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public static Vec3 horizontalFacingDirection(MirrorBossEntity boss) {
        Vec3 facing = boss.getLookAngle();
        Vec3 horizontal = new Vec3(facing.x, 0.0D, facing.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            return horizontalFallbackDirection(boss).normalize();
        }
        return horizontal.normalize();
    }

    public static Vec3 normalizedAwayDirection(MirrorBossEntity boss, ServerPlayer target) {
        Vec3 radial = horizontalOffsetFromTarget(boss, target);
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = horizontalFallbackDirection(boss);
        }
        return radial.normalize();
    }

    public static Vec3 orbitDestination(MirrorBossEntity boss, ServerPlayer target, Vec3 awayDirection, double distance) {
        Vec3 orbitDirection = rotateHorizontal(awayDirection, ORBIT_ANGLE_STEP * getOrbitSign(boss)).normalize();
        return groundedPosition(
                boss,
                target.getX() + orbitDirection.x * distance,
                target.getY() + 4.0D,
                target.getZ() + orbitDirection.z * distance
        );
    }

    public static Vec3 distanceCorrectionDestination(MirrorBossEntity boss, ServerPlayer target, Vec3 awayDirection) {
        return groundedPosition(
                boss,
                target.getX() + awayDirection.x * TELEPORT_DISTANCE,
                target.getY() + 4.0D,
                target.getZ() + awayDirection.z * TELEPORT_DISTANCE
        );
    }

    public static Vec3 dodgeDestinationOneSecondAhead(MirrorBossEntity boss, ServerPlayer target) {
        Vec3 awayDirection = normalizedAwayDirection(boss, target);
        double radius = Math.max(TELEPORT_DISTANCE, horizontalOffsetFromTarget(boss, target).length());
        double horizontalBlocksPerTick = horizontalSpeedPerTick(boss);
        if (horizontalBlocksPerTick < 0.01D) {
            horizontalBlocksPerTick = boss.getAttributeValue(Attributes.MOVEMENT_SPEED) * ORBIT_SPEED;
        }
        double oneSecondAngle = (horizontalBlocksPerTick * 20.0D / radius) * getOrbitSign(boss);
        Vec3 dodgeDirection = rotateHorizontal(awayDirection, oneSecondAngle).normalize();
        return groundedPosition(
                boss,
                target.getX() + dodgeDirection.x * radius,
                target.getY() + 4.0D,
                target.getZ() + dodgeDirection.z * radius
        );
    }

    public static Vec3 behindTargetGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        Vec3 targetFacing = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (targetFacing.lengthSqr() < 1.0E-4D) {
            targetFacing = horizontalOffsetFromTarget(boss, target);
        }
        if (targetFacing.lengthSqr() < 1.0E-4D) {
            targetFacing = horizontalFallbackDirection(boss);
        }

        Vec3 behindDirection = targetFacing.normalize();
        return groundedPosition(
                boss,
                target.getX() + behindDirection.x * distance,
                target.getY() + 4.0D,
                target.getZ() + behindDirection.z * distance
        );
    }

    public static Vec3 targetFrontGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        Vec3 frontDirection = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (frontDirection.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(target.getYRot());
            frontDirection = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        }
        if (frontDirection.lengthSqr() < 1.0E-4D) {
            frontDirection = horizontalFallbackDirection(boss);
        }

        frontDirection = frontDirection.normalize();
        return groundedPosition(
                boss,
                target.getX() + frontDirection.x * distance,
                target.getY() + 4.0D,
                target.getZ() + frontDirection.z * distance
        );
    }

    public static Vec3 targetBackGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        Vec3 backDirection = new Vec3(-target.getLookAngle().x, 0.0D, -target.getLookAngle().z);
        if (backDirection.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(target.getYRot());
            backDirection = new Vec3(Math.sin(yawRadians), 0.0D, -Math.cos(yawRadians));
        }
        if (backDirection.lengthSqr() < 1.0E-4D) {
            backDirection = horizontalFallbackDirection(boss);
        }

        backDirection = backDirection.normalize();
        return groundedPosition(
                boss,
                target.getX() + backDirection.x * distance,
                target.getY() + 4.0D,
                target.getZ() + backDirection.z * distance
        );
    }

    public static Vec3 groundedTargetPosition(MirrorBossEntity boss, ServerPlayer target) {
        return groundedPosition(boss, target.getX(), target.getY() + 4.0D, target.getZ());
    }

    public static Vec3 groundedPositionAt(MirrorBossEntity boss, double x, double startY, double z) {
        return groundedPosition(boss, x, startY, z);
    }

    public static Vec3 groundedPassThroughPositionAt(MirrorBossEntity boss, double x, double startY, double z) {
        Level level = boss.level();
        int maxY = Math.min(level.getMaxBuildHeight() - 2, (int) Math.floor(startY));
        int minY = level.getMinBuildHeight();

        for (int y = maxY; y >= minY; y--) {
            Vec3 candidate = new Vec3(x, y, z);
            BlockPos feet = BlockPos.containing(candidate);
            BlockPos below = feet.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                return candidate;
            }
        }

        return new Vec3(x, Math.max(minY + 1.0D, Math.min(startY, level.getMaxBuildHeight() - 2.0D)), z);
    }

    public static Vec3 groundedPositionNear(MirrorBossEntity boss, Vec3 position) {
        return groundedPosition(boss, position.x, position.y + 2.0D, position.z);
    }

    public static Vec3 retreatFromTargetGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        Vec3 awayDirection = horizontalOffsetFromTarget(boss, target);
        if (awayDirection.lengthSqr() < 1.0E-4D) {
            awayDirection = new Vec3(-target.getLookAngle().x, 0.0D, -target.getLookAngle().z);
        }
        if (awayDirection.lengthSqr() < 1.0E-4D) {
            awayDirection = horizontalFallbackDirection(boss);
        }

        awayDirection = awayDirection.normalize();
        return groundedPosition(
                boss,
                target.getX() + awayDirection.x * distance,
                target.getY() + 4.0D,
            target.getZ() + awayDirection.z * distance
        );
    }

    public static Vec3 backstepFromCurrentGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        Vec3 awayDirection = horizontalOffsetFromTarget(boss, target);
        if (awayDirection.lengthSqr() < 1.0E-4D) {
            awayDirection = new Vec3(-target.getLookAngle().x, 0.0D, -target.getLookAngle().z);
        }
        if (awayDirection.lengthSqr() < 1.0E-4D) {
            awayDirection = horizontalFallbackDirection(boss);
        }

        awayDirection = awayDirection.normalize();
        return groundedPosition(
                boss,
                boss.getX() + awayDirection.x * distance,
                boss.getY() + 4.0D,
                boss.getZ() + awayDirection.z * distance
        );
    }

    public static Vec3 randomAroundTargetGroundedDestination(MirrorBossEntity boss, ServerPlayer target, double distance) {
        double startAngle = boss.getRandom().nextDouble() * Math.PI * 2.0D;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = startAngle + Math.PI * 2.0D * attempt / 12.0D;
            Vec3 direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 candidate = groundedPosition(
                    boss,
                    target.getX() + direction.x * distance,
                    target.getY() + 4.0D,
                    target.getZ() + direction.z * distance
            );
            if (canOccupy(boss, candidate)) {
                debug("Mirror boss {} random retreat picked attempt={} distance={} destination={}.",
                        boss.getUUID(), attempt, round(distance), formatVec(candidate));
                return candidate;
            }
        }
        debug("Mirror boss {} random retreat failed all attempts, falling back to current away direction.", boss.getUUID());
        return retreatFromTargetGroundedDestination(boss, target, distance);
    }

    public static void startOrbitPath(MirrorBossEntity boss, ServerPlayer target) {
        startOrbitPath(boss, target, "orbit");
    }

    public static void startOrbitPath(MirrorBossEntity boss, ServerPlayer target, String reason) {
        Vec3 radial = horizontalOffsetFromTarget(boss, target);
        double distance = radial.length();
        if (distance < 1.0E-4D) {
            radial = horizontalFallbackDirection(boss);
            distance = radial.length();
        }

        boss.setTarget(target);
        boss.getLookControl().setLookAt(target, 90.0F, 90.0F);
        boss.lookAt(target, 90.0F, 90.0F);
        Vec3 destination = orbitDestination(boss, target, radial.normalize(), distance);
        boolean navigationStarted = boss.getNavigation().moveTo(destination.x, destination.y, destination.z, ORBIT_SPEED);
        boss.getMoveControl().setWantedPosition(destination.x, destination.y, destination.z, ORBIT_SPEED);
        debug("Mirror boss {} orbit path reason={} boss={} target={} distance={} destination={} navStarted={} navDone={} speed={}.",
                boss.getUUID(), reason, formatVec(boss.position()), formatVec(target.position()), round(distance),
                formatVec(destination), navigationStarted, boss.getNavigation().isDone(), ORBIT_SPEED);
    }

    public static void correctDistanceAndStartOrbit(MirrorBossEntity boss, ServerPlayer target) {
        correctDistanceAndStartOrbit(boss, target, "distance_check");
    }

    public static void correctDistanceAndStartOrbit(MirrorBossEntity boss, ServerPlayer target, String reason) {
        Vec3 radial = horizontalOffsetFromTarget(boss, target);
        double distance = radial.length();
        if (distance < 1.0E-4D) {
            radial = horizontalFallbackDirection(boss);
            distance = radial.length();
        }

        if (distance < MIN_DISTANCE || distance > MAX_DISTANCE) {
            Vec3 destination = distanceCorrectionDestination(boss, target, radial.normalize());
            debug("Mirror boss {} distance correction reason={} distance={} destination={}.",
                    boss.getUUID(), reason, round(distance), formatVec(destination));
            teleportWithEnderEffects(boss, destination);
        } else {
            debug("Mirror boss {} distance ok reason={} distance={}.", boss.getUUID(), reason, round(distance));
        }
        startOrbitPath(boss, target, reason);
    }

    public static boolean canOccupy(MirrorBossEntity boss, Vec3 position) {
        AABB movedBox = boss.getBoundingBox().move(position.subtract(boss.position()));
        return boss.level().noCollision(boss, movedBox) && !boss.level().containsAnyLiquid(movedBox);
    }

    public static boolean lungeForward(MirrorBossEntity boss, double distance) {
        if (distance <= 0.0D) {
            return false;
        }

        boss.getNavigation().stop();
        Vec3 direction = horizontalFacingDirection(boss);
        for (double remaining = distance; remaining > 0.01D; remaining -= 0.05D) {
            Vec3 motion = direction.scale(remaining);
            if (canLungeBy(boss, motion)) {
                boss.move(MoverType.SELF, motion);
                boss.setDeltaMovement(Vec3.ZERO);
                debug("Mirror boss {} lunge requested={} actual={} direction={} position={}.",
                        boss.getUUID(), round(distance), round(remaining), formatVec(direction), formatVec(boss.position()));
                return true;
            }
        }
        debug("Mirror boss {} lunge failed requested={} direction={} position={}.",
                boss.getUUID(), round(distance), formatVec(direction), formatVec(boss.position()));
        return false;
    }

    public static double stepAlongDirection(MirrorBossEntity boss, Vec3 direction, double distance) {
        if (distance <= 0.0D || direction.lengthSqr() < 1.0E-4D) {
            return 0.0D;
        }

        boss.getNavigation().stop();
        Vec3 horizontalDirection = new Vec3(direction.x, 0.0D, direction.z).normalize();
        for (double remaining = distance; remaining > 0.01D; remaining -= 0.05D) {
            Vec3 motion = horizontalDirection.scale(remaining);
            if (canLungeBy(boss, motion)) {
                boss.move(MoverType.SELF, motion);
                boss.setDeltaMovement(Vec3.ZERO);
                debug("Mirror boss {} step requested={} actual={} direction={} position={}.",
                        boss.getUUID(), round(distance), round(remaining), formatVec(horizontalDirection), formatVec(boss.position()));
                return remaining;
            }
        }
        debug("Mirror boss {} step failed requested={} direction={} position={}.",
                boss.getUUID(), round(distance), formatVec(horizontalDirection), formatVec(boss.position()));
        return 0.0D;
    }

    public static void teleportWithEnderEffects(MirrorBossEntity boss, Vec3 destination) {
        teleportWithEnderEffects(boss, destination, MirrorBossSkillConfig.afterimage().stepCount);
    }

    public static void teleportWithEnderEffects(MirrorBossEntity boss, Vec3 destination, int afterimageCount) {
        if (!(boss.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        boss.getNavigation().stop();
        debug("Mirror boss {} teleport from={} to={}.", boss.getUUID(), formatVec(boss.position()), formatVec(destination));
        Vec3 from = boss.position();
        MirrorBossAfterimages.spawnTrail(boss, from, destination, MirrorBossSkillConfig.settings(), afterimageCount);
        playTeleportEffects(boss, serverLevel, from);
        boss.teleportTo(destination.x, destination.y, destination.z);
        boss.setDeltaMovement(Vec3.ZERO);
        playTeleportEffects(boss, serverLevel, destination);
    }

    public static void playTeleportEffects(MirrorBossEntity boss, Vec3 position) {
        if (boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, position.x, position.y, position.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25F, 1.0F);
            serverLevel.sendParticles(
                    ParticleTypes.PORTAL,
                    position.x,
                    position.y + boss.getBbHeight() * 0.5D,
                    position.z,
                    72,
                    0.55D,
                    0.8D,
                    0.55D,
                    0.08D
            );
        }
    }

    public static Vec3 rotateHorizontal(Vec3 vector, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(vector.x * cos - vector.z * sin, 0.0D, vector.x * sin + vector.z * cos);
    }

    private static boolean canLungeBy(MirrorBossEntity boss, Vec3 motion) {
        AABB movedBox = boss.getBoundingBox().move(motion);
        Level level = boss.level();
        if (!level.noCollision(boss, movedBox) || level.containsAnyLiquid(movedBox)) {
            return false;
        }
        double stepDown = Math.max(0.25D, boss.maxUpStep());
        return !level.noCollision(boss, movedBox.move(0.0D, -stepDown, 0.0D));
    }

    private static Vec3 groundedPosition(MirrorBossEntity boss, double x, double startY, double z) {
        Level level = boss.level();
        int maxY = Math.min(level.getMaxBuildHeight() - 2, (int) Math.floor(startY));
        int minY = level.getMinBuildHeight();

        for (int y = maxY; y >= minY; y--) {
            Vec3 candidate = new Vec3(x, y, z);
            BlockPos feet = BlockPos.containing(candidate);
            BlockPos below = feet.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && canOccupy(boss, candidate)) {
                return candidate;
            }
        }

        Vec3 currentYFallback = new Vec3(x, boss.getY(), z);
        if (canOccupy(boss, currentYFallback)) {
            return currentYFallback;
        }
        return new Vec3(x, Math.max(minY + 1.0D, Math.min(startY, level.getMaxBuildHeight() - 2.0D)), z);
    }

    private static double horizontalSpeedPerTick(MirrorBossEntity boss) {
        double xMove = boss.getX() - boss.xo;
        double zMove = boss.getZ() - boss.zo;
        return Math.sqrt(xMove * xMove + zMove * zMove);
    }

    private static void debug(String message, Object... args) {
        if (MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info(message, args);
        }
    }

    private static String formatVec(Vec3 vec) {
        return String.format(Locale.ROOT, "%.2f,%.2f,%.2f", vec.x, vec.y, vec.z);
    }

    private static String round(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void playTeleportEffects(MirrorBossEntity boss, ServerLevel level, Vec3 position) {
        level.playSound(null, position.x, position.y, position.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.75F, 1.0F);
        level.sendParticles(
                ParticleTypes.PORTAL,
                position.x,
                position.y + boss.getBbHeight() * 0.5D,
                position.z,
                24,
                0.35D,
                0.55D,
                0.35D,
                0.05D
        );
    }

}
