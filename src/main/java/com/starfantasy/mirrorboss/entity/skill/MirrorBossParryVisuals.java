package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossParryVisuals {
    private static final double ANCHOR_FORWARD_DISTANCE = 1.0D;
    private static final double SHADOW_SPAWN_DISTANCE = 3.0D;
    private static final double SHADOW_END_DISTANCE = 1.0D;
    private static final int SHADOW_LIFETIME_TICKS = 20;
    private static final int SHADOW_TELEPORT_DELAY_TICKS = 1;
    private static final int SHADOW_FADE_START_TICK = 10;
    private static final int SHADOW_FADE_TICKS = 10;
    private static final float SHADOW_ALPHA = 0.55F;
    private static final double GUARD_CLASH_SIZE = 3.0D;
    private static final int GUARD_CLASH_SHAKE_TICKS = 10;
    private static final float GUARD_CLASH_SHAKE_INTENSITY = 1.0F;

    private MirrorBossParryVisuals() {
    }

    public static void playFutureCounterParry(MirrorBossEntity boss, ServerPlayer target) {
        if (!(boss.level() instanceof ServerLevel level) || target == null) {
            return;
        }
        Vec3 anchor = anchorPoint(boss, target);
        spawnParryShadow(level, boss, target, anchor, 30.0D);
        spawnParryShadow(level, boss, target, anchor, -30.0D);
        for (int i = 0; i < 4; i++) {
            StarFantasyVfx.guardClash(boss, clashPoint(anchor, target), GUARD_CLASH_SIZE, true);
        }
        level.playSound(null, anchor.x, target.getY() + target.getBbHeight() * 0.65D, anchor.z,
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.45F, 0.7F);
        StarFantasyLibraryNetwork.sendShake(target, GUARD_CLASH_SHAKE_TICKS, GUARD_CLASH_SHAKE_INTENSITY);
    }

    private static void spawnParryShadow(ServerLevel level, MirrorBossEntity boss, ServerPlayer target,
                                         Vec3 anchor, double sideDegrees) {
        Vec3 base = target.position().subtract(anchor);
        Vec3 horizontalBase = new Vec3(base.x, 0.0D, base.z);
        if (horizontalBase.lengthSqr() < 1.0E-4D) {
            horizontalBase = playerLookFallback(target);
        }
        Vec3 lane = MirrorBossMovementHelper.rotateHorizontal(horizontalBase.normalize(), Math.toRadians(sideDegrees));
        Vec3 start = new Vec3(
                anchor.x + lane.x * SHADOW_SPAWN_DISTANCE,
                target.getY(),
                anchor.z + lane.z * SHADOW_SPAWN_DISTANCE
        );
        Vec3 end = new Vec3(
                anchor.x + lane.x * SHADOW_END_DISTANCE,
                target.getY(),
                anchor.z + lane.z * SHADOW_END_DISTANCE
        );
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(anchor.subtract(start));
        float facingYaw = yaw == null ? target.getYRot() : yaw;

        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return;
        }
        shadow.moveTo(start.x, start.y, start.z, facingYaw, 0.0F);
        shadow.configureParryVisualShadow(boss, target, end, facingYaw, SHADOW_LIFETIME_TICKS,
                SHADOW_TELEPORT_DELAY_TICKS, SHADOW_FADE_START_TICK, SHADOW_FADE_TICKS, SHADOW_ALPHA);
        if (!level.addFreshEntity(shadow)) {
            return;
        }
        shadow.syncMirrorAppearanceFrom(target);
        shadow.faceMirrorYaw(facingYaw, "parry_visual_spawn");
        SlashBladeCompat.playMirrorComboAnimation(shadow, new net.minecraft.resources.ResourceLocation("slashblade", "combo_c"), true);
    }

    private static Vec3 anchorPoint(MirrorBossEntity boss, ServerPlayer target) {
        Vec3 forward = boss.position().subtract(target.position());
        Vec3 horizontal = new Vec3(forward.x, 0.0D, forward.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = playerLookFallback(target);
        }
        return target.position().add(horizontal.normalize().scale(ANCHOR_FORWARD_DISTANCE));
    }

    private static Vec3 clashPoint(Vec3 anchor, ServerPlayer target) {
        return new Vec3(anchor.x, target.getY() + target.getBbHeight() * 0.65D, anchor.z);
    }

    private static Vec3 playerLookFallback(ServerPlayer target) {
        Vec3 look = target.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return horizontal.normalize();
    }
}
