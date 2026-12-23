package com.starfantasy.bosses.client.polearm;

import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.polearm.FlurryTiming;
import com.starfantasy.bosses.combat.polearm.PolearmPlunge;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.blade.InkFlames;
import com.starfantasy.library.vfx.client.blade.SlashRibbonGeometry;
import com.starfantasy.library.vfx.client.blade.SlashRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import com.starfantasy.library.vfx.client.blade.ThrustBeamRenderer;
import com.starfantasy.library.vfx.client.polearm.PolearmTracks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class SpearAttackEffects {
    private static final SlashRibbonMeshRenderer RIBBON = new SlashRibbonMeshRenderer();
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediate(new BufferBuilder(16384));
    private static final Map<Player, State> ACTIVE = new WeakHashMap<>();
    private static final Map<String, List<Accent>> MOVES = PolearmTracks.readAllSpearEffects(new TypeToken<>() {},
            SpearAttackEffects.class, "/assets/starfantasy_bosses/polearm_tracks/halberd_effects.json");

    private static final SlashRibbonGeometry.ArcPath OVERHEAD_ARCH = new SlashRibbonGeometry.ArcPath() {
        private static final float CROWN = 70.98912f;
        public float lead(float p) {
            return CROWN + 73 - 166 * VanillaSpearPose.ease(0, .35f, p) - 9 * VanillaSpearPose.ease(.28f, .64f, p);
        }
        public float tail(float p) {
            return CROWN + 102 - 153 * VanillaSpearPose.ease(.57f, 1, p);
        }
        public float shardAngle(int index, float birth, float age) {
            return lead(birth) + 9 + index * 3 - age * 4;
        }
    };

    private static final SlashRibbonGeometry.ArcPath UPPERCUT = new SlashRibbonGeometry.ArcPath() {
        private final float[] angles = {0, 48, 103, 154, 200, 237, 252};
        private float angle(float tick) {
            float sample = Mth.clamp(tick * 3, 0, angles.length - 1);
            int i = Math.min((int) sample, angles.length - 2);
            return Mth.lerp(sample - i, angles[i], angles[i + 1]);
        }
        public float lead(float p) { return angle(p * 5) + 4; }
        public float tail(float p) { return angle(p * 5 - 2.6f) - 5; }
        public float shardAngle(int index, float birth, float age) {
            return lead(birth) - 8 - index * 3 + age * 4;
        }
    };

    private static final SlashRibbonGeometry.ArcPath WHEEL_ARC = new SlashRibbonGeometry.ArcPath() {
        public float lead(float p) { return -104; }
        public float tail(float p) { return 104; }
        public float shardAngle(int index, float birth, float age) {
            return lead(birth) + 14 + index * 11 - age * 7;
        }
    };

    private enum Kind { slash, thrust, finisher, sweep, arch, uppercut, wheel, rings }
    private record Accent(double[] ticks, Kind type, float[] position, float[] rotation, float size, float[] turns, float phase,
                          float[] ysmPosition) {
        int lifetime() {
            return switch (type) {
                case rings -> 10;
                case thrust, wheel -> 4;
                default -> 5;
            };
        }
        SlashRibbonGeometry.ArcPath path() {
            return switch (type) {
                case wheel -> WHEEL_ARC;
                case arch -> OVERHEAD_ARCH;
                case uppercut -> UPPERCUT;
                default -> null;
            };
        }
        float progress(float age) {
            return type == Kind.wheel ? .72f : age / lifetime();
        }
    }
    private record Pulse(Accent accent, double birth, float speed, InkFlames.Trail ink) {
        float age(double clock) { return (float) ((clock - birth) * speed); }
        boolean expired(double clock) { return age(clock) >= accent.lifetime(); }
    }
    private static class State {
        final List<Pulse> pulses = new ArrayList<>();
        final int color;
        final Item item;
        final int slot;
        long plunge = Long.MIN_VALUE;
        long plungeEnd;
        boolean inkPlunge;
        boolean ysmPose;
        InkFlames flames;
        State(Player actor) {
            color = PolearmItems.effectColor(actor.getMainHandItem());
            item = actor.getMainHandItem().getItem();
            slot = actor.getInventory().selected;
        }
        boolean valid(Player actor) {
            return actor.level() == Minecraft.getInstance().level && actor.isAlive() && !actor.isRemoved()
                    && actor.getMainHandItem().is(item) && actor.getInventory().selected == slot;
        }
    }

    private SpearAttackEffects() {}

    public static void markYsmPose(Player actor) {
        var state = ACTIVE.get(actor);
        if (state == null) return;
        var mc = Minecraft.getInstance();
        state.ysmPose = actor != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson();
    }

    static void play(Player actor, String id, long start, int windup, FlurryTiming flurry, boolean ink) {
        State state = ACTIVE.get(actor);
        if (state != null && (!state.valid(actor) || state.color != PolearmItems.effectColor(actor.getMainHandItem()))) {
            ACTIVE.remove(actor);
            state = null;
        }
        if (!PolearmItems.hasMoveset(actor.getMainHandItem())) return;
        var accents = MOVES.get(id);
        var sequence = PolearmPlunge.forMotion(id);
        boolean first = sequence != null && sequence.starts(id);
        boolean loop = sequence != null && sequence.loops(id);
        if (state == null) {
            if (accents == null && !first && !loop) return;
            state = new State(actor);
            ACTIVE.put(actor, state);
        }
        boolean kickFinish = id.equals("spear_combo_d_end");
        boolean handoff = kickFinish || id.equals("spear_combo_b_loop") || id.equals("spear_combo_b_end")
                || id.equals("combo_b_loop") || id.equals("combo_b_end");
        state.pulses.removeIf(p -> p.birth > start || !handoff && p.birth == start
                || p.expired(start) || p.accent.type == Kind.wheel && !kickFinish);
        if (first || loop) {
            state.plunge = first ? start : start - sequence.startTicks();
            state.plungeEnd = state.plunge + sequence.timeout();
        } else state.plunge = Long.MIN_VALUE;
        state.inkPlunge = ink && (first || loop);
        if (ink && (state.inkPlunge || accents != null) && state.flames == null) state.flames = new InkFlames();
        if (accents == null) return;
        int lead = id.equals("combo_c") ? 1 : 0;
        double origin = start + windup - lead - accents.get(0).ticks[0];
        float speed = flurry != null && id.equals("combo_b_loop")
                ? (float) Math.max(1, 4 / (3 * flurry.scale())) : 1;
        for (var accent : accents) for (double tick : accent.ticks) {
            double birth = flurry == null ? origin + tick : start + flurry.elapsedAt(tick);
            var trail = ink && accent.type != Kind.rings ? trail(state, accent, birth, speed, actor.getId()) : null;
            state.pulses.add(new Pulse(accent, birth, speed, trail));
        }
    }

    private static InkFlames.Trail trail(State state, Accent accent, double birth, float speed, int actorId) {
        int seed = (int)(long)birth ^ actorId ^ Float.floatToIntBits(accent.phase);
        var shape = accent.type == Kind.thrust ? InkFlames.Shape.THRUST
                : accent.type == Kind.wheel ? InkFlames.Shape.WHEEL : InkFlames.Shape.SLASH;
        return new InkFlames.Trail(seed, birth, state.color, speed, shape, 1, accent.path(),
                (pose, age) -> place(pose, accent, age, state.ysmPose));
    }

    static void stop(Player actor) { ACTIVE.remove(actor); }

    @SubscribeEvent
    public static void renderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ACTIVE.isEmpty()
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        float partial = event.getPartialTick();
        var it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            var actor = entry.getKey();
            var state = entry.getValue();
            if (!state.valid(actor)) { it.remove(); continue; }
            long now = actor.level().getGameTime();
            state.pulses.removeIf(p -> p.expired(now));
            if (now >= state.plungeEnd) state.plunge = Long.MIN_VALUE;
            if (state.plunge == Long.MIN_VALUE) state.inkPlunge = false;
            double clock = now + (double)partial;
            if (state.flames != null) state.flames.expire(clock);
            if (state.pulses.isEmpty() && (state.flames == null || state.flames.empty()) && !state.inkPlunge) {
                if (state.plunge == Long.MIN_VALUE) it.remove();
                continue;
            }
            var origin = actor.getPosition(partial);
            var offset = origin.subtract(event.getCamera().getPosition());
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            Float dashYaw = PolearmAnimation.dashYaw(actor);
            float facing = dashYaw != null ? dashYaw : Mth.rotLerp(partial, actor.yBodyRotO, actor.yBodyRot);
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing));
            boolean left = actor.getMainArm() == HumanoidArm.LEFT;
            boolean showInk = state.flames != null && offset.lengthSqr() <= 32 * 32;
            if (showInk && state.inkPlunge && !actor.onGround()) {
                var frame = PolearmAnimation.frame(actor, partial, false);
                if (frame != null) state.flames.plunge(clock, origin, facing, left, frame.joint("weapon").pos(), 1, state.color);
            }
            for (var pulse : state.pulses) {
                float age = pulse.age(clock);
                if (age < 0 || age >= pulse.accent.lifetime()) continue;
                boolean mirror = left && !state.ysmPose;
                if (showInk && pulse.ink != null) pulse.ink.emit(state.flames, age, origin, facing, mirror);
                if (pulse.accent.type == Kind.rings) {
                    pose.pushPose();
                    pose.translate(0, actor.getBbHeight() * .55, 0);
                    PolearmImpactRings.render(pose, BUFFER, (int) age, 0xFFFFFF);
                    pose.popPose();
                } else draw(pose, pulse.accent, age, offset.lengthSqr() < 48 * 48, state.ysmPose, mirror, state.color);
            }
            state.ysmPose = false;
            pose.popPose();
            if (showInk) state.flames.render(event, clock, origin);
        }
        BUFFER.endBatch();
    }

    private static void place(PoseStack pose, Accent accent, float age, boolean ysm) {
        float[] p = ysm && accent.ysmPosition != null ? accent.ysmPosition : accent.position;
        float[] r = accent.rotation;
        pose.translate(p[0] / 16, p[1] / 16, p[2] / 16);
        pose.mulPose(new Quaternionf().rotationZYX(r[2] * Mth.DEG_TO_RAD, r[1] * Mth.DEG_TO_RAD, r[0] * Mth.DEG_TO_RAD));
        float progress = accent.progress(age);
        if (accent.type == Kind.thrust) {
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.last().pose().scale(accent.size);
        } else {
            var matrix = pose.last().pose();
            if (accent.type == Kind.wheel) {
                matrix.rotateY((accent.phase - 90 * age) * Mth.DEG_TO_RAD)
                        .scale(accent.size / SlashRibbonGeometry.outerRadius(progress));
            } else if (accent.type == Kind.finisher) {
                float angle = age < 1 ? Mth.lerp(age, -28f, -16f) : Mth.clampedLerp(-16f, 0f, (age - 1) / 1.4f);
                float rad = angle * Mth.DEG_TO_RAD;
                float radius = SlashRibbonGeometry.outerRadius(progress) + .055f;
                matrix.scale(accent.size / 16).translate(3.770759f, -.8015f - 3.8f * Mth.sin(rad), 0)
                        .rotateZ(rad).translate(.9781476f * radius - 3.770759f, .8015f - .2079117f * radius, 0)
                        .rotateX(-Mth.HALF_PI);
            } else if (accent.type == Kind.sweep) {
                float sample = age * 3;
                int index = Mth.floor(sample);
                float angle = Mth.lerp(sample - index, accent.turns[index], accent.turns[index + 1]);
                matrix.rotateY(angle * Mth.DEG_TO_RAD).scale(accent.size / 16);
            } else if (accent.type == Kind.uppercut) {
                matrix.scale(accent.size / (16 * SlashRibbonGeometry.outerRadius(progress)));
            } else if (accent.type == Kind.arch) {
                matrix.scale(accent.size / 16);
            } else SlashRibbonGeometry.applyTransform(matrix, -accent.phase, 0, progress, accent.size / 16);
        }
    }

    private static void draw(PoseStack pose, Accent accent, float age, boolean near, boolean ysm, boolean mirror, int color) {
        pose.pushPose();
        if (mirror) pose.scale(-1, 1, 1);
        place(pose, accent, age, ysm);
        float progress = accent.progress(age);
        if (accent.type == Kind.thrust) {
            ThrustBeamRenderer.renderStrike(pose, BUFFER, color, progress);
        } else {
            RIBBON.render(BUFFER.getBuffer(SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE)), pose.last().pose(), color, near, progress,
                    accent.path());
        }
        pose.popPose();
    }

    public static void renderHeld(ItemStack stack, ItemDisplayContext context, PoseStack pose, boolean customModel) {
        if (ACTIVE.isEmpty() || !(context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        for (var entry : ACTIVE.entrySet()) {
            var state = entry.getValue();
            var actor = entry.getKey();
            if (state.plunge == Long.MIN_VALUE || actor.getMainHandItem() != stack || !state.valid(actor)) continue;
            long age = actor.level().getGameTime() - state.plunge;
            if (age < 0 || actor.level().getGameTime() >= state.plungeEnd || actor.onGround()) return;
            var axes = PolearmGrip.axes(stack, customModel);
            pose.pushPose();
            var grip = axes.grip();
            pose.translate(grip.x, grip.y, grip.z);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), axes.blade().normalize()));
            if (axes == PolearmGrip.Axes.SPEAR) {
                float modelUnits = 1f / .76f;
                pose.scale(modelUnits, modelUnits, modelUnits);
            }
            ThrustBeamRenderer.renderHeld(pose, BUFFER, state.color);
            BUFFER.endBatch();
            pose.popPose();
            return;
        }
    }
}
