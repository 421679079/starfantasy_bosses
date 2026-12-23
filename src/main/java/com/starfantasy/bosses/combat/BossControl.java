package com.starfantasy.bosses.combat;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtCoreEntity;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class BossControl {
    private BossControl() {}

    public static boolean protects(LivingEntity entity) {
        return !entity.level().isClientSide && (entity instanceof CorruptedHeroEntity
                || entity instanceof RuinGraderEntity
                || entity instanceof DeniaEntity || entity instanceof DeniaFinalArtCoreEntity
                || entity instanceof VoidWormEntity || entity instanceof VoidWormFinalCoreEntity
                || entity instanceof MirrorBossEntity mirror && !mirror.isMirrorPredictionShadow());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void keepBossTick(LivingEvent.LivingTickEvent event) {
        if (event.isCanceled() && protects(event.getEntity())) {
            event.setCanceled(false);
        }
    }
}
