package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaBlackHoleEntity;
import java.io.IOException;
import java.util.Comparator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class DeniaBlackHoleScreenEffects {
    private static final double SEARCH_RADIUS = 128.0D;
    private static DeniaBlackHolePostEffectChain lensChain;
    private static boolean postChainLoadFailed;

    private DeniaBlackHoleScreenEffects() {
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !ensurePostChain()) {
            return;
        }

        float partialTick = event.getPartialTick();
        AABB searchArea = minecraft.player.getBoundingBox().inflate(SEARCH_RADIUS);
        var execution=level.getEntitiesOfClass(com.starfantasy.bosses.entity.voidworm.VoidWormExecutionEntity.class,
                        searchArea.inflate(384),e->!e.isRemoved()&&e.radius(partialTick)>.015F).stream()
                .min(Comparator.comparingDouble(e->e.center(partialTick).distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition()))).orElse(null);
        if(execution!=null) {
            var projection=projectToScreen(minecraft,execution.center(partialTick),execution.radius(partialTick),1,1,execution.age(partialTick));
            if(projection!=null)applyLens(minecraft,projection,0,0);
            return;
        }
        DeniaBlackHoleEntity blackHole = level.getEntitiesOfClass(DeniaBlackHoleEntity.class, searchArea,
                        entity -> !entity.isRemoved()
                                && entity.hasGravityLens()
                                && entity.visualScale(partialTick) > 0.015F
                                && entity.visualAlpha(partialTick) > 0.015F)
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(minecraft.gameRenderer.getMainCamera()
                        .getPosition())))
                .orElse(null);
        if (blackHole == null) {
            var wormhole = level.getEntitiesOfClass(com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity.class,
                            searchArea.inflate(128), entity -> entity.hasLens() && !entity.isRemoved() && entity.radius(partialTick) > 0.015F)
                    .stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition())))
                    .orElse(null);
            var blast = level.getEntitiesOfClass(com.starfantasy.bosses.entity.voidworm.VoidWormElectromagneticBlastEntity.class,
                            searchArea.inflate(128), entity -> !entity.isRemoved() && entity.radius(partialTick) > .015F)
                    .stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition())))
                    .orElse(null);
            if (blast != null && (wormhole == null || blast.distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition())
                    < wormhole.distanceToSqr(minecraft.gameRenderer.getMainCamera().getPosition()))) {
                LensProjection projection = projectToScreen(minecraft, blast.position(), blast.radius(partialTick),
                        1.0F, blast.fade(partialTick), blast.age(partialTick));
                if (projection != null) applyLens(minecraft, projection, 0.0F, 0.0F);
                return;
            }
            if (wormhole != null) {
                LensProjection projection = projectToScreen(minecraft, wormhole.position(), wormhole.radius(partialTick),
                        1.0F, 1.0F, wormhole.age(partialTick));
                if (projection != null) applyLens(minecraft, projection, 0.0F);
            }
            return;
        }

        LensProjection projection = projectToScreen(minecraft, blackHole, partialTick);
        if (projection == null) {
            return;
        }
        applyLens(minecraft, projection);
    }

    public static void clear() {
        if (lensChain != null) {
            lensChain.close();
            lensChain = null;
        }
        postChainLoadFailed = false;
    }

    private static LensProjection projectToScreen(Minecraft minecraft, DeniaBlackHoleEntity blackHole,
                                                   float partialTick) {
        return projectToScreen(minecraft, blackHole.visualCenter(partialTick),
                DeniaBlackHoleEntity.BASE_VISUAL_RADIUS * blackHole.visualScale(partialTick),
                blackHole.visualScale(partialTick), blackHole.visualAlpha(partialTick),
                blackHole.tickCount + partialTick + (blackHole.visualSeed() & 255));
    }

    private static LensProjection projectToScreen(Minecraft minecraft, Vec3 center, float worldLensRadius,
                                                   float visualScale, float visualAlpha, float time) {
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 relative = center.subtract(camera.getPosition());
        Vector3f view = new Vector3f((float) relative.x, (float) relative.y, (float) relative.z);
        view.rotate(new Quaternionf(camera.rotation()).conjugate());
        float depth = view.z();
        if (depth <= 0.08F) {
            return null;
        }

        int width = minecraft.getWindow().getWidth();
        int height = minecraft.getWindow().getHeight();
        if (width <= 0 || height <= 0) {
            return null;
        }
        float aspect = width / (float) height;
        float fovDegrees = Mth.clamp(minecraft.options.fov().get().floatValue(), 30.0F, 110.0F);
        float tanHalfFov = (float) Math.tan(fovDegrees * Mth.DEG_TO_RAD * 0.5F);
        float ndcX = -view.x() / Math.max(depth * tanHalfFov * aspect, 1.0E-4F);
        float ndcY = view.y() / Math.max(depth * tanHalfFov, 1.0E-4F);
        float centerX = 0.5F + ndcX * 0.5F;
        float centerY = 0.5F + ndcY * 0.5F;

        float radius = Mth.clamp(worldLensRadius / Math.max(depth * tanHalfFov, 1.0E-4F) * 0.5F,
                0.008F, 0.32F);
        float margin = radius * 2.8F;
        if (centerX < -margin || centerX > 1.0F + margin
                || centerY < -margin || centerY > 1.0F + margin) {
            return null;
        }
        float strength = Mth.clamp((0.012F + radius * 0.34F) * visualScale, 0.008F, 0.07F)
                * visualAlpha;
        return new LensProjection(centerX, centerY, radius, strength,
                time);
    }

    private static void applyLens(Minecraft minecraft, LensProjection projection) {
        applyLens(minecraft, projection, 1.0F);
    }

    private static void applyLens(Minecraft minecraft, LensProjection projection, float horizonOpacity) {
        applyLens(minecraft, projection, horizonOpacity, .24F);
    }

    private static void applyLens(Minecraft minecraft, LensProjection projection, float horizonOpacity, float dispersion) {
        if (lensChain == null) {
            return;
        }
        EffectInstance shader = lensChain.getMainShader();
        if (shader == null) {
            return;
        }
        shader.safeGetUniform("Resolution").set((float) minecraft.getWindow().getWidth(),
                (float) minecraft.getWindow().getHeight());
        shader.safeGetUniform("Center").set(projection.centerX(), projection.centerY());
        shader.safeGetUniform("Radius").set(projection.radius());
        shader.safeGetUniform("Strength").set(projection.strength());
        shader.safeGetUniform("Time").set(projection.time() / 20.0F);
        shader.safeGetUniform("HorizonOpacity").set(horizonOpacity);
        shader.safeGetUniform("Dispersion").set(dispersion);
        lensChain.processAndRestore(0.0F);
    }

    private static boolean ensurePostChain() {
        if (postChainLoadFailed) {
            return false;
        }
        if (lensChain != null) {
            return true;
        }
        try {
            lensChain = new DeniaBlackHolePostEffectChain(
                    StarFantasyBossesMod.id("shaders/post/denia_black_hole_lens.json"));
            return true;
        } catch (IOException | RuntimeException exception) {
            postChainLoadFailed = true;
            StarFantasyBossesMod.LOGGER.error("Failed to load Denia black-hole lens post effect.", exception);
            return false;
        }
    }

    private record LensProjection(float centerX, float centerY, float radius, float strength, float time) {
    }
}
