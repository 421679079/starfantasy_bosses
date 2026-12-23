package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.combat.polearm.StaffSweep;
import com.starfantasy.bosses.network.StaffBeamMessage;
import com.starfantasy.bosses.network.StaffBeamMessage.Kind;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffBeamEffects {
    private static final float VISUAL_SCALE = 2;
    private static final float CREST_SCALE = 1.25f;
    private static final int FEATHER_INTERVAL = 3;
    private static final float FADE_TICKS = 1.4f;
    private static final List<StaffBeamMessage> CASTS = new ArrayList<>();
    static final RenderType MATERIAL = StarFantasyBossEffectRenderTypes.pixelFx(
            StarFantasyBossesMod.id("textures/effect/staff_beam.png"));
    private static ClientLevel level;

    public static void receive(StaffBeamMessage beam) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world != level) { CASTS.clear(); level = world; }
        if (world != null && world.dimension().location().equals(beam.dimension())) CASTS.add(beam);
    }

    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() == level) { CASTS.clear(); level = null; }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (CASTS.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (Minecraft.getInstance().level != level) { CASTS.clear(); level = null; return; }
        if (!StarFantasyTranslucentWorldRenderer.shouldDefer()) return;
        var pose = event.getPoseStack();
        long now = level.getGameTime();
        CASTS.removeIf(b -> now - b.start() >= visualTicks(b));
        Vec3 camera = event.getCamera().getPosition();
        for (var b : CASTS) {
            float age = now - b.start() + event.getPartialTick();
            if (age < 0) continue;
            if (b.kind() == Kind.SWEEP) {
                var sweep = new StaffSweep(b.origin(), b.end(), b.form());
                if (age < b.form().sweepTicks + FADE_TICKS) {
                    for (int lane = -2; lane <= 2; lane++)
                        segment(pose, camera, b, age, sweep.source(lane), sweep.endpoint(lane, age));
                }
                if (b.form() == StaffForm.BEAM) sweepFeathers(pose, event.getCamera(), sweep, age, b.color());
            } else segment(pose, camera, b, age, b.origin(), b.end());
        }
    }

    private static int visualTicks(StaffBeamMessage beam) {
        if (beam.kind() != Kind.SWEEP) return beam.sustained() ? 19 : 6;
        return beam.form().sweepTicks + (beam.form() == StaffForm.BEAM ? StaffFieldEffects.FEATHER_TICKS : 2);
    }

    private static void sweepFeathers(PoseStack pose, Camera camera, StaffSweep sweep,
                                      float age, int color) {
        for (int tick = 0; tick <= sweep.form().sweepTicks && tick <= age; tick += FEATHER_INTERVAL) {
            float elapsed = age - tick;
            if (elapsed >= StaffFieldEffects.FEATHER_TICKS) continue;
            for (int lane = -2; lane <= 2; lane++) {
                Vec3 offset = sweep.endpoint(lane, tick).subtract(camera.getPosition());
                double phase = (lane + 2 + tick / FEATHER_INTERVAL * 5) * 2.39996;
                pose.pushPose();
                pose.translate(offset.x, offset.y, offset.z);
                StarFantasyTranslucentWorldRenderer.defer(pose, (p, buffers) ->
                        StaffFieldEffects.feathers(p, buffers, camera.rotation(), color, elapsed, phase, 1));
                pose.popPose();
            }
        }
    }

    private static void segment(PoseStack pose, Vec3 camera, StaffBeamMessage b, float age, Vec3 origin, Vec3 end) {
        Vec3 relative = origin.subtract(camera), direction = end.subtract(origin);
        float length = (float)direction.length();
        if (length < .01f) return;
        pose.pushPose();
        pose.translate(relative.x, relative.y, relative.z);
        alignToBeam(pose, direction);
        StarFantasyTranslucentWorldRenderer.defer(pose, 0, 0, length * .5f,
                (restored, buffers) -> renderCast(restored, buffers.getBuffer(MATERIAL), b, age, length));
        pose.popPose();
    }

    static void alignToBeam(PoseStack pose, Vec3 direction) {
        Vec3 n = direction.normalize();
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(n.x, n.z)));
        pose.mulPose(Axis.XP.rotation((float)-Math.asin(Mth.clamp(n.y, -1, 1))));
    }

    private static void renderCast(PoseStack p, VertexConsumer out, StaffBeamMessage b, float age, float length) {
        boolean sweep = b.kind() == Kind.SWEEP;
        float life = sweep ? b.form().sweepTicks + FADE_TICKS : b.sustained() ? 18 : 5.4f;
        float amp = Mth.clamp(Math.min(.8f + age * .55f,(life-age)/FADE_TICKS),0,1);
        if (amp <= 0) return;
        float radius = (b.sustained() ? .214f : .162f) * amp * VISUAL_SCALE;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        boolean firstPerson = !sweep && !camera.isDetached() && camera.getEntity() != null
                && camera.getEntity().getId() == b.casterId();
        float start = sweep ? 0 : Math.min(.31f * VISUAL_SCALE, length);
        int step = (int)(age*2), frame = Math.min(Math.min(1+step,4+step%2),Math.max(1,Mth.ceil((life-age)*2)-1));
        int color=b.color();
        for (int i=0;i<4;i++) {
            p.pushPose();
            p.mulPose(Axis.ZP.rotationDegrees(i*45));
            ribbon(p, out, radius, start, length, 128+frame*20, 69.5f, color, .94f, firstPerson);
            ribbon(p, out, radius, start, length, 128+frame*20, 74.5f, 0xFFFFFF, .82f, firstPerson);
            p.popPose();
        }
        if (!firstPerson) {
            p.pushPose();
            p.translate(0, 0, start);
            if (sweep) p.scale(amp, amp, amp);
            emitter(p, out, color, b.sustained(), age, amp);
            p.popPose();
        }
        float impact = .24f * VISUAL_SCALE;
        face(p, out, impact, impact, length, 128, 0, 64, 64, color, amp);
        if (sweep) {
            p.pushPose();
            p.translate(0, .08, length - .04);
            p.mulPose(Axis.ZP.rotationDegrees(age * 16));
            float flare = (.61f + .08f * Mth.sin(age * 1.4f)) * amp;
            face(p, out, flare, flare, 0, 128, 0, 64, 64, color, amp);
            face(p, out, flare * .65f, flare * .65f, -.005f, 128, 0, 64, 64, 0xFFFFFF, amp);
            p.popPose();
        }
    }

    static void emitter(PoseStack p, VertexConsumer out, int color, boolean sustained, float age, float amp) {
        float diagonal = CREST_SCALE * (sustained ? .92f : .86f) * (.87f + .13f * Math.min(age / 1.4f, 1));
        p.pushPose();
        p.scale(VISUAL_SCALE, VISUAL_SCALE, VISUAL_SCALE);
        p.pushPose();
        float w = diagonal * 64 / 98, h = diagonal * 64 / 109;
        p.translate(w / 128, 0, 0);
        face(p, out, w, h, 0, 0, 0, 128, 128, color, amp);
        p.popPose();
        float half = diagonal * .5f;
        edge(p, out, 0, half, half, 0, color, amp);
        edge(p, out, half, 0, 0, -half, color, amp);
        edge(p, out, 0, -half, -half, 0, color, amp);
        edge(p, out, -half, 0, 0, half, color, amp);
        float r=.205f*amp;
        p.mulPose(Axis.ZP.rotationDegrees(40+age*5));
        p.mulPose(Axis.YP.rotationDegrees(30));
        p.mulPose(Axis.XP.rotationDegrees(45));
        for (int i=0;i<6;i++) {
            p.pushPose();
            if(i<4) p.mulPose(Axis.YP.rotationDegrees(i*90));
            else p.mulPose(Axis.XP.rotationDegrees(i==4?90:-90));
            face(p, out,r,r,r,164,88,32,32,color,.84f*amp);
            face(p, out,r,r,r+.0005f,128,88,32,32,color,amp);
            face(p, out,r*.47f,r*.47f,r+.001f,164,88,32,32,0xFFFFFF,.96f*amp);
            p.popPose();
        }
        p.popPose();
    }

    private static void edge(PoseStack p, VertexConsumer out, float ax, float ay, float bx, float by, int color, float alpha) {
        vertex(p,out,ax,ay,-.012f,158,69,color,alpha);
        vertex(p,out,bx,by,-.012f,158,69,color,alpha);
        vertex(p,out,bx,by,.012f,158,69,color,alpha);
        vertex(p,out,ax,ay,.012f,158,69,color,alpha);
    }

    private static void ribbon(PoseStack p, VertexConsumer out, float r, float start, float end,
                               int x, float y, int color, float alpha, boolean firstPerson) {
        if (firstPerson) {
            float fade = Math.min(.8f, (end - start) * .5f);
            vertex(p,out,-r,0,start,x+.1f,y,color,0);
            vertex(p,out,r,0,start,x+19.9f,y,color,0);
            start += fade;
            vertex(p,out,r,0,start,x+19.9f,y,color,alpha);
            vertex(p,out,-r,0,start,x+.1f,y,color,alpha);
        }
        vertex(p,out,-r,0,start,x+.1f,y,color,alpha);
        vertex(p,out,r,0,start,x+19.9f,y,color,alpha);
        vertex(p,out,r,0,end,x+19.9f,y,color,alpha);
        vertex(p,out,-r,0,end,x+.1f,y,color,alpha);
    }

    private static void face(PoseStack p, VertexConsumer out,float w,float h,float z,int x,int y,int width,int height,int color,float alpha) {
        vertex(p,out,-w,h,z,x+.01f,y+.01f,color,alpha);
        vertex(p,out,w,h,z,x+width-.01f,y+.01f,color,alpha);
        vertex(p,out,w,-h,z,x+width-.01f,y+height-.01f,color,alpha);
        vertex(p,out,-w,-h,z,x+.01f,y+height-.01f,color,alpha);
    }

    private static void vertex(PoseStack p,VertexConsumer out,float x,float y,float z,float u,float v,int color,float alpha) {
        out.vertex(p.last().pose(),x,y,z).color((color>>16)&255,(color>>8)&255,color&255,(int)(255*alpha))
                .uv(u/256f,v/128f).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
