package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.corruptedhero.HeroAttackCues.Cue;
import com.starfantasy.bosses.client.corruptedhero.HeroAttackCues.Kind;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.bosses.client.polearm.PolearmImpactRings;
import com.starfantasy.library.vfx.client.blade.InkFlames;
import com.starfantasy.library.vfx.client.blade.SlashRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import com.starfantasy.library.vfx.client.blade.ThrustBeamRenderer;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class HeroAttackEffects {
    private static final int RED = 0xFF2312;
    private static final float TIP = 56.9F / 16;
    private static final SlashRibbonMeshRenderer RIBBON = new SlashRibbonMeshRenderer();
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediate(new BufferBuilder(16384));
    private static final Map<Entity, Frame> ACTIVE = new WeakHashMap<>();

    private HeroAttackEffects() {}

    static final class Frame {
        final long start;
        final List<Cue> moves;
        final InkFlames.Trail[] trails;
        final InkFlames flames;
        boolean queued;
        float yaw;
        Matrix4f inverse;
        Matrix4f blade;

        Frame(long start, List<Cue> moves, boolean ink) {
            this.start = start;
            this.moves = moves;
            this.trails = ink ? new InkFlames.Trail[moves.size()] : null;
            this.flames = ink ? new InkFlames() : null;
        }

        void trackBlade(PoseStack pivot) {
            if (inverse != null) blade = inverse.mul(pivot.last().pose());
        }
    }

    static Frame prepare(Entity actor, String action, long start, boolean ink, float yaw, PoseStack pose, float partial) {
        var moves = HeroAttackCues.MOVES.get(action);
        if (moves == null || actor.isInvisible() || !actor.isAlive() || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return null;
        Frame frame = ACTIVE.get(actor);
        if (frame == null || frame.start != start || frame.moves != moves || ink != (frame.flames != null)) {
            frame = new Frame(start, moves, ink);
            ACTIVE.put(actor, frame);
        }
        frame.queued = true;
        frame.yaw = yaw;
        frame.blade = null;
        frame.inverse = null;
        Cue first = moves.get(0);
        if (first.kind() == Kind.PLUNGE && first.active(actor.level().getGameTime() - start + partial)) {
            frame.inverse = new Matrix4f(pose.last().pose()).invert();
            return frame;
        }
        return null;
    }

    @SubscribeEvent
    public static void renderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ACTIVE.isEmpty()
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        var it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            var actor = entry.getKey();
            var frame = entry.getValue();
            if (!frame.queued || actor.isRemoved() || actor.level() != Minecraft.getInstance().level) {
                it.remove();
                continue;
            }
            frame.queued = false;
            render(event, actor, frame);
        }
        BUFFER.endBatch();
    }

    private static void render(RenderLevelStageEvent event, Entity actor, Frame frame) {
        double now = actor.level().getGameTime() + (double) event.getPartialTick();
        float tick = (float) (now - frame.start);
        Vec3 origin = actor.getPosition(event.getPartialTick());
        Vec3 offset = origin.subtract(event.getCamera().getPosition());
        boolean ink = frame.flames != null && offset.lengthSqr() <= 64 * 64;
        if (frame.flames != null) frame.flames.expire(now);
        PoseStack pose = event.getPoseStack();
        for (int i = 0; i < frame.moves.size(); i++) {
            Cue cue = frame.moves.get(i);
            if (!cue.active(tick)) continue;
            float age = tick - cue.tick();
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            if (cue.kind() == Kind.PLUNGE) {
                if (frame.blade != null) plunge(pose, frame, now, origin, ink);
            } else {
                float yaw = cue.line() < 0 ? frame.yaw : ((CorruptedHeroEntity) actor).vortexLineYaw(cue.line());
                pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
                cue.place(pose, age);
                if (cue.kind() == Kind.RINGS) {
                    PolearmImpactRings.render(pose, BUFFER, (int) age, RED);
                } else {
                    if (ink) {
                        if (frame.trails[i] == null) {
                            var shape = switch (cue.kind()) {
                                case BEAM -> InkFlames.Shape.THRUST;
                                case SPIN -> InkFlames.Shape.WHEEL;
                                default -> InkFlames.Shape.SLASH;
                            };
                            frame.trails[i] = new InkFlames.Trail(actor.getId() ^ (int) frame.start ^ i * 31,
                                    frame.start + (double) cue.tick(), RED, 1, shape, 1, cue.arc(), cue::place);
                        }
                        frame.trails[i].emit(frame.flames, age, origin, yaw, false);
                    }
                    if (cue.kind() == Kind.BEAM) {
                        ThrustBeamRenderer.renderStrike(pose, BUFFER, RED, cue.progress(age));
                    } else {
                        var material = SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE);
                        RIBBON.render(BUFFER.getBuffer(material), pose.last().pose(), RED,
                                offset.lengthSqr() < 48 * 48, cue.progress(age), cue.arc());
                    }
                }
            }
            pose.popPose();
        }
        if (ink && !frame.flames.empty()) frame.flames.render(event, now, origin);
    }

    private static void plunge(PoseStack pose, Frame frame, double now, Vec3 origin, boolean ink) {
        pose.last().pose().mul(frame.blade).translate(0, 0, -TIP).rotateY((float) Math.PI)
                .scale(1.55F, 1.55F, .74F).translate(0, 0, -6.375F);
        ThrustBeamRenderer.renderHeld(pose, BUFFER, RED);
        if (ink) {
            Vector3f tip = frame.blade.transformPosition(0, 0, -TIP, new Vector3f());
            frame.flames.plunge(now, origin.add(tip.x, tip.y, tip.z), 0, false, new Vector3f(), 0, RED);
        }
    }
}
