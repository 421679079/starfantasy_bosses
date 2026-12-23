package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.effect.OppressionMobEffect;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class OppressionStunInput {
    @SubscribeEvent public static void interact(InputEvent.InteractionKeyMappingTriggered event) {
        if((event.isAttack()||event.isUseItem())&&OppressionMobEffect.immobilized(Minecraft.getInstance().player)) {
            event.setCanceled(true);event.setSwingHand(false);
        }
    }
    private OppressionStunInput(){}
}
