package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public enum PolearmPlunge {
    HALBERD(PolearmMove.HALBERD_FALL_START, PolearmMove.HALBERD_FALL_LOOP, PolearmMove.HALBERD_FALL_END,
            .1, 3, .45) {
        private final Impact impact = new HalberdImpact(3);
        @Override Impact impact(Player player) { return impact; }
        @Override boolean skipDescentAtImpact() { return true; }
    },
    SPEAR(PolearmMove.SPEAR_FALL_START, PolearmMove.SPEAR_FALL_LOOP, PolearmMove.SPEAR_FALL_END,
            .1, 3, .45) {
        @Override Impact impact(Player player) {
            return PolearmItems.hasClearance(player, 3) ? SpearLanding.HIGH : SpearLanding.LOW;
        }
        @Override boolean skipDescentAtImpact() { return false; }
    };

    interface Impact {
        int radius();
        void play(ServerPlayer player);
    }

    private record HalberdImpact(int radius) implements Impact {
        @Override public void play(ServerPlayer player) { singleImpact(player, radius); }
    }

    final PolearmMove start, loop, end;
    private final double initialSpeed, acceleration;
    final double landingLift;

    PolearmPlunge(PolearmMove start, PolearmMove loop, PolearmMove end,
                  double initialSpeed, double acceleration, double landingLift) {
        this.start = start;
        this.loop = loop;
        this.end = end;
        this.initialSpeed = initialSpeed;
        this.acceleration = acceleration;
        this.landingLift = landingLift;
    }

    abstract Impact impact(Player player);
    abstract boolean skipDescentAtImpact();

    public int timeout() { return loop.duration; }
    public int recoveryTicks() { return end.link; }
    public int startTicks() { return start.duration; }
    public boolean starts(String id) { return start.id.equals(id); }
    public boolean loops(String id) { return loop.id.equals(id); }
    public boolean ends(String id) { return end.id.equals(id); }

    private static final Map<String, PolearmPlunge> PHASES = new HashMap<>();
    static {
        for (var sequence : values()) {
            for (var phase : new PolearmMove[]{sequence.start, sequence.loop, sequence.end}) {
                if (PHASES.put(phase.id, sequence) != null)
                    throw new IllegalStateException("Duplicate plunge phase " + phase.id);
            }
        }
    }

    public static PolearmPlunge forMotion(String id) { return PHASES.get(id); }
    public static boolean isLanding(String id) {
        var sequence = forMotion(id);
        return sequence != null && sequence.ends(id);
    }

    public void begin(Player player) {
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.onUpdateAbilities();
        }
        var motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, initialSpeed, motion.z);
    }

    public void accelerate(Player player) {
        player.setDeltaMovement(player.getDeltaMovement().add(0, -acceleration, 0));
    }

    static void singleImpact(ServerPlayer player, int radius) {
        PolearmStrike.spearSound(player, StarFantasyLibrarySoundRegistry.SPEAR_LANDING_01.get());
        ring(player.serverLevel(), player.position(), radius);
    }

    static void ring(ServerLevel level, Vec3 center, int radius) {
        StarFantasyVfx.whiteRing(level, center.add(0, .06, 0), new Vec3(0, 1, 0), radius);
    }

    public static boolean hasLanded(Player player) {
        if (!player.onGround()) return false;
        AABB box = player.getBoundingBox();
        double epsilon = 1e-5;
        AABB feet = new AABB(box.minX + epsilon, box.minY - epsilon, box.minZ + epsilon,
                box.maxX - epsilon, box.minY, box.maxZ - epsilon);
        return !player.level().noCollision(player, feet);
    }
}
