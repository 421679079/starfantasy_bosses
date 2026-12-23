package com.starfantasy.bosses.client;

import com.starfantasy.bosses.item.WeaponProfiles;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.GuardTracks.Pose;
import com.starfantasy.bosses.client.polearm.PolearmAnimation;
import com.starfantasy.bosses.network.WeaponGuardPoseMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class WeaponGuardAnimation {
    private static final Map<UUID, Motion> MOTIONS = new HashMap<>();
    private WeaponGuardAnimation() {}
    static boolean hasActiveMotion() { return !MOTIONS.isEmpty(); }

    static float stanceWeight(float speed, boolean sprinting, boolean grounded, float previous, double elapsed) {
        if (!grounded || (sprinting && speed > .01f)) return 0;
        return approach(1 - Mth.clamp(speed / .32f, 0, 1), previous, elapsed);
    }

    private static float approach(float target, float previous, double elapsed) {
        if (Double.isNaN(elapsed)) return target;
        float step = (float)Math.max(0, elapsed) / 3;
        return previous + Mth.clamp(target - previous, -step, step);
    }

    static float legWeight(GuardTracks.Weapon style, float speed, float stance, float previous, double elapsed) {
        if (style == GuardTracks.Weapon.SWORD) return stance;
        if (speed > .01f) return 0;
        return Math.min(stance, approach(1, previous, elapsed));
    }

    private static final class Motion {
        final GuardTracks.Clock clock = new GuardTracks.Clock();
        GuardTracks.Weapon style;
        Item weapon;
        int slot;
        double lastSample = Double.NaN;
        float stance, legs;

        Pose sample(Player player, double now, float partial) {
            boolean grounded = player.onGround() && !player.isPassenger() && !player.isSwimming()
                    && !player.isCrouching() && !player.isFallFlying() && !player.onClimbable();
            style = GuardTracks.Weapon.of(player.getMainHandItem());
            if (style == GuardTracks.Weapon.STAFF && now >= clock.end
                    && PolearmAnimation.staffAttackSince(player, clock.end, now)) {
                MOTIONS.remove(player.getUUID());
                return null;
            }
            float speed = player.walkAnimation.speed(partial);
            double elapsed = now - lastSample;
            stance = stanceWeight(speed, player.isSprinting(), grounded, stance, elapsed);
            legs = legWeight(style, speed, stance, legs, elapsed);
            lastSample = now;
            return clock.sample(now, legs, style, stance);
        }
    }

    public static void receive(WeaponGuardPoseMessage m) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().equals(m.dimension())) return;
        double now = mc.level.getGameTime() + (double)mc.getFrameTime();
        Motion motion = MOTIONS.get(m.player());
        if (m.phase() == WeaponGuardPoseMessage.Phase.LOWER) {
            if (motion != null) motion.clock.end = Math.min(now, motion.clock.end);
            return;
        }
        if (motion == null || m.phase() == WeaponGuardPoseMessage.Phase.RAISE) {
            var previous = motion == null ? null : motion.clock;
            motion = new Motion();
            motion.clock.raise(now, m.age(), previous);
            MOTIONS.put(m.player(), motion);
        }
        motion.clock.end = now + m.remaining();
        if (m.phase() == WeaponGuardPoseMessage.Phase.IMPACT) motion.clock.hit = now;
    }

    private static Motion active(LivingEntity entity) {
        if (!(entity instanceof Player player)) return null;
        Motion m = MOTIONS.get(player.getUUID());
        if (m == null) return null;
        var stack = player.getMainHandItem();
        if (!player.isAlive() || player.isSpectator() || (m.weapon != null
                && (m.weapon != stack.getItem() || m.slot != player.getInventory().selected))) {
            MOTIONS.remove(player.getUUID());
            return null;
        }
        if (!WeaponProfiles.allowsGuard(stack)) return null;
        m.weapon = stack.getItem();
        m.slot = player.getInventory().selected;
        return m;
    }

    public static GuardTracks.FirstPerson firstPerson(LivingEntity entity, float partial) {
        Motion m = active(entity);
        return m == null ? null : m.clock.firstPerson(entity.level().getGameTime() + (double)partial);
    }

    public static Pose sample(LivingEntity entity, float partial) {
        Motion m = active(entity);
        if (m == null) return null;
        double t = entity.level().getGameTime() + (double)partial;
        return m.sample((Player)entity, t, partial);
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || MOTIONS.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        if (level != null) MOTIONS.values().removeIf(m -> level.getGameTime() > m.clock.finish(m.style));
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ClientLevel) MOTIONS.clear();
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e) {
        if (e.getLevel() instanceof ClientLevel && e.getEntity() instanceof Player p) MOTIONS.remove(p.getUUID());
    }
}
