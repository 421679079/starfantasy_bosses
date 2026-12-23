package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaSpaceRiftEntity;
import java.io.IOException;
import java.util.Comparator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class DeniaSpaceRiftScreenEffects {
    private static final double SEARCH_RADIUS = 512.0D;
    private static DeniaSpaceRiftPostEffectChain riftChain;
    private static boolean postChainLoadFailed;

    private DeniaSpaceRiftScreenEffects() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !ensurePostChain()) {
            return;
        }
        level.getEntitiesOfClass(DeniaSpaceRiftEntity.class,minecraft.player.getBoundingBox().inflate(SEARCH_RADIUS),
                        rift->rift.slashOnly()&&!rift.isRemoved()&&rift.open(event.getPartialTick())>.001F)
                .stream().sorted(Comparator.comparingDouble(rift->rift.distanceToSqr(event.getCamera().getPosition())))
                .limit(8).forEach(rift->{
                    var projection=projectToScreen(minecraft,rift,event.getPartialTick(),event.getProjectionMatrix());
                    if(projection!=null)applyRift(minecraft,projection,true,rift.reverse()?-1:1);
                });
        var support=com.starfantasy.bosses.client.voidworm.VoidWormSupportClient.scene();
        float supportAge=com.starfantasy.bosses.client.voidworm.VoidWormSupportClient.age(event.getPartialTick());
        if(support!=null&&supportAge>=support.timing().CUT
                &&supportAge<support.timing().CLOCK_END) {
            Vec3 right=com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.right(support.outward());
            Vec3 diagonal=right.scale(24).add(0,20,0);
            var a=projectPoint(minecraft,support.clock().subtract(diagonal),event.getProjectionMatrix());
            var b=projectPoint(minecraft,support.clock().add(diagonal),event.getProjectionMatrix());
            var c=projectPoint(minecraft,support.clock(),event.getProjectionMatrix());
            if(a!=null&&b!=null&&c!=null) {
                float age=supportAge-support.timing().CUT;
                float open=support.timing().riftOpen(supportAge);
                applyRift(minecraft,new RiftProjection(a.x(),a.y(),b.x(),b.y(),c.x(),c.y(),open,open,-.052F*open,1-Mth.clamp(age/5,0,1)));
            }
            return;
        }

        float partialTick = event.getPartialTick();
        AABB searchArea = minecraft.player.getBoundingBox().inflate(SEARCH_RADIUS);
        DeniaSpaceRiftEntity rift = level.getEntitiesOfClass(DeniaSpaceRiftEntity.class, searchArea,
                        entity -> !entity.slashOnly() && !entity.isRemoved() && entity.open(partialTick) > 0.001F)
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(
                        minecraft.gameRenderer.getMainCamera().getPosition())))
                .orElse(null);
        if (rift == null) {
            return;
        }

        RiftProjection projection = projectToScreen(minecraft, rift, partialTick,
                event.getProjectionMatrix());
        if (projection != null) {
            applyRift(minecraft, projection);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static RiftProjection projectToScreen(Minecraft minecraft, DeniaSpaceRiftEntity rift,
                                                   float partialTick, Matrix4f projectionMatrix) {
        ProjectedPoint start = projectPoint(minecraft, rift.startPoint(), projectionMatrix);
        ProjectedPoint end = projectPoint(minecraft, rift.endPoint(), projectionMatrix);
        ProjectedPoint center = projectPoint(minecraft, rift.position(), projectionMatrix);
        if (start == null || end == null || center == null) {
            return null;
        }

        float screenLength = Mth.sqrt(Mth.square(end.x() - start.x())
                + Mth.square(end.y() - start.y()));
        if (screenLength < 0.025F) {
            return null;
        }
        float margin = 2.0F;
        if ((start.x() < -margin && end.x() < -margin)
                || (start.x() > 1.0F + margin && end.x() > 1.0F + margin)
                || (start.y() < -margin && end.y() < -margin)
                || (start.y() > 1.0F + margin && end.y() > 1.0F + margin)) {
            return null;
        }

        float open = rift.open(partialTick);
        float flash = rift.openingFlash(partialTick);
        float strength = rift.slashOnly()?0:open * (0.052F + flash * 0.026F);
        return new RiftProjection(start.x(), start.y(), end.x(), end.y(), center.x(), center.y(),
                rift.reveal(partialTick), open, strength, flash);
    }

    private static ProjectedPoint projectPoint(Minecraft minecraft, Vec3 worldPoint,
                                                Matrix4f projectionMatrix) {
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 relative = worldPoint.subtract(camera.getPosition());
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
        float projectionX = Math.abs(projectionMatrix.m00());
        float projectionY = Math.abs(projectionMatrix.m11());
        if (!Float.isFinite(projectionX) || !Float.isFinite(projectionY)
                || projectionX < 1.0E-4F || projectionY < 1.0E-4F) {
            float aspect = width / (float) height;
            float fovDegrees = Mth.clamp(minecraft.options.fov().get().floatValue(), 30.0F, 110.0F);
            float tanHalfFov = (float) Math.tan(fovDegrees * Mth.DEG_TO_RAD * 0.5F);
            projectionX = 1.0F / Math.max(tanHalfFov * aspect, 1.0E-4F);
            projectionY = 1.0F / Math.max(tanHalfFov, 1.0E-4F);
        }
        float ndcX = -view.x() * projectionX / depth;
        float ndcY = view.y() * projectionY / depth;
        return new ProjectedPoint(0.5F + ndcX * 0.5F, 0.5F + ndcY * 0.5F);
    }

    private static void applyRift(Minecraft minecraft, RiftProjection projection) {
        applyRift(minecraft,projection,false,0);
    }

    private static void applyRift(Minecraft minecraft, RiftProjection projection,boolean slashOnly,float sweep) {
        if (riftChain == null) {
            return;
        }
        EffectInstance shader = riftChain.getMainShader();
        if (shader == null) {
            return;
        }
        shader.safeGetUniform("Resolution").set((float) minecraft.getWindow().getWidth(),
                (float) minecraft.getWindow().getHeight());
        shader.safeGetUniform("RiftStart").set(projection.startX(), projection.startY());
        shader.safeGetUniform("RiftEnd").set(projection.endX(), projection.endY());
        shader.safeGetUniform("RiftCenter").set(projection.centerX(), projection.centerY());
        shader.safeGetUniform("Reveal").set(projection.reveal());
        shader.safeGetUniform("Open").set(projection.open());
        shader.safeGetUniform("Strength").set(projection.strength());
        shader.safeGetUniform("Flash").set(projection.flash());
        shader.safeGetUniform("SlashOnly").set(slashOnly?1F:0F);
        shader.safeGetUniform("Sweep").set(sweep);
        riftChain.processAndRestore(0.0F);
    }

    private static boolean ensurePostChain() {
        if (postChainLoadFailed) {
            return false;
        }
        if (riftChain != null) {
            return true;
        }
        try {
            riftChain = new DeniaSpaceRiftPostEffectChain(
                    StarFantasyBossesMod.id("shaders/post/space_rift_split.json"));
            return true;
        } catch (IOException | RuntimeException exception) {
            postChainLoadFailed = true;
            StarFantasyBossesMod.LOGGER.error("Failed to load Denia space-rift post effect.", exception);
            return false;
        }
    }

    private static void clear() {
        if (riftChain != null) {
            riftChain.close();
            riftChain = null;
        }
        postChainLoadFailed = false;
    }

    private record ProjectedPoint(float x, float y) {
    }

    private record RiftProjection(float startX, float startY, float endX, float endY,
                                  float centerX, float centerY,
                                  float reveal, float open, float strength, float flash) {
    }
}
