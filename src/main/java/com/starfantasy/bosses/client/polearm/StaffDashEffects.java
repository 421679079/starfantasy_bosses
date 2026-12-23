package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.polearm.StaffDash;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffDashEffects {
    private static final int[] COLORS = {0xff648e,0xffb438,0xffe229,0x81ff9f,0x42e8ff,0x849cff,0xd98cff,0xff78df};
    private static final Map<Player, Trail> TRAILS = new WeakHashMap<>();

    private record Spark(Vec3 origin, Vec3 velocity, float birth, float life, float radius, float spin, int color, boolean mote) {}
    private static final class Trail {
        final long start;
        final Random random;
        final ArrayList<Spark> sparks = new ArrayList<>();
        float next = 1.5f, lastAge;
        Vec3 lastTip;

        Trail(long start) {
            this.start = start;
            random = new Random(start);
        }

        void emit(float age, Vec3 tip, Vec3 heading) {
            if (lastTip == null) {
                lastTip = tip;
                next = Math.max(next, age);
                lastAge = age;
            }
            for (; next <= age && next < StaffDash.TICKS; next += 1f/12) {
                float t = Mth.clamp((next-lastAge)/Math.max(.001f,age-lastAge),0,1);
                Vec3 origin = lastTip.lerp(tip, t);
                for (int i=0;i<2;i++) {
                    float a = random.nextFloat()*Mth.TWO_PI, spread = .03f + random.nextFloat()*(i==0?.1f:.16f);
                    Vec3 velocity = heading.scale(-(.13 + random.nextFloat()*.24)).add(
                            -heading.z*Mth.cos(a)*spread, .022 + Mth.sin(a)*spread, heading.x*Mth.cos(a)*spread);
                    float size = i==1 ? .056f : (random.nextInt(6)==0 ? .13f : .05f) + random.nextFloat()*.064f;
                    sparks.add(new Spark(origin, velocity, next, Math.min(StaffDash.ANIMATION_TICKS-next, 7+5*random.nextFloat()),
                            size, random.nextFloat()*.48f-.24f, COLORS[random.nextInt(COLORS.length)], i==1));
                }
            }
            lastTip = tip;
            lastAge = age;
        }
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) TRAILS.clear();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !StarFantasyTranslucentWorldRenderer.shouldDefer()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick();
        var camera = event.getCamera();
        for (var actor : mc.level.players()) {
            var flight = StaffDash.get(actor);
            Trail trail = TRAILS.get(actor);
            if (flight == null && trail == null) continue;
            boolean flying = flight != null && flight.travelling(actor);
            if (flying && (trail == null || trail.start != flight.start)) {
                trail = new Trail(flight.start);
                TRAILS.put(actor, trail);
            }
            if (trail == null) continue;
            float age = mc.level.getGameTime() - trail.start + partial;
            if (age >= StaffDash.ANIMATION_TICKS || actor.isRemoved()) {
                TRAILS.remove(actor);
                continue;
            }
            if (age < 1.5f || actor.isInvisibleTo(mc.player)
                    || actor == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) continue;
            if (flying) {
                var frame = PolearmAnimation.frame(actor, partial, false);
                if (frame != null && StaffDash.MOTION.equals(frame.id())) {
                    var prop = frame.joint("weapon");
                    var cap = new Vector3f(0,0,23.5f).rotate(prop.rot()).add(prop.pos()).div(16);
                    Vec3 forward = flight.forward;
                    double side = actor.getMainArm() == HumanoidArm.LEFT ? -cap.x : cap.x;
                    Vec3 tip = actor.getPosition(partial).subtract(forward.scale(cap.z))
                            .add(-forward.z*side,cap.y,forward.x*side);
                    trail.emit(age, tip, forward);
                }
            }
            if (trail.sparks.isEmpty() || camera.getPosition().distanceToSqr(actor.position()) > 96*96) continue;
            var frameTrail = trail;
            var eye = camera.getPosition();
            var origin = actor.position().subtract(eye);
            StarFantasyTranslucentWorldRenderer.defer(event.getPoseStack(), (float)origin.x, (float)origin.y, (float)origin.z,
                    (p,b) -> draw(p,b.getBuffer(StaffStarSprite.TEXTURE),frameTrail,age,eye,camera.rotation(),flying));
        }
    }

    private static void draw(PoseStack p, VertexConsumer out, Trail trail, float age, Vec3 eye, Quaternionf camera, boolean emitting) {
        if (emitting) {
            Vec3 at = trail.lastTip.subtract(eye);
            p.pushPose();
            p.translate(at.x, at.y, at.z);
            p.mulPose(camera);
            StaffStarSprite.mote(p,out,.18f,0xffedff,.88f);
            p.popPose();
        }
        for (Spark s : trail.sparks) {
            float t=age-s.birth, u=t/s.life;
            if (u<0 || u>=1) continue;
            Vec3 point=s.origin.subtract(eye).add(s.velocity.scale(t)).add(0,-.0032*t*t,0);
            float alpha=1-VanillaSpearPose.ease(.55f,1,u);
            float r=s.radius*(.48f+.52f*VanillaSpearPose.ease(0,1,t))*(1-.35f*u);
            p.pushPose();
            p.translate(point.x, point.y, point.z);
            p.mulPose(camera);
            p.mulPose(Axis.ZP.rotation(t*s.spin));
            if (s.mote) StaffStarSprite.mote(p,out,r,s.color,alpha);
            else StaffStarSprite.star(p,out,r,s.color,0xffffff,alpha);
            p.popPose();
        }
    }

    private StaffDashEffects() {}
}
