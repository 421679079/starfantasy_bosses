package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;

public final class SpearSweep {
    public static final String MOTION = "spear_air_sweep";
    public static final int ACTIVE_TICKS = 10;
    static final int HIT_TICK = 6;
    public static final int LIFT_TICKS = 2;
    private static final int COOLDOWN = 40;
    private static final String LEGACY_USES = "StarFantasySweepUses", END = "StarFantasySweepEnd";

    private SpearSweep() {}

    public static int activeTicks(String id) {
        return MOTION.equals(id) ? ACTIVE_TICKS : 0;
    }

    static boolean ready(Player player, long now) {
        var data = player.getPersistentData();
        if (data.contains(LEGACY_USES)) {
            data.putLong(END, data.getLong(END) - 100 + COOLDOWN);
            data.remove(LEGACY_USES);
        }
        return now >= data.getLong(END);
    }

    static boolean spend(Player player, long now) {
        if (!ready(player, now)) return false;
        player.getPersistentData().putLong(END, now + COOLDOWN);
        return true;
    }

    static void reset(Player player) {
        var data = player.getPersistentData();
        data.remove(LEGACY_USES);
        data.remove(END);
    }

    static boolean used(Player player) { return player.getPersistentData().contains(END); }

    public static void lift(Player player) {
        if (PolearmItems.inSustainedFlightOrWater(player)) return;
        var v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, .6, v.z);
        player.resetFallDistance();
        player.hasImpulse = true;
    }

    public static void slowFall(Player player, long age) {
        if (player.onGround()) return;
        var velocity = player.getDeltaMovement();
        if (player.isInWater() || player.getAbilities().flying || velocity.y >= 0) return;
        double gravity = player.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get());
        if (gravity <= 0) return;
        player.resetFallDistance();
        double ratio = Math.min(1, Math.max(0, age) * .05);
        player.setDeltaMovement(velocity.x, Math.min(0, velocity.y + gravity * .85) * ratio, velocity.z);
    }
}
