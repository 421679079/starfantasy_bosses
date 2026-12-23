package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.library.vfx.StarFantasyVfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossAfterimages {
    private MirrorBossAfterimages() {
    }

    public static void spawnTrail(MirrorBossEntity boss, Vec3 from, Vec3 to,
                                  MirrorBossSkillConfig.Settings settings, int count) {
        MirrorBossSkillConfig.Afterimage afterimage = MirrorBossSkillConfig.afterimage();
        if (!afterimage.enabled || count <= 0 || afterimage.lifetimeTicks <= 0) {
            return;
        }
        if (!(boss.level() instanceof ServerLevel)) {
            return;
        }
        if (from.distanceToSqr(to) < 1.0E-4D) {
            return;
        }

        StarFantasyVfx.afterimageTrail(
                boss,
                from,
                to,
                count,
                afterimage.lifetimeTicks,
                afterimage.color,
                (float) afterimage.alpha
        );
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} afterimage trail from={} to={} count={} lifetime={} color={} alpha={}.",
                    boss.getUUID(), from, to, count, afterimage.lifetimeTicks, afterimage.color, afterimage.alpha);
        }
    }
}
