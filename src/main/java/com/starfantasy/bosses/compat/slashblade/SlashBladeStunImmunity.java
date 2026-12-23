package com.starfantasy.bosses.compat.slashblade;

import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtCoreEntity;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import mods.flammpfeil.slashblade.capability.mobeffect.CapabilityMobEffect;
import net.minecraft.world.entity.Entity;

final class SlashBladeStunImmunity {
    private SlashBladeStunImmunity() {
    }

    static void protect(Entity entity) {
        if (!(entity instanceof CorruptedHeroEntity || entity instanceof DeniaEntity
                || entity instanceof RuinGraderEntity
                || entity instanceof DeniaFinalArtCoreEntity
                || entity instanceof VoidWormEntity || entity instanceof VoidWormFinalCoreEntity
                || entity instanceof MirrorBossEntity mirror && !mirror.isMirrorPredictionShadow())) {
            return;
        }
        entity.getCapability(CapabilityMobEffect.MOB_EFFECT).ifPresent(state -> {
            state.setStunLimit(0);
            state.clearStunTimeOut();
        });
    }
}
