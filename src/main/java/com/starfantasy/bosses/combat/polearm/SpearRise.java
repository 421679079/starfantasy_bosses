package com.starfantasy.bosses.combat.polearm;

import net.minecraft.world.entity.player.Player;

public final class SpearRise {
    public static final int TAKEOFF_TICK = 8;
    public static final String MOTION = "spear_rise";
    public static final String LAND = "spear_rise_land";

    private SpearRise() {}

    public static void launch(Player player) {
        var v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, .6F, v.z);
        player.setOnGround(false);
        player.hasImpulse = true;
    }
}
