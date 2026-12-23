package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import net.minecraft.world.entity.LivingEntity;

final class MirrorBossWarningRing {
    private MirrorBossWarningRing() {
    }

    static void spawn(LivingEntity entity, MirrorBossSkillConfig.Settings settings, int lifetimeTicks,
                      String skillLabel, String reason) {
        spawn(entity, settings, lifetimeTicks, WarningColor.YELLOW, skillLabel, reason);
    }

    static void spawnRed(LivingEntity entity, MirrorBossSkillConfig.Settings settings, int lifetimeTicks,
                         String skillLabel, String reason) {
        spawn(entity, settings, lifetimeTicks, WarningColor.RED, skillLabel, reason);
    }

    static void spawnPurple(LivingEntity entity, MirrorBossSkillConfig.Settings settings, int lifetimeTicks,
                            String skillLabel, String reason) {
        spawn(entity, settings, lifetimeTicks, WarningColor.PURPLE, skillLabel, reason);
    }

    private static void spawn(LivingEntity entity, MirrorBossSkillConfig.Settings settings, int lifetimeTicks,
                              WarningColor color, String skillLabel, String reason) {
        if (!settings.warningEnabled || lifetimeTicks <= 0) {
            return;
        }

        switch (color) {
            case RED -> StarFantasyVfx.redWarningRing(entity, lifetimeTicks, settings.warningRadius, settings.warningHeight);
            case PURPLE -> StarFantasyVfx.purpleWarningRing(entity, lifetimeTicks, settings.warningRadius, settings.warningHeight);
            case YELLOW -> StarFantasyVfx.warningRing(entity, lifetimeTicks, settings.warningRadius, settings.warningHeight);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} spawned {} warning reason={} radius={} height={} lifetimeTicks={} entityId={}.",
                    entity.getUUID(), skillLabel, reason, settings.warningRadius, settings.warningHeight,
                    lifetimeTicks, entity.getId());
        }
    }

    private enum WarningColor {
        YELLOW,
        RED,
        PURPLE
    }
}
