package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class DeniaArcBladeVisual {
    private static final int SEGMENTS=28;
    private static final double VISUAL_SCALE=2;
    private record RibbonKey(float radius,float width){}
    private static final Map<RibbonKey,float[]> RIBBONS=new HashMap<>();
    public static void render(PoseStack poseStack,MultiBufferSource buffer,Vec3 forward,
                              double slashAngleDegrees,float age,int seed,boolean returning,float alpha) {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D).subtract(forward.scale(forward.y));
        if (up.lengthSqr() <= 1.0E-5D) {
            up = new Vec3(1.0D, 0.0D, 0.0D).subtract(forward.scale(forward.x));
        }
        up = up.normalize();
        Vec3 right = forward.cross(up).normalize();
        if (returning) {
            slashAngleDegrees = 180.0D - slashAngleDegrees;
        }
        double slashAngle = slashAngleDegrees * Mth.DEG_TO_RAD;
        double cos = Math.cos(slashAngle);
        double sin = Math.sin(slashAngle);
        Vec3 slashRight = right.scale(cos).add(up.scale(sin));
        Vec3 slashUp = up.scale(cos).subtract(right.scale(sin));
        Vec3 bladeForward = forward;
        Vec3 bladeTrail = slashRight.scale(-1.0D);

        float pulse = 0.9F + Mth.sin(age * 0.72F + (seed & 31)) * 0.1F;
        VertexConsumer consumer = buffer.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());

        Matrix4f matrix = poseStack.last().pose();

        if (returning) {
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    1.10F, 0.52F, 1.0F, 0.16F, 0.01F, 0.34F * alpha * pulse);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    1.00F, 0.31F, 1.0F, 0.48F, 0.025F, 0.74F * alpha * pulse);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    0.98F, 0.10F, 1.0F, 0.90F, 0.38F, 1.0F * alpha);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    0.80F, 0.15F, 1.0F, 0.25F, 0.01F, 0.46F * alpha * pulse);
        } else {
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    1.10F, 0.48F, 0.08F, 0.28F, 1.0F, 0.22F * alpha * pulse);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    1.00F, 0.28F, 0.10F, 0.62F, 1.0F, 0.62F * alpha * pulse);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    0.98F, 0.085F, 0.78F, 0.96F, 1.0F, 0.96F * alpha);
            renderRibbon(consumer, matrix, bladeTrail, bladeForward, slashUp,
                    0.80F, 0.13F, 0.30F, 0.18F, 1.0F, 0.34F * alpha * pulse);
        }

    }

    private static void renderRibbon(VertexConsumer consumer,Matrix4f matrix,Vec3 forward,Vec3 right,Vec3 up,
                                     float radius,float width,float red,float green,float blue,float alpha) {
        float[] mesh=RIBBONS.computeIfAbsent(new RibbonKey(radius,width),key->{
            var recorder=new MeshRecorder();
            emitRibbon(recorder,new Matrix4f(),new Vec3(0,0,1),new Vec3(1,0,0),new Vec3(0,1,0),
                    key.radius,key.width,1,1,1,1);
            return recorder.vertices();
        });
        var transformed=new Matrix4f(matrix).mul(new Matrix4f(
                (float)right.x,(float)right.y,(float)right.z,0,
                (float)up.x,(float)up.y,(float)up.z,0,
                (float)forward.x,(float)forward.y,(float)forward.z,0,
                0,0,0,1));
        for(int i=0;i<mesh.length;i+=7)
            consumer.vertex(transformed,mesh[i],mesh[i+1],mesh[i+2])
                    .color(red*mesh[i+3],green*mesh[i+4],blue*mesh[i+5],alpha*mesh[i+6]).endVertex();
    }
    private static final class MeshRecorder implements VertexConsumer {
        private final ArrayList<Float> values=new ArrayList<>();
        private float x,y,z,r,g,b,a;
        @Override public MeshRecorder vertex(double x,double y,double z){this.x=(float)x;this.y=(float)y;this.z=(float)z;return this;}
        @Override public MeshRecorder color(float r,float g,float b,float a){this.r=r;this.g=g;this.b=b;this.a=a;return this;}
        @Override public MeshRecorder color(int r,int g,int b,int a){return color(r/255F,g/255F,b/255F,a/255F);}
        @Override public MeshRecorder uv(float u,float v){return this;}
        @Override public MeshRecorder overlayCoords(int u,int v){return this;}
        @Override public MeshRecorder uv2(int u,int v){return this;}
        @Override public MeshRecorder normal(float x,float y,float z){return this;}
        @Override public void endVertex(){values.add(x);values.add(y);values.add(z);values.add(r);values.add(g);values.add(b);values.add(a);}
        @Override public void defaultColor(int r,int g,int b,int a){}
        @Override public void unsetDefaultColor(){}
        float[] vertices(){float[] result=new float[values.size()];for(int i=0;i<result.length;i++)result[i]=values.get(i);return result;}
    }
    private static void emitRibbon(VertexConsumer consumer, Matrix4f matrix,
                                     Vec3 forward, Vec3 right, Vec3 up,
                                     float radiusScale, float baseHalfWidth,
                                     float red, float green, float blue, float alpha) {
        Vec3 thicknessOffset = forward.normalize().scale(0.07D + baseHalfWidth * 0.18D);
        float sideRed = red * 0.72F;
        float sideGreen = green * 0.68F;
        float sideBlue = blue * 0.78F;
        for (int segment = 0; segment < SEGMENTS; segment++) {
            float t0 = segment / (float) SEGMENTS;
            float t1 = (segment + 1) / (float) SEGMENTS;
            Vec3 a0 = ribbonEdge(forward, right, up, t0, radiusScale, baseHalfWidth, -1.0F);
            Vec3 a1 = ribbonEdge(forward, right, up, t1, radiusScale, baseHalfWidth, -1.0F);
            Vec3 b1 = ribbonEdge(forward, right, up, t1, radiusScale, baseHalfWidth, 1.0F);
            Vec3 b0 = ribbonEdge(forward, right, up, t0, radiusScale, baseHalfWidth, 1.0F);
            Vec3 a0Front = a0.add(thicknessOffset);
            Vec3 a1Front = a1.add(thicknessOffset);
            Vec3 b1Front = b1.add(thicknessOffset);
            Vec3 b0Front = b0.add(thicknessOffset);
            Vec3 a0Back = a0.subtract(thicknessOffset);
            Vec3 a1Back = a1.subtract(thicknessOffset);
            Vec3 b1Back = b1.subtract(thicknessOffset);
            Vec3 b0Back = b0.subtract(thicknessOffset);
            float fade0 = edgeFade(t0);
            float fade1 = edgeFade(t1);

            colorQuad(consumer, matrix, a0Front, a1Front, b1Front, b0Front,
                    red, green, blue, alpha * 0.55F, fade0, fade1, fade1, fade0);
            colorQuad(consumer, matrix, b0Back, b1Back, a1Back, a0Back,
                    red, green, blue, alpha * 0.55F, fade0, fade1, fade1, fade0);
            colorQuad(consumer, matrix, a0Back, a1Back, a1Front, a0Front,
                    sideRed, sideGreen, sideBlue, alpha * 0.82F, fade0, fade1, fade1, fade0);
            colorQuad(consumer, matrix, b0Front, b1Front, b1Back, b0Back,
                    sideRed, sideGreen, sideBlue, alpha * 0.82F, fade0, fade1, fade1, fade0);

            if (segment == 0) {
                colorQuad(consumer, matrix, a0Back, b0Back, b0Front, a0Front,
                        sideRed, sideGreen, sideBlue, alpha * 0.82F,
                        fade0, fade0, fade0, fade0);
            }
            if (segment == SEGMENTS - 1) {
                colorQuad(consumer, matrix, a1Front, b1Front, b1Back, a1Back,
                        sideRed, sideGreen, sideBlue, alpha * 0.82F,
                        fade1, fade1, fade1, fade1);
            }
        }
    }

    private static void colorQuad(VertexConsumer consumer, Matrix4f matrix,
                                  Vec3 first, Vec3 second, Vec3 third, Vec3 fourth,
                                  float red, float green, float blue, float alpha,
                                  float firstFade, float secondFade,
                                  float thirdFade, float fourthFade) {
        colorVertex(consumer, matrix, first, red, green, blue, alpha * firstFade);
        colorVertex(consumer, matrix, second, red, green, blue, alpha * secondFade);
        colorVertex(consumer, matrix, third, red, green, blue, alpha * thirdFade);
        colorVertex(consumer, matrix, fourth, red, green, blue, alpha * fourthFade);
    }

    private static Vec3 ribbonEdge(Vec3 forward, Vec3 right, Vec3 up, float t,
                                   float radiusScale, float baseHalfWidth, float side) {
        double angle = Mth.lerp(t, -1.18F, 1.18F);
        double radius = 2.35D * radiusScale * VISUAL_SCALE;
        double x = (Math.cos(angle) - 1.0D) * radius;
        double y = Math.sin(angle) * radius;
        double taper = Math.max(0.04D, Math.sin(Math.PI * t));
        double width = baseHalfWidth * taper * VISUAL_SCALE;
        x += -Math.cos(angle) * width * side;
        y += -Math.sin(angle) * width * side;
        double trail = -0.72D * VISUAL_SCALE * (1.0D - t) * (1.0D - t);
        return right.scale(x).add(up.scale(y)).add(forward.scale(trail));
    }

    private static float edgeFade(float t) {
        return Mth.clamp(Mth.sin(t * Mth.PI) * 1.18F, 0.08F, 1.0F);
    }

    private static void colorVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 point,
                                    float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(red, green, blue, alpha)
                .endVertex();
    }

    private DeniaArcBladeVisual(){}
}
