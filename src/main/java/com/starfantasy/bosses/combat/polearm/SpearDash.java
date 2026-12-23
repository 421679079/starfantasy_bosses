package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SpearDash {
    public static final String GROUND = "spear_dash_ground", AIR = "spear_dash_air";
    private static final double[] TRAVEL = {1.55, 1.48, 1.27, 1.02, .77, .52, .31, .16};
    public static final int TICKS = TRAVEL.length, ANIMATION_TICKS = 20;
    private static final int FACING_TICKS = 13;
    public interface Holder {
        SpearDash starfantasy$getDash();
        void starfantasy$setDash(SpearDash dash);
    }

    public final long start;
    public final float yaw;
    public final Vec3 forward;
    private final ItemStack weapon;
    private final int slot;
    private int steps;
    private final boolean grounded;
    private boolean stepping, stopped;
    private boolean endedOnGround;

    private SpearDash(Player player, long start, float yaw, boolean grounded) {
        this.grounded = grounded;
        this.start = start;
        this.yaw = yaw;
        this.forward = Vec3.directionFromRotation(0, yaw).normalize();
        weapon = player.getMainHandItem();
        slot = player.getInventory().selected;
    }

    public static boolean motion(String id) { return GROUND.equals(id) || AIR.equals(id); }
    public static SpearDash get(Player player) { return ((Holder)player).starfantasy$getDash(); }
    public static void clear(Player player) { ((Holder)player).starfantasy$setDash(null); }
    public void acceptEndpoint() { steps = TICKS; }
    public static SpearDash begin(Player player, long start, float yaw, boolean grounded) {
        var dash = new SpearDash(player, start, yaw, grounded);
        ((Holder)player).starfantasy$setDash(dash);
        return dash;
    }
    public boolean showing(Player p) {
        return p.level().getGameTime() < start + FACING_TICKS && p.isAlive() && !p.isSpectator()
                && !p.isPassenger() && !p.isUsingItem() && slot == p.getInventory().selected
                && p.getMainHandItem().is(weapon.getItem()) && PolearmItems.isSpear(p.getMainHandItem());
    }
    public boolean stepping() { return stepping; }
    public boolean travelling(Player p) { return showing(p) && p.level().getGameTime() < start + TICKS; }

    private static boolean supported(Player p) {
        return !p.level().noCollision(p, p.getBoundingBox().move(0, -.0001, 0));
    }

    void confirmGround(Player p) {
        if (endedOnGround && !p.onGround() && p.getDeltaMovement().y <= 0 && supported(p)) p.setOnGround(true);
    }

    public void moveThrough(Player p, long age) {
        int due = (int)Math.min(TICKS, age + 1);
        while (steps < due) {
            double distance = TRAVEL[steps++];
            stepping = true;
            try {
                p.setDeltaMovement(Vec3.ZERO);
                if (!grounded) p.move(MoverType.SELF, forward.scale(distance));
                else if (!stopped) stopped = !GroundDashMovement.move(p, forward, distance);
                p.setOnGround(supported(p));
                if (steps == TICKS) endedOnGround = p.onGround();
            } finally {
                stepping = false;
            }
        }
        if (p instanceof ServerPlayer server && server.connection != null) server.connection.resetPosition();
    }
}
