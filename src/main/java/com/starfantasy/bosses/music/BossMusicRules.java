package com.starfantasy.bosses.music;

import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class BossMusicRules {
    public static boolean shouldKeepPlaying(LivingEntity owner) {
        if (!owner.isAlive() || owner.isRemoved()) return false;
        if (owner instanceof CorruptedHeroEntity hero)
            return hero.isCombatMusicActive() && !hero.isSummonIntroRendering() && !hero.isPlayingDeathAnimation();
        if (owner instanceof DeniaEntity denia)
            return denia.isArenaActive() && !denia.isPlayingDeathAnimation();
        if (owner instanceof VoidWormEntity worm)
            return worm.isCombatMusicActive() && worm.finalCinematicStage()<3;
        if (owner instanceof MirrorBossEntity mirror) {
            if (!mirror.isMirrorCombatMusicActive() || mirror.isMirrorPredictionShadow()
                    || mirror.isMirrorUnengaged() || mirror.isMirrorFinaleSkillActiveForMusic()) return false;
            Player target = mirror.getMirrorTargetUuid().map(uuid -> mirror.level().getPlayerByUUID(uuid)).orElse(null);
            return target == null || target.isAlive() && !target.isCreative() && !target.isSpectator();
        }
        return owner instanceof Mob mob && mob.getTarget() instanceof Player;
    }

    public static boolean shouldFadeImmediately(LivingEntity owner) {
        if (owner instanceof CorruptedHeroEntity hero) return hero.isPlayingDeathAnimation();
        if (owner instanceof DeniaEntity denia) return denia.isPlayingDeathAnimation();
        if (owner instanceof VoidWormEntity worm) return worm.isDying() || worm.finalCinematicStage()>=3;
        return owner instanceof MirrorBossEntity mirror && !shouldKeepPlaying(mirror);
    }

    private BossMusicRules() {}
}
