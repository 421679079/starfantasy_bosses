package com.starfantasy.bosses.compat.slashblade;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class SlashBladeStunImmunityEvents {
    private SlashBladeStunImmunityEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        protectIfLoaded(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        protectIfLoaded(event.getEntity());
    }

    private static void protectIfLoaded(Entity entity) {
        if (ModList.get().isLoaded("slashblade")) {
            SlashBladeStunImmunity.protect(entity);
        }
    }
}
