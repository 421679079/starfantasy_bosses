package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormWormholeSwordEntity;
import com.starfantasy.library.posture.PerfectGuardEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormWormholeGuardEvents {
    @SubscribeEvent public static void perfectGuard(PerfectGuardEvent event) {
        if(event.getSource()!=null&&event.getSource().getDirectEntity() instanceof VoidWormWormholeSwordEntity sword)
            sword.reflectFromGuard(event.getPlayer());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST,receiveCanceled=true)
    public static void shield(ShieldBlockEvent event) {
        if(event.getDamageSource().getDirectEntity() instanceof VoidWormWormholeSwordEntity sword)sword.observeShieldBlock(event);
    }
    private VoidWormWormholeGuardEvents(){}
}
