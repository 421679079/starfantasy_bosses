package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

final class MirrorBossRapidSlashDash {
    private Vec3 direction = Vec3.ZERO;
    private Vec3 startPosition = Vec3.ZERO;
    private int ticksRemaining;
    private int ticksElapsed;
    private double distancePerTick;
    private boolean damageApplied;

    void reset() {
        this.direction = Vec3.ZERO;
        this.startPosition = Vec3.ZERO;
        this.ticksRemaining = 0;
        this.ticksElapsed = 0;
        this.distancePerTick = 0.0D;
        this.damageApplied = false;
    }

    StartResult start(MirrorBossEntity boss, Vec3 horizontalDirection, double distance, int ticks) {
        this.direction = horizontalDirection.lengthSqr() < 1.0E-4D ? Vec3.ZERO : horizontalDirection.normalize();
        this.startPosition = boss.position();
        this.ticksRemaining = Math.max(1, ticks);
        this.ticksElapsed = 0;
        this.distancePerTick = Math.max(0.0D, distance) / this.ticksRemaining;
        this.damageApplied = false;
        return new StartResult(this.direction, this.startPosition, this.ticksRemaining, this.distancePerTick);
    }

    boolean canTick() {
        return this.ticksRemaining > 0 && this.distancePerTick > 0.0D && this.direction.lengthSqr() >= 1.0E-4D;
    }

    Vec3 tick(MirrorBossEntity boss) {
        Vec3 before = boss.position();
        boss.move(MoverType.SELF, this.direction.scale(this.distancePerTick));
        boss.setDeltaMovement(Vec3.ZERO);
        this.ticksRemaining--;
        this.ticksElapsed++;
        return before;
    }

    boolean tryApplyDamage(MirrorBossEntity boss, ServerPlayer target, double damage, double hitWidth,
                           double heightTolerance, MirrorBossSkillConfig.Settings settings, String label) {
        if (this.damageApplied || !this.isTargetInPath(boss, target, hitWidth, heightTolerance)) {
            return false;
        }
        this.damageApplied = SlashBladeCompat.applyMirrorRearDamage(
                boss,
                target,
                damage,
                settings.knockbackHorizontal,
                settings.knockbackVertical,
                settings,
                settings.debugLog,
                label
        );
        return this.damageApplied;
    }

    int ticksRemaining() {
        return this.ticksRemaining;
    }

    int ticksElapsed() {
        return this.ticksElapsed;
    }

    double distancePerTick() {
        return this.distancePerTick;
    }

    private boolean isTargetInPath(MirrorBossEntity boss, ServerPlayer target, double hitWidth, double heightTolerance) {
        Vec3 segment = new Vec3(boss.getX() - this.startPosition.x, 0.0D,
                boss.getZ() - this.startPosition.z);
        double length = segment.length();
        if (length < 1.0E-4D) {
            return false;
        }

        Vec3 toTarget = new Vec3(target.getX() - this.startPosition.x, 0.0D,
                target.getZ() - this.startPosition.z);
        Vec3 normalizedDirection = segment.normalize();
        double projection = toTarget.dot(normalizedDirection);
        if (projection < -0.25D || projection > length + 0.25D) {
            return false;
        }

        Vec3 closest = normalizedDirection.scale(projection);
        double perpendicular = toTarget.subtract(closest).length();
        double vertical = Math.abs(target.getY() - boss.getY());
        return perpendicular <= hitWidth * 0.5D && vertical <= heightTolerance;
    }

    record StartResult(Vec3 direction, Vec3 startPosition, int ticksRemaining, double distancePerTick) {
    }
}
