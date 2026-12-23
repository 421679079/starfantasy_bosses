package com.starfantasy.mirrorboss.entity.ai;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class MirrorBossOrbitGoal extends Goal {
    private final MirrorBossEntity boss;
    private int lastNoTargetLogTick = Integer.MIN_VALUE;
    private int lastLockedLogTick = Integer.MIN_VALUE;

    public MirrorBossOrbitGoal(MirrorBossEntity boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.boss.isMirrorUnengaged() || this.boss.isMirrorCombatPausedForCreative()) {
            return false;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        return target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target != null && target.isAlive() && !this.boss.isMirrorActionLocked()) {
            debug("Mirror boss {} orbit goal start target={} bossPos={} targetPos={}.",
                    this.boss.getUUID(), target.getGameProfile().getName(), this.boss.position(), target.position());
            MirrorBossMovementHelper.correctDistanceAndStartOrbit(this.boss, target, "goal_start");
        } else {
            debug("Mirror boss {} orbit goal start skipped targetPresent={} locked={}.",
                    this.boss.getUUID(), target != null && target.isAlive(), this.boss.isMirrorActionLocked());
        }
    }

    @Override
    public void tick() {
        if (this.boss.isMirrorUnengaged() || this.boss.isMirrorCombatPausedForCreative()) {
            this.boss.getNavigation().stop();
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (this.boss.tickCount - this.lastNoTargetLogTick >= 40) {
                this.lastNoTargetLogTick = this.boss.tickCount;
                debug("Mirror boss {} orbit tick has no live target; navigation stopped.", this.boss.getUUID());
            }
            this.boss.getNavigation().stop();
            return;
        }

        if (this.boss.isMirrorActionLocked()) {
            if (this.boss.tickCount - this.lastLockedLogTick >= 20) {
                this.lastLockedLogTick = this.boss.tickCount;
                debug("Mirror boss {} orbit tick paused by action lock.", this.boss.getUUID());
            }
            this.boss.getNavigation().stop();
            return;
        }

        this.boss.setTarget(target);
        this.boss.getLookControl().setLookAt(target, 90.0F, 90.0F);
        this.boss.lookAt(target, 90.0F, 90.0F);

        Vec3 radial = MirrorBossMovementHelper.horizontalOffsetFromTarget(this.boss, target);
        double distance = radial.length();
        if (distance < 1.0E-4D) {
            radial = MirrorBossMovementHelper.horizontalFallbackDirection(this.boss);
            distance = radial.length();
        }

        if (this.boss.tickCount % MirrorBossMovementHelper.DISTANCE_CHECK_INTERVAL == 0
                && (distance < MirrorBossMovementHelper.MIN_DISTANCE || distance > MirrorBossMovementHelper.MAX_DISTANCE)) {
            Vec3 destination = MirrorBossMovementHelper.distanceCorrectionDestination(this.boss, target, radial.normalize());
            MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination);
            MirrorBossMovementHelper.startOrbitPath(this.boss, target, "distance_correction");
            return;
        }

        if (this.boss.tickCount % MirrorBossMovementHelper.PATH_RECALC_INTERVAL == 0
                || this.boss.getNavigation().isDone()) {
            String reason = this.boss.getNavigation().isDone() ? "navigation_done" : "path_recalc";
            MirrorBossMovementHelper.startOrbitPath(this.boss, target, reason);
        }
    }

    @Override
    public void stop() {
        debug("Mirror boss {} orbit goal stop.", this.boss.getUUID());
        this.boss.getNavigation().stop();
        this.boss.setTarget(null);
    }

    private static void debug(String message, Object... args) {
        if (MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info(message, args);
        }
    }

}
