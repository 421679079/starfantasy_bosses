package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.denia.DeniaGoldenScaleEntity;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.Comparator;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class DeniaScaleClientState {
    private static final double SEARCH_RADIUS = 96.0D;

    private DeniaScaleClientState() {
    }

    public static DeniaGoldenScaleEntity activeScale(ClientLevel level, Player player) {
        return nearestScale(level, player, scale -> true);
    }

    static DeniaGoldenScaleEntity slidingScale(ClientLevel level, Player player) {
        if (player == null || !player.isAlive() || player.isCreative() || player.isSpectator()
                || !player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())) {
            return null;
        }
        return nearestScale(level, player, scale -> scale.isSlidingPlayer(player.getUUID()));
    }

    private static DeniaGoldenScaleEntity nearestScale(ClientLevel level, Player player,
            Predicate<DeniaGoldenScaleEntity> matches) {
        if (level == null || player == null) {
            return null;
        }
        AABB bounds = player.getBoundingBox().inflate(SEARCH_RADIUS);
        return level.getEntitiesOfClass(DeniaGoldenScaleEntity.class, bounds,
                        scale -> scale.isAlive() && !scale.isRemoved() && matches.test(scale))
                .stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    public static float rollOffset(ClientLevel level, Player player, float partialTick, float cameraYaw) {
        DeniaGoldenScaleEntity scale = activeScale(level, player);
        return projectedRoll(scale, partialTick, cameraYaw);
    }

    public static float projectedRoll(DeniaGoldenScaleEntity scale, float partialTick, float cameraYaw) {
        if (scale == null) {
            return 0.0F;
        }
        float tiltDegrees = Math.abs(scale.balanceAngle(partialTick));
        if (tiltDegrees <= 0.001F) {
            return 0.0F;
        }

        Vec3 cameraForward = Vec3.directionFromRotation(0.0F, cameraYaw);
        Vec3 cameraRight = new Vec3(cameraForward.z, 0.0D, -cameraForward.x);
        if (cameraRight.lengthSqr() <= 1.0E-6D) {
            return 0.0F;
        }
        cameraRight = cameraRight.normalize();

        double screenRightComponent = Mth.clamp(scale.slideDirection().dot(cameraRight), -1.0D, 1.0D);
        double tiltRadians = Math.toRadians(tiltDegrees);
        double projectedRadians = Math.atan2(
                Math.sin(tiltRadians) * screenRightComponent,
                Math.cos(tiltRadians));
        return -(float) Math.toDegrees(projectedRadians);
    }

    public static void applyCameraAlignedRoll(PoseStack poseStack, Camera camera, float rollDegrees) {
        if (poseStack == null || camera == null || Math.abs(rollDegrees) <= 0.001F) {
            return;
        }
        Vector3f look = camera.getLookVector();
        poseStack.mulPose(new Quaternionf().rotationAxis(
                -rollDegrees * Mth.DEG_TO_RAD,
                look.x(), look.y(), look.z()));
    }

    public static boolean locksMovement(ClientLevel level, Player player) {
        return slidingScale(level, player) != null;
    }
}
