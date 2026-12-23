package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

public final class StaffDash {
    public static final String MOTION = "staff_dash";
    private static final double[] TRAVEL = {1.31, 1.29, 1.25, 1.08, .97, .86, .66, .54, .44, .27, .19, .14};
    public static final int TICKS = TRAVEL.length, ANIMATION_TICKS = 22;
    public static final int COOLDOWN = 60;
    static final int BUFFER_START = TICKS - 6, LIMIT = 2;
    private record Charges(long start, int used) {}
    private static final Map<ServerPlayer, Charges> CHARGES = new WeakHashMap<>();
    private static final double EPS = 1e-5;

    public interface Holder {
        StaffDash starfantasy$getStaffDash();
        void starfantasy$setStaffDash(StaffDash dash);
    }

    public final long start;
    public final float yaw;
    public final Vec3 forward;
    public final boolean grounded;
    private final Item item;
    private final int slot;
    private int steps;
    private boolean stepping, stopped;

    private StaffDash(Player player, long start, float yaw, boolean grounded) {
        this.start = start;
        this.yaw = yaw;
        this.grounded = grounded;
        forward = Vec3.directionFromRotation(0, yaw).normalize();
        item = player.getMainHandItem().getItem();
        slot = player.getInventory().selected;
    }

    static boolean interrupts(PolearmMove move) {
        return switch (move) {
            case STAFF_A1, STAFF_A2, STAFF_A3, STAFF_B_START, STAFF_B_LOOP, STAFF_B_END, STAFF_C -> true;
            default -> false;
        };
    }

    public static StaffDash get(Player player) { return ((Holder)player).starfantasy$getStaffDash(); }
    public static void clear(Player player) { ((Holder)player).starfantasy$setStaffDash(null); }

    private static Charges current(ServerPlayer player, long now) {
        Charges charges = CHARGES.get(player);
        return charges != null && now < charges.start + COOLDOWN ? charges : null;
    }

    static boolean available(ServerPlayer player, long now) {
        var charges = current(player, now);
        return charges == null || charges.used < LIMIT;
    }

    static boolean tryStart(ServerPlayer player, long now) {
        var charges = current(player, now);
        if (charges != null && charges.used >= LIMIT) return false;
        CHARGES.put(player, charges == null ? new Charges(now, 1) : new Charges(charges.start, charges.used + 1));
        begin(player, now, player.getYRot(), GroundDashMovement.startsOnGround(player));
        return true;
    }

    public static void begin(Player player, long start, float yaw, boolean ground) {
        ((Holder)player).starfantasy$setStaffDash(new StaffDash(player, start, yaw, ground));
    }

    static void finish(ServerPlayer player) {
        if (get(player) == null) return;
        clear(player);
        if (player.connection != null && player.isAlive() && !player.isRemoved())
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(),
                    Set.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT));
    }

    public boolean travelling(Player player) {
        long age = player.level().getGameTime() - start;
        return age >= 0 && age < TICKS && player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && !player.isUsingItem() && slot == player.getInventory().selected && player.getMainHandItem().is(item)
                && PolearmItems.isStaff(player.getMainHandItem());
    }

    public boolean stepping() { return stepping; }
    public void acceptEndpoint() { stopped = true; }

    public void moveThrough(Player player, long age) {
        int due = (int)Math.min(TICKS, age + 1);
        while (steps < due) {
            double distance = TRAVEL[steps++];
            player.setDeltaMovement(Vec3.ZERO);
            if (stopped) continue;
            stepping = true;
            try {
                if (grounded) stopped = !GroundDashMovement.move(player, forward, distance);
                else player.move(MoverType.SELF, forward.scale(distance));
                player.setOnGround(!player.level().noCollision(player, player.getBoundingBox().move(0, -EPS, 0)));
            } finally {
                stepping = false;
            }
        }
        if (player instanceof ServerPlayer server && server.connection != null) server.connection.resetPosition();
    }
}
