package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.client.denia.DeniaLaserRenderer;
import com.starfantasy.bosses.entity.denia.DeniaLaserEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormWebEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormWebPattern;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class VoidWormWebRenderer extends EntityRenderer<VoidWormWebEntity> {
    private static final ResourceLocation WHITE_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final float WARNING_WIDTH = 0.03F;
    private static final float BURST_WIDTH = 0.055F;
    private static final float WARNING_ALPHA = 0.32F;
    private static final float BURST_ALPHA = 0.475F;
    private static final float DARK_CORE_ALPHA = 0.72F;
    private static final BeamPalette BLUE_PALETTE = new BeamPalette(0x0054FF, 0x2DADFF, 0x000B24);
    private static final BeamPalette GREEN_WARNING = new BeamPalette(0x20E868, 0x65FF8A, 0x05230C);
    private static final BeamPalette PINK_BURST = new BeamPalette(0xD900C8, 0xF31ACD, 0x240020);

    public VoidWormWebRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(VoidWormWebEntity entity, Frustum frustum,
                                double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ)
                < VoidWormWebEntity.RENDER_DISTANCE * VoidWormWebEntity.RENDER_DISTANCE;
    }

    @Override
    public void render(VoidWormWebEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.age(partialTick);
        if (age >= entity.durationTicks()) {
            return;
        }

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        VertexConsumer glowConsumer = buffer.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        VertexConsumer coreConsumer = buffer.getBuffer(StarFantasyVfxRenderTypes.translucentPositionColor());
        renderChainedNet(entity,age,poseStack,glowConsumer,coreConsumer,camera);
        if(entity.hasTrackingStrike())for(int pass=0;pass<2;pass++)for(int wave=0;wave<3;wave++){
            boolean warning=pass==0&&entity.trackingWarningActive(wave,partialTick);
            boolean burst=pass==1&&entity.trackingBurstActive(wave,partialTick);
            if(warning||burst)renderBlueBeam(entity,partialTick,poseStack,glowConsumer,coreConsumer,camera,buffer,
                    entity.trackingPoint(wave),warning,burst,entity.trackingAge(wave,partialTick),
                    0,entity.burstTick(),VoidWormWebEntity.TRACKING_RADIUS,3F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(VoidWormWebEntity entity) {
        return WHITE_TEXTURE;
    }

    private static void renderChainedNet(VoidWormWebEntity entity,float age,PoseStack pose,
                                        VertexConsumer glow,VertexConsumer core,Camera camera) {
        for(int wave=0;wave<VoidWormWebPattern.WAVES;wave++)for(int group=0;group<entity.groupsPerWave();group++) {
            float localAge=entity.groupAge(age,wave,group);
            boolean warning=VoidWormWebPattern.warningVisible(localAge,entity.warningTicks());
            if(!warning&&!VoidWormWebPattern.burstVisible(localAge,entity.warningTicks()))continue;
            BeamFrame frame=beamFrame(localAge,0,entity.burstTick(),entity.burstTicks());
            BeamPalette palette=warning?GREEN_WARNING:PINK_BURST;
            for(var beam:entity.damageBeams(wave,group))renderLayeredBeam(entity,pose,glow,core,camera,
                    beam.center(),beam.direction(),(float)beam.length(),frame.width()*3,
                    frame.glowAlpha(),frame.shellAlpha(),frame.coreAlpha(),palette);
            for(var beam:entity.decorativeBeams(wave,group))renderLayeredBeam(entity,pose,glow,core,camera,
                    beam.center(),beam.direction(),(float)beam.length(),frame.width()*3,
                    frame.glowAlpha(),frame.shellAlpha(),frame.coreAlpha(),palette);
        }
    }

    private static BeamFrame beamFrame(float age, int startTick, int burstTick, int burstTicks) {
        if (age < startTick || age >= burstTick + burstTicks) {
            return BeamFrame.HIDDEN;
        }

        float localAge = age - startTick;
        float warningPulse = 0.72F + 0.28F * Mth.sin(localAge * 0.34F);
        float burstProgress = Mth.clamp((age - burstTick) / Math.max(1.0F, burstTicks), 0.0F, 1.0F);
        float burstPulse = Mth.sin(burstProgress * Mth.PI);
        float width = WARNING_WIDTH * warningPulse + BURST_WIDTH * burstPulse;
        float warningAlpha = WARNING_ALPHA * warningPulse;
        float glowAlpha = warningAlpha + BURST_ALPHA * burstPulse;
        float coreAlpha = DARK_CORE_ALPHA * burstPulse;
        return new BeamFrame(width, glowAlpha, warningAlpha, coreAlpha);
    }

    private static void renderLayeredBeam(VoidWormWebEntity entity, PoseStack poseStack, VertexConsumer consumer,
                                          VertexConsumer coreConsumer, Camera camera, Vec3 center, Vec3 direction,
                                          float length, float width, float glowAlpha, float shellAlpha,
                                          float coreAlpha, BeamPalette palette) {
        if (direction.lengthSqr() <= 1.0E-6D || length <= 0.0F || width <= 0.0F
                || (glowAlpha <= 0.0F && shellAlpha <= 0.0F && coreAlpha <= 0.0F)) {
            return;
        }

        Vec3 normalized = direction.normalize();
        Vec3 beamRight = cameraFacingRight(entity.position().add(center), normalized, camera.getPosition());
        Matrix4f matrix = poseStack.last().pose();
        renderBeamLayer(consumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 3.8F, width * 1.3F, palette.glowColor(), glowAlpha * 0.58F);
        renderBeamLayer(consumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 1.8F, width * 0.75F, palette.shellColor(), shellAlpha * 0.76F);
        renderBeamLayer(coreConsumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 0.55F, width * 0.28F, palette.coreColor(), coreAlpha);
    }

    private static void renderBlueBeam(VoidWormWebEntity entity,float partial,PoseStack pose,
                                       VertexConsumer glow,VertexConsumer core,Camera camera,MultiBufferSource buffers,
                                       Vec3 point,boolean warning,boolean burst,float age,int startTick,int burstTick,double radius,float warningScale){
        var head=entity.head();
        if(head==null||!warning&&!burst)return;
        Vec3 heading = Vec3.directionFromRotation(head.renderPitch(partial), head.renderYaw(partial));
        Vec3 start = head.getPosition(partial).add(heading.scale(-VoidWormTuning.MODEL_SCALE / 16.0))
                .subtract(entity.position());
        Vec3 end = point.subtract(entity.position());
        Vec3 segment = end.subtract(start);
        if (warning) {
            BeamFrame frame = beamFrame(age, startTick, burstTick,
                    VoidWormWebEntity.BLUE_DURATION);
            renderLayeredBeam(entity, pose, glow, core, camera, start.lerp(end, .5), segment,
                    (float) segment.length(), frame.width() * warningScale,
                    frame.glowAlpha(), frame.shellAlpha(), frame.coreAlpha(), BLUE_PALETTE);
        } else {
            pose.pushPose();
            pose.translate(start.x, start.y, start.z);
            DeniaLaserRenderer.renderFullLengthBurst(age - burstTick,
                    (float) (radius * 2), (float) segment.length(),
                    DeniaLaserEntity.OPAQUE_ALPHA, entity.getId(), segment, pose, buffers);
            pose.popPose();
        }
    }

    static Vec3 cameraFacingRight(Vec3 worldCenter, Vec3 direction, Vec3 cameraPosition) {
        Vec3 view = worldCenter.subtract(cameraPosition);
        Vec3 right = view.cross(direction);
        if (right.lengthSqr() <= 1.0E-6D) {
            right = new Vec3(0.0D, 1.0D, 0.0D).cross(direction);
        }
        if (right.lengthSqr() <= 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        return right.normalize();
    }

    static void renderBeamLayer(VertexConsumer consumer, Matrix4f matrix, Vec3 center,
                                        Vec3 direction, Vec3 right, float halfLength,
                                        float centerWidth, float endWidth, int color, float alpha) {
        if (alpha <= 0.0F || centerWidth <= 0.0F || endWidth <= 0.0F) {
            return;
        }

        Vec3 forwardEnd = center.add(direction.scale(halfLength));
        Vec3 backEnd = center.subtract(direction.scale(halfLength));
        renderTaperedQuad(consumer, matrix, center, forwardEnd, right, centerWidth, endWidth, color, alpha);
        renderTaperedQuad(consumer, matrix, center, backEnd, right, centerWidth, endWidth, color, alpha);
    }

    private static void renderTaperedQuad(VertexConsumer consumer, Matrix4f matrix, Vec3 start, Vec3 end,
                                          Vec3 right, float startWidth, float endWidth,
                                          int color, float alpha) {
        Vec3 startRight = right.scale(startWidth);
        Vec3 endRight = right.scale(endWidth);
        vertex(consumer, matrix, start.add(startRight), color, alpha);
        vertex(consumer, matrix, start.subtract(startRight), color, alpha);
        vertex(consumer, matrix, end.subtract(endRight), color, alpha);
        vertex(consumer, matrix, end.add(endRight), color, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 point, int color, float alpha) {
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        consumer.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(red, green, blue, Mth.clamp(alpha, 0.0F, 1.0F))
                .endVertex();
    }

    private record BeamPalette(int glowColor, int shellColor, int coreColor) {
    }

    private record BeamFrame(float width, float glowAlpha, float shellAlpha, float coreAlpha) {
        private static final BeamFrame HIDDEN = new BeamFrame(0.0F, 0.0F, 0.0F, 0.0F);

        private boolean visible() {
            return this.width > 0.001F
                    && (this.glowAlpha > 0.001F || this.shellAlpha > 0.001F || this.coreAlpha > 0.001F);
        }
    }
}
