package com.starfantasy.mirrorboss;

import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class MirrorBossCommonEnabledEvents {
    private MirrorBossCommonEnabledEvents() {
    }

    public static void onTargetRespawn(ServerPlayer player) {
        List<MirrorBossEntity> bosses = findTargetedBosses(player);
        clearTargetedBossDivineShackles(player, "respawn", bosses);
        refreshTargetedBosses(player, "respawn", bosses);
    }

    public static void refreshTargetedBosses(ServerPlayer player, String reason) {
        refreshTargetedBosses(player, reason, findTargetedBosses(player));
    }

    private static void refreshTargetedBosses(ServerPlayer player, String reason, List<MirrorBossEntity> bosses) {
        for (MirrorBossEntity boss : bosses) {
            boss.refreshAfterMirrorTargetRespawn(player, reason);
        }

        if (!bosses.isEmpty() && MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Refreshed {} mirror boss(es) after target player {} {}.",
                    bosses.size(), player.getGameProfile().getName(), reason);
        }
    }

    public static void clearTargetedBossDivineShackles(ServerPlayer player, String reason) {
        clearTargetedBossDivineShackles(player, reason, findTargetedBosses(player));
    }

    private static void clearTargetedBossDivineShackles(ServerPlayer player, String reason, List<MirrorBossEntity> bosses) {
        for (MirrorBossEntity boss : bosses) {
            boss.clearDivineShackleProgressFor(player, reason);
        }

        if (!bosses.isEmpty() && MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Cleared divine shackle progress for {} mirror boss(es) after target player {} {}.",
                    bosses.size(), player.getGameProfile().getName(), reason);
        }
    }

    private static List<MirrorBossEntity> findTargetedBosses(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return List.of();
        }

        List<MirrorBossEntity> bosses = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof MirrorBossEntity boss && boss.isMirrorTarget(player)) {
                    bosses.add(boss);
                }
            }
        }
        return bosses;
    }
}
