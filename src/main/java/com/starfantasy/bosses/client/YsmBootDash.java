package com.starfantasy.bosses.client;

import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.network.BootDashMessage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;

public final class YsmBootDash {
    private static final Set<String> OVERLAYS = Set.of("player.swing", "player.use", "player.hold_mainhand",
            "player.hold_offhand", "player.post_swing", "player.post_hold");
    private static final Map<UUID, Motion> MOTIONS = new HashMap<>();
    private static final Map<Object, Motion> ACTIVE = new WeakHashMap<>();
    private static ClientLevel level;
    private static Access access;
    private static boolean failed;
    private static Sample sample;
    private record Sample(Object track, String clip, float time, float elapsed) {}

    private static final class Motion {
        final long start;
        final boolean backstep;
        float duration;
        Motion(long start, boolean backstep) {
            this.start = start;
            this.backstep = backstep;
            duration = backstep ? 6 : 12;
        }
    }

    public static void start(BootDashMessage message) {
        var world = Minecraft.getInstance().level;
        if (world == null || failed) return;
        tick(world);
        MOTIONS.put(message.player(), new Motion(world.getGameTime(), message.backstep()));
    }

    static void tick(ClientLevel world) {
        if (level != world) {
            MOTIONS.clear();
            ACTIVE.clear();
            level = world;
        }
        if (!MOTIONS.isEmpty()) MOTIONS.values().removeIf(m -> world.getGameTime() - m.start >= m.duration);
    }

    public static boolean render(Object controller, Object context, Object variables, boolean sounds) {
        if (failed || MOTIONS.isEmpty() && ACTIVE.isEmpty()) return false;
        try {
            if (access == null) access = new Access(controller.getClass(), context.getClass());
            Object model = access.model.invoke(context);
            Object entity = access.entity.invoke(model);
            var motion = entity instanceof Player p && p.isAlive() ? MOTIONS.get(p.getUUID()) : null;
            if (motion == null) {
                if (ACTIVE.remove(controller) != null) access.reset.invoke(access.track.get(controller));
                return false;
            }
            String name = (String) access.controllerName.invoke(controller);
            if (!"player.main".equals(name) && !OVERLAYS.contains(name)) return false;
            String clip = motion.backstep ? "parcool:dodge_back" : "slashblade:run";
            Object selected = access.findClip.invoke(model, clip);
            if (selected == null && motion.backstep) {
                clip = "slashblade:run";
                selected = access.findClip.invoke(model, clip);
            }
            if (selected == null) return false;
            Object track = access.track.get(controller);
            float elapsed = level.getGameTime() - motion.start + ((Number) access.partial.invoke(context)).floatValue();
            float length = access.duration.getFloat(selected);
            motion.duration = motion.backstep ? Math.min(6, length) : length;
            if (elapsed >= motion.duration) {
                MOTIONS.remove(((Player) entity).getUUID());
                if (ACTIVE.remove(controller) != null) access.reset.invoke(track);
                return false;
            }
            if (OVERLAYS.contains(name)) {
                access.reset.invoke(track);
                return true;
            }
            if (ACTIVE.put(controller, motion) != motion) access.reset.invoke(track);
            access.queue.invoke(controller, clip);
            access.muted.setBoolean(controller, false);
            float now = access.contextTime.getFloat(context);
            access.setController.invoke(context, controller);
            try {
                sample = new Sample(track, clip, now, Math.max(0, elapsed));
                access.tick.invoke(track, now, variables, sounds);
                access.recordState.invoke(model, name, access.trackState.get(track));
            } finally {
                sample = null;
                access.setController.invoke(context, new Object[]{null});
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            disable(error);
            return false;
        }
    }

    public static float frame(Object track, float original) {
        if (sample == null || sample.track != track || failed) return original;
        try {
            Object clip = access.clip.get(track);
            if (clip == null || !sample.clip.equals(access.clipName.get(clip))) return original;
            float value = Math.min(sample.elapsed, Math.max(0, access.duration.getFloat(clip) - .01F));
            access.started.setFloat(track, sample.time - value);
            access.trackState.set(track, access.playingState);
            return value;
        } catch (ReflectiveOperationException | RuntimeException error) {
            disable(error);
            return original;
        }
    }

    private static void disable(Throwable error) {
        failed = true;
        MOTIONS.clear();
        ACTIVE.clear();
        LogUtils.getLogger().warn("Could not play boot dash on this YSM version", error);
    }

    private static final class Access {
        final Method model, entity, partial, controllerName, queue, reset, findClip, setController, tick, recordState;
        final Field track, clip, clipName, duration, started, contextTime, trackState, muted;
        final Object playingState;
        Access(Class<?> controller, Class<?> context) throws ReflectiveOperationException {
            model = context.getMethod("o0OOooo0o0OO00OoOOOo0o0O");
            entity = model.getReturnType().getMethod("OO00OOOOo0Ooo0oo0o0Oo0OO");
            findClip = model.getReturnType().getMethod("OOOOo0O0oO0OOo0O0O0Oo0O0", String.class);
            partial = context.getMethod("oo0OoO00oOoo000O0000o0oo");
            contextTime = context.getField("Oo0Oo0o00O00Oo0OOoOOoooo");
            controllerName = controller.getMethod("Oo0Oo0o00O00Oo0OOoOOoooo");
            queue = controller.getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", String.class);
            muted = field(controller, "oooooooOOoOOoO00OooOo00O");
            track = field(controller, "O00OOOooOoooOoo0o0o0oO0O");
            reset = track.getType().getMethod("o0OOO0o0o0OOo000oO00o00O");
            clip = field(track.getType(), "OOOo0OOOoOO0O00Oo00ooOOO");
            started = field(track.getType(), "oooooooOOoOOoO00OooOo00O");
            trackState = field(track.getType(), "oo0OoO00oOoo000O0000o0oo");
            playingState = trackState.getType().getField("O00OOOooOoooOoo0o0o0oO0O").get(null);
            clipName = clip.getType().getField("Oo0Oo0o00O00Oo0OOoOOoooo");
            duration = clip.getType().getField("o0OOooo0o0OO00OoOOOo0o0O");
            setController = context.getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", controller);
            tick = track.getType().getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", float.class,
                    Class.forName("com.elfmcys.yesstevemodel.O0Oooo00oOo00O00OoOOOooO"), boolean.class);
            recordState = model.getReturnType().getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", String.class, trackState.getType());
        }
        private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }
    }
    private YsmBootDash() {}
}
