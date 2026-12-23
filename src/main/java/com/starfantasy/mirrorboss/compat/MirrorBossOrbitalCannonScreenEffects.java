package com.starfantasy.mirrorboss.compat;

import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossOrbitalCannonScreenEffects {
    private MirrorBossOrbitalCannonScreenEffects() {}

    public static void playRelease(ServerLevel level, Vec3 pos, double range, double strength, int ticks) {
        UUID id = UUID.randomUUID();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= range * range) {
                StarFantasyScreenEffects.chromatic(player, id, (float) strength, ticks);
            }
        }
    }

    public static UUID playCrackAndChromatic(ServerLevel level, Vec3 pos, double range,
                                             double strength, int ticks, int returnTicks) {
        UUID id = UUID.randomUUID();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= range * range) {
                StarFantasyScreenEffects.shatter(player, id, 1.0F, returnTicks);
                StarFantasyScreenEffects.chromatic(player, id, (float) strength, ticks);
            }
        }
        return id;
    }

    public static void playImpact(ServerLevel level, Vec3 pos, double range) {
        UUID id = UUID.randomUUID();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= range * range) {
                StarFantasyScreenEffects.impact(player, id);
            }
        }
    }

    public static void clear(ServerLevel level, UUID id) {
        if (id != null) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                StarFantasyScreenEffects.clear(player, id);
            }
        }
    }
}
