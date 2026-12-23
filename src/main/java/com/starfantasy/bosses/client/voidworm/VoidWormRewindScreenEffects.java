package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalSkill;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalExecution;
import com.starfantasy.bosses.util.WorldScreenProjection;
import com.starfantasy.library.vfx.client.ScreenPostEffect;
import com.starfantasy.library.vfx.client.WorldScreenEffectEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class VoidWormRewindScreenEffects {
    private static final ScreenPostEffect RIPPLE = new ScreenPostEffect(StarFantasyBossesMod.id("rewind_ripple"));
    private static Matrix4f frameView, frameProjection;
    private static ClientLevel ownerLevel;
    private static boolean active;

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == ownerLevel) {
            ownerLevel = null; active = false; frameView = null; frameProjection = null;
        }
    }

    @SubscribeEvent public static void captureView(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (ownerLevel != level) { clear(); ownerLevel = level; }
        frameView = new Matrix4f(event.getPoseStack().last().pose());
        frameProjection = new Matrix4f(event.getProjectionMatrix());
    }

    @SubscribeEvent public static void render(WorldScreenEffectEvent event) {
        var view = frameView; var projection = frameProjection;
        frameView = null; frameProjection = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level != ownerLevel || view == null || projection == null) {
            if (active) clear();
            return;
        }
        float partial = event.partialTick();
        var support=VoidWormSupportClient.scene();
        float supportAge=VoidWormSupportClient.age(partial);
        boolean supported=support!=null&&supportAge>=com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.OPEN
                &&supportAge<support.timing().FILTER_END;
        VoidWormEntity source = null;
        double nearest = Double.MAX_VALUE;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof VoidWormEntity head) || !head.isHead() || !head.isAlive()) continue;
            float age = head.rewindAge(partial);
            if (age < VoidWormFinalSkill.REWIND_START || age >= VoidWormFinalSkill.END) continue;
            double distance = mc.player.position().distanceToSqr(head.rewindCenter());
            if (distance <= 333 * 333 && distance < nearest) { nearest = distance; source = head; }
        }
        if (source == null&&!supported) { if (active) clear(); return; }
        active = true;
        var projected = WorldScreenProjection.project(supported?support.clock():source.rewindCenter(), mc.gameRenderer.getMainCamera().getPosition(), view, projection);
        float x = projected == null ? .5F : Mth.clamp(projected.x(), 0, 1);
        float y = projected == null ? .5F : Mth.clamp(projected.y(), 0, 1);
        var target = mc.getMainRenderTarget();
        float aspect = target.width / (float)Math.max(1, target.height);
        boolean execution=!supported&&source.finalCinematicStage()==2&&source.coreRewindClock();
        float age = supported?supportAge-com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.OPEN:
                execution?source.finalCinematicAge(partial)-VoidWormFinalExecution.REVERSE_START
                :source.rewindAge(partial)-VoidWormFinalSkill.REWIND_START;
        var options=supported?support.timing().REWIND_OPTIONS:
                execution?VoidWormFinalExecution.REWIND_OPTIONS:VoidWormFinalSkill.TIME_STOP_OPTIONS;
        var frame = options.frame(age,x,y,aspect);
        float wave = frame.retracting() ? Mth.sin(frame.closing() * Mth.PI) * .6F : 1 - smooth(.68F, 1, frame.opening());
        if (wave > .0001F) RIPPLE.render(partial, shader -> {
            shader.safeGetUniform("iResolution").set((float)target.width, (float)target.height);
            shader.safeGetUniform("Center").set(x, y);
            shader.safeGetUniform("Time").set(age / 20F);
            shader.safeGetUniform("ShockScale").set(frame.maximumRadius() / 1.7F);
            shader.safeGetUniform("PulseStrength").set(0F);
            shader.safeGetUniform("RingRadius").set(frame.waveRadius());
            shader.safeGetUniform("RingWidth").set(.076F);
            shader.safeGetUniform("RingStrength").set(2.65F * wave);
            shader.safeGetUniform("RedRadius").set(0F);
            shader.safeGetUniform("RedFeather").set(.1F);
            shader.safeGetUniform("RedStrength").set(0F);
        });
    }

    private static float smooth(float start, float end, float value) {
        float t = Mth.clamp((value - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void clear() {
        RIPPLE.close(); active = false;
        frameView = null; frameProjection = null;
    }

    private VoidWormRewindScreenEffects() {}
}
