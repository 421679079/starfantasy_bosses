package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.combat.polearm.StaffRain;
import com.starfantasy.bosses.network.PolearmNetwork;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffRainEffects {
    private static final float HEIGHT = 5.9f;
    private static final float EMISSION_RADIUS = StaffRain.RADIUS * .8f;
    private static final float COLUMN_HALF_WIDTH = StaffRain.RADIUS * .5f;
    private static final float BOLT_SCALE = 2f;
    private static final float LARGE_HALF_SIZE = .34f * BOLT_SCALE;
    private static final float SMALL_HALF_SIZE = .23f * BOLT_SCALE;
    private static final float BOLT_PADDING = LARGE_HALF_SIZE * Mth.sqrt(2f);
    private static final float RENDER_RADIUS = Math.max(StaffRain.RADIUS + Math.max(1f, BOLT_PADDING), COLUMN_HALF_WIDTH + 2.2f);
    private static final int PER_ROUND = 17;
    private static final RenderType FIELD = StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id("textures/effect/staff_rain.png"));
    private static final RenderType STAR = StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyStarArrowVisualRenderer.starTexture());
    private static final Map<UUID, PolearmNetwork.Motion> active = new HashMap<>();
    private static ClientLevel level;

    private record Bolt(Vec3 from, Vec3 to, float launch, float flight, boolean large) {}
    private static final Bolt[] bolts = makeBolts();

    private static Bolt[] makeBolts() {
        var random = new Random(62384);
        var result = new Bolt[4 * PER_ROUND];
        for (int i = 0; i < result.length; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double r = Math.sqrt(random.nextDouble()) * EMISSION_RADIUS;
            Vec3 from = new Vec3(Math.cos(angle) * r, HEIGHT, Math.sin(angle) * r);
            angle += (random.nextDouble() - .5) * 2.7;
            r = Math.sqrt(random.nextDouble()) * StaffRain.RADIUS;
            Vec3 to = new Vec3(Math.cos(angle) * r, .045, Math.sin(angle) * r);
            int slot = i % PER_ROUND;
            float launch = (i / PER_ROUND) * StaffRain.ROUND_TICKS + .24f + (slot + random.nextFloat() * .75f) * 7.56f / PER_ROUND;
            float flight = slot == 0 ? StaffRain.FIRST_HIT - (launch % StaffRain.ROUND_TICKS) : 3.6f + random.nextFloat() * 2.1f;
            flight = Math.max(StaffRain.FIRST_HIT - launch, flight);
            result[i] = new Bolt(from, to, launch, flight, slot % 4 == 0);
        }
        return result;
    }

    static void receive(PolearmNetwork.Motion motion) {
        var world = Minecraft.getInstance().level;
        if (world != level) { active.clear(); level = world; }
        if (motion.rain() != null) {
            active.put(motion.player(), motion);
            return;
        }
        var previous = active.get(motion.player());
        if (previous != null && (!previous.comboId().equals("staff_combo_b_end")
                || motion.start() < previous.start() + StaffRain.FINISH_HIT)) active.remove(motion.player());
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == level) { active.clear(); level = null; }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || active.isEmpty()
                || !StarFantasyTranslucentWorldRenderer.shouldDefer() || level == null) return;
        long now = level.getGameTime();
        var camera = event.getCamera();
        var iter = active.values().iterator();
        while (iter.hasNext()) {
            var motion = iter.next();
            if (now > motion.start() + motion.duration() + 2) { iter.remove(); continue; }
            var field = motion.rain();
            boolean end = motion.comboId().equals("staff_combo_b_end");
            float age = (now - field.firstLoop()) + event.getPartialTick();
            float endAge = end ? (now - motion.start()) + event.getPartialTick() : -1;
            if (age < 0 || endAge > 25) continue;
            int rounds = Mth.clamp((int)((motion.start() - field.firstLoop()) / StaffRain.ROUND_TICKS) + (end ? 0 : 1), 1, 4);
            var center = field.center();
            var bounds = new AABB(center, center.add(0, HEIGHT, 0)).inflate(RENDER_RADIUS, BOLT_PADDING, RENDER_RADIUS);
            if (!event.getFrustum().isVisible(bounds)) continue;
            var offset = center.subtract(camera.getPosition());
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            var eye = camera.getPosition().subtract(center);
            StarFantasyTranslucentWorldRenderer.defer(pose, 0, HEIGHT / 2, 0, (stack, buffers) ->
                    draw(stack, buffers, age, endAge, rounds, field, eye, camera.rotation()));
            pose.popPose();
        }
    }

    private static void draw(PoseStack p, MultiBufferSource buffers, float age, float endAge, int rounds,
                             PolearmNetwork.RainField field, Vec3 eye, Quaternionf camera) {
        int color = field.color();
        var out = buffers.getBuffer(FIELD);
        float close = 1 - .24f * smooth(12.8f, 21.8f, endAge);
        float open = smooth(0, 2.6f, age) * (1 - smooth(11.2f, 21.8f, endAge));
        float radius = StaffRain.RADIUS * (.14f + .86f * smooth(0, 2.9f, age)) * close;
        if (open > 0) {
            p.pushPose();
            p.translate(0, HEIGHT, 0);
            p.mulPose(Axis.YP.rotationDegrees(age * 1.78f));
            p.mulPose(Axis.XP.rotationDegrees(90));
            quad(p,out,-radius,-radius,radius,radius,0,0,80/128f,80/256f,color,open);
            p.translate(0,0,.045);
            quad(p,out,-radius,-radius,radius,radius,0,0,80/128f,80/256f,0xffffff,.36f*open);
            p.popPose();
        }
        for (int i = 0; i < rounds * PER_ROUND; i++) {
            var bolt = bolts[i];
            float t = age - bolt.launch;
            if (t < 0 || t > bolt.flight + 8) continue;
            if (t < bolt.flight) {
                float f = travel(t / bolt.flight);
                Vec3 head = bolt.from.lerp(bolt.to, f);
                Vec3 tail = bolt.from.lerp(bolt.to, Math.max(0, f - BOLT_SCALE * (bolt.large ? .44f : .31f)));
                ribbon(p,out,tail,head,eye,BOLT_SCALE * (bolt.large ? .065 : .04),color);
            } else {
                float u = (t - bolt.flight) / 8;
                sparks(p,out,bolt.to,u,i,7,.85f,color,camera);
            }
        }
        if (endAge > 0) column(p,out,endAge,color);
        out = buffers.getBuffer(STAR);
        for (int i = 0; i < rounds * PER_ROUND; i++) {
            var bolt = bolts[i];
            float t = age - bolt.launch;
            if (t < 0 || t >= bolt.flight) continue;
            Vec3 head = bolt.from.lerp(bolt.to,travel(t / bolt.flight));
            float size = bolt.large ? LARGE_HALF_SIZE : SMALL_HALF_SIZE;
            p.pushPose();
            p.translate(head.x,head.y,head.z);
            p.mulPose(camera);
            p.mulPose(Axis.ZP.rotationDegrees(t*22+i*13));
            quad(p,out,-size,-size,size,size,0,0,1,1,color,1);
            quad(p,out,-size*.48f,-size*.48f,size*.48f,size*.48f,0,0,1,1,0xffffff,.9f);
            p.popPose();
        }
        if (endAge >= StaffRain.FINISH_HIT && endAge < StaffRain.FINISH_HIT + 18) {
            float u = (endAge - StaffRain.FINISH_HIT) / 18;
            sparks(p,buffers.getBuffer(FIELD),Vec3.ZERO,u,37,48,2.1f,color,camera);
        }
        if (field.form() == StaffForm.BEAM) {
            int finish = StaffRain.finishTick(rounds);
            for (int hit = StaffRain.FIRST_HIT; hit < finish && hit <= age; hit += StaffRain.PULSE_INTERVAL) {
                int index = (hit - StaffRain.FIRST_HIT) / StaffRain.PULSE_INTERVAL;
                StaffFieldEffects.feathers(p, buffers, camera, color, age - hit, .30 + index * 2.39996, 1);
            }
            if (endAge >= StaffRain.FINISH_HIT)
                StaffFieldEffects.feathers(p, buffers, camera, color, endAge - StaffRain.FINISH_HIT, .15, 4);
        }
    }

    private static float smooth(float start, float end, float time) {
        float u = Mth.clamp((time-start)/(end-start),0,1);
        return u*u*(3-2*u);
    }

    private static float travel(float t) { return .26f*t + .74f*(float)Math.pow(t,1.42); }

    private static void ribbon(PoseStack p, VertexConsumer out, Vec3 tail, Vec3 head, Vec3 eye, double width, int color) {
        Vec3 side = head.subtract(tail).cross(eye.subtract(head)).normalize().scale(width);
        Vec3 tip = side.scale(.16);
        point(p,out,tail.subtract(tip),color,.10f);
        point(p,out,tail.add(tip),color,.10f);
        point(p,out,head.add(side),color,.56f);
        point(p,out,head.subtract(side),color,.56f);
    }

    private static void sparks(PoseStack p, VertexConsumer out, Vec3 origin, float u, int seed, int count,
                               float spread, int color, Quaternionf camera) {
        for (int j=0; j<count; j++) {
            double angle = j*2.39996 + seed*1.82;
            double r = spread*(.38+.62*(.5+.5*Math.sin(j*17.1+seed)))*u + (count>7 ? COLUMN_HALF_WIDTH : 0);
            float size=(j%3==0 ? .045f : .029f)*(1-u*.65f);
            p.pushPose();
            p.translate(origin.x+Math.cos(angle)*r,origin.y+.05+spread*(2.4+.7*Math.cos(j))*u*(1-u),origin.z+Math.sin(angle)*r);
            p.mulPose(camera);
            solid(p,out,-size,-size,size,size,j%3==0?0xffffff:color,1-u);
            p.popPose();
        }
    }

    private static void column(PoseStack p, VertexConsumer out, float age, int color) {
        float drop = smooth(.8f,StaffRain.FINISH_HIT,age);
        float life = smooth(.6f,1.9f,age)*(1-smooth(11.8f,20.4f,age));
        float half = COLUMN_HALF_WIDTH * (1 - .0676f * (1 - drop)) * (1 - .24f * smooth(11.8f,20.4f,age));
        float bottom = Mth.lerp(drop,HEIGHT,.045f);
        if (life>0 && bottom<HEIGHT) {
            float v=(96+(64-((int)age*4)%64))/256f;
            for (int i=0;i<4;i++) {
                p.pushPose();
                p.mulPose(Axis.YP.rotationDegrees(i*90));
                p.translate(0,0,half);
                quad(p,out,-half,bottom,half,HEIGHT,0,v,.5f,v+.25f,color,life);
                solid(p,out,-half,bottom,-half+.041f,HEIGHT,0xffffff,life*.81f);
                solid(p,out,-half,HEIGHT-.095f,half,HEIGHT,color,life*.85f);
                solid(p,out,-half,bottom,half,bottom+.09f,0xffffff,life*.72f);
                p.popPose();
            }
            floor(p,out,half,bottom,color,life*.19f);
        }
        if (age>=StaffRain.FINISH_HIT) {
            float u=(age-StaffRain.FINISH_HIT)/15f;
            if (u<1) {
                float r=COLUMN_HALF_WIDTH + 2.02f * (1 - (float)Math.exp(-3*u));
                groundRing(p,out,r,.14f-.09f*u,.052f,color,1-u);
                groundRing(p,out,r*.9f,.06f,.059f,0xffffff,.63f*(1-u));
            }
        }
    }

    private static void floor(PoseStack p,VertexConsumer out,float r,float y,int color,float alpha) {
        p.pushPose(); p.translate(0,y,0); p.mulPose(Axis.XP.rotationDegrees(90));
        solid(p,out,-r,-r,r,r,color,alpha); p.popPose();
    }
    private static void groundRing(PoseStack p,VertexConsumer out,float r,float width,float y,int color,float alpha) {
        p.pushPose(); p.translate(0,y,0); p.mulPose(Axis.XP.rotationDegrees(90));
        for (int i=0;i<4;i++) {
            solid(p,out,-r,-r,r-width,-r+width,color,alpha);
            p.mulPose(Axis.ZP.rotationDegrees(90));
        }
        p.popPose();
    }
    private static void solid(PoseStack p,VertexConsumer out,float x,float y,float xx,float yy,int color,float a) {
        quad(p,out,x,y,xx,yy,88/128f,6/256f,88/128f,6/256f,color,a);
    }
    private static void point(PoseStack p,VertexConsumer out,Vec3 v,int color,float alpha) {
        vertex(p,out,(float)v.x,(float)v.y,(float)v.z,88/128f,6/256f,color,alpha);
    }
    private static void quad(PoseStack p,VertexConsumer out,float x,float y,float xx,float yy,
                             float u,float v,float uu,float vv,int color,float a) {
        vertex(p,out,x,y,0,u,vv,color,a);
        vertex(p,out,xx,y,0,uu,vv,color,a);
        vertex(p,out,xx,yy,0,uu,v,color,a);
        vertex(p,out,x,yy,0,u,v,color,a);
    }
    private static void vertex(PoseStack p,VertexConsumer out,float x,float y,float z,float u,float v,int color,float alpha) {
        out.vertex(p.last().pose(),x,y,z).color((color>>16)&255,(color>>8)&255,color&255,(int)(255*Mth.clamp(alpha,0,1)))
                .uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
    private StaffRainEffects() {}
}
