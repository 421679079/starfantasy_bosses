package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MirrorBossCenterStarRenderer {
    private static final int MAX_TRAILS = 32;
    private static final Map<Integer, List<Vec3>> TRAILS = new HashMap<>();

    private MirrorBossCenterStarRenderer() {
    }

    public static void renderAttached(LivingEntity owner, int visualEntityId, int tickCount, float partialTick,
                                      PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 entityPosition = interpolatedPosition(owner, partialTick);
        MirrorBossSkillConfig.ComboFly config = MirrorBossSkillConfig.comboFly();
        CenterFrame frame = buildFrame(owner, partialTick);
        Vec3 center = frame.root()
                .add(frame.up().scale(0.08D + config.centerStarYOffset))
                .add(frame.back().scale(-0.18D));
        if (!StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            updateTrail(trailFor(visualEntityId), center, partialTick);
        }
        float[] color = centerStarColor(owner, tickCount + partialTick);
        StarFantasyStarArrowVisualRenderer.renderCenterStar(visualEntityId * 37 + 11, tickCount,
                center.subtract(entityPosition), partialTick,
                Minecraft.getInstance().gameRenderer.getMainCamera(), poseStack, buffer,
                color[0], color[1], color[2], 6.0F, (float) config.centerStarRotationDegreesPerTick);
    }

    public static void renderWorldTrail(Entity entity, float partialTick, PoseStack poseStack,
                                        MultiBufferSource buffer) {
        List<Vec3> trail = TRAILS.get(entity.getId());
        if (trail == null || trail.isEmpty()) {
            return;
        }

        float[] color = centerStarColor(entity, entity.tickCount + partialTick);
        StarFantasyStarArrowVisualRenderer.renderWorldTrail(trail, poseStack, buffer,
                color[0], color[1], color[2], 0.58F, 1.65F);
    }

    public static void clearClientState() {
        TRAILS.clear();
    }

    public static void clearVisualState(int visualEntityId) {
        TRAILS.remove(visualEntityId);
    }

    private static CenterFrame buildFrame(LivingEntity owner, float partialTick) {
        Vec3 ownerPosition = interpolatedPosition(owner, partialTick);
        float yaw = Mth.lerp(partialTick, owner.yRotO, owner.getYRot());
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 back = forward.scale(-1.0D);
        Vec3 root = ownerPosition
                .add(up.scale(owner.getBbHeight() * 0.72D))
                .add(back.scale(0.38D));
        return new CenterFrame(root, up, back);
    }

    private static void updateTrail(List<Vec3> trail, Vec3 current, float partialTick) {
        if (trail.isEmpty()) {
            for (int i = 0; i < MAX_TRAILS; i++) {
                trail.add(current);
            }
            return;
        }

        trail.set(0, current);
        for (int i = trail.size() - 1; i >= 1; i--) {
            Vec3 point = trail.get(i);
            Vec3 previous = trail.get(i - 1);
            if (point.distanceToSqr(previous) < 4.0D) {
                trail.set(i, point.lerp(previous, partialTick));
            } else {
                trail.set(i, previous);
            }
        }
    }

    private static List<Vec3> trailFor(int entityId) {
        return TRAILS.computeIfAbsent(entityId, id -> new ArrayList<>(MAX_TRAILS));
    }

    private static float[] centerStarColor(Entity entity, float age) {
        if (entity instanceof MirrorBossEntity boss) {
            int fixedColor = boss.getMirrorFlightCenterStarFixedColor();
            if (fixedColor >= 0) {
                return new float[]{
                        ((fixedColor >> 16) & 0xFF) / 255.0F,
                        ((fixedColor >> 8) & 0xFF) / 255.0F,
                        (fixedColor & 0xFF) / 255.0F
                };
            }
            int orbitalColorStartTick = boss.getMirrorFlightCenterStarOrbitalColorStartTick();
            if (orbitalColorStartTick >= 0) {
                float colorAge = Math.max(0.0F, age - orbitalColorStartTick);
                int color = MirrorBossOrbitalCannonTuning.animatedColor(colorAge);
                return new float[]{
                        ((color >> 16) & 0xFF) / 255.0F,
                        ((color >> 8) & 0xFF) / 255.0F,
                        (color & 0xFF) / 255.0F
                };
            }
        }
        float hue = (age * 0.0095F) % 1.0F;
        if (hue < 0.0F) {
            hue += 1.0F;
        }
        return hsvToRgb(hue, 0.82F, 1.0F);
    }

    private static float[] hsvToRgb(float hue, float saturation, float value) {
        float h = hue * 6.0F;
        int sector = (int) Math.floor(h);
        float fraction = h - sector;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * fraction);
        float t = value * (1.0F - saturation * (1.0F - fraction));
        return switch (Math.floorMod(sector, 6)) {
            case 0 -> new float[]{value, t, p};
            case 1 -> new float[]{q, value, p};
            case 2 -> new float[]{p, value, t};
            case 3 -> new float[]{p, q, value};
            case 4 -> new float[]{t, p, value};
            default -> new float[]{value, p, q};
        };
    }

    private static Vec3 interpolatedPosition(Entity entity, float partialTick) {
        return new Vec3(
                Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ())
        );
    }

    private record CenterFrame(Vec3 root, Vec3 up, Vec3 back) {
    }
}
