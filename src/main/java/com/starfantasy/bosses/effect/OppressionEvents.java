package com.starfantasy.bosses.effect;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class OppressionEvents {
    @SubscribeEvent public static void added(MobEffectEvent.Added event) {
        if(event.getEntity() instanceof Player&&event.getEffectInstance().getEffect()==StarFantasyBossMobEffectRegistry.OPPRESSION.get())
            event.getEntity().stopUsingItem();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void remove(MobEffectEvent.Remove event) {
        if(OppressionMobEffect.protectsRemoval(event.getEntity(),event.getEffect()))event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        if(!event.getEntity().level().isClientSide)OppressionMobEffect.clearAfterCinematic(event.getEntity());
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(!OppressionMobEffect.immobilized(event.player))return;
        event.player.setDeltaMovement(Vec3.ZERO);event.player.fallDistance=0;event.player.setSprinting(false);
        event.player.stopUsingItem();
        if(event.player.isPassenger())event.player.stopRiding();
    }
    @SubscribeEvent public static void attack(AttackEntityEvent event) {
        if(OppressionMobEffect.immobilized(event.getEntity()))event.setCanceled(true);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent event) {
        if(event.isCancelable()&&OppressionMobEffect.immobilized(event.getEntity()))event.setCanceled(true);
    }
    @SubscribeEvent public static void useItem(LivingEntityUseItemEvent event) {
        if(event.isCancelable()&&OppressionMobEffect.immobilized(event.getEntity()))event.setCanceled(true);
    }
    @SubscribeEvent public static void breakBlock(BlockEvent.BreakEvent event) {
        if(OppressionMobEffect.immobilized(event.getPlayer()))event.setCanceled(true);
    }
    @SubscribeEvent public static void placeBlock(BlockEvent.EntityPlaceEvent event) {
        if(OppressionMobEffect.immobilized(event.getEntity()))event.setCanceled(true);
    }
    @SubscribeEvent public static void fillBucket(FillBucketEvent event) {
        if(OppressionMobEffect.immobilized(event.getEntity()))event.setCanceled(true);
    }
    private OppressionEvents(){}
}
