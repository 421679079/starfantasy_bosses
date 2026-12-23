package com.starfantasy.bosses.gravity;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class GravityEvents {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void applicable(MobEffectEvent.Applicable event) {
        var effect = event.getEffectInstance().getEffect();
        if (effect == StarFantasyBossMobEffectRegistry.GRAVITY_ANOMALY.get() && GravityState.hasReversal(event.getEntity())
                || effect == StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get() && event.getEntity().getY() > GravityState.MAX_Y)
            event.setResult(Event.Result.DENY);
    }
    @SubscribeEvent public static void added(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() == StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get()) {
            event.getEntity().removeEffect(StarFantasyBossMobEffectRegistry.GRAVITY_ANOMALY.get());
            event.getEntity().resetFallDistance();
        }
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        var living = event.getEntity();
        var reversal = living.getEffect(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get());
        if (reversal == null) return;
        if (living.getY() > GravityState.MAX_Y || !living.isAlive()) {
            if (!living.level().isClientSide) living.removeEffect(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get());
            return;
        }
        if (living instanceof Player player && carriesStaff(player)) {
            reversal.update(new MobEffectInstance(reversal.getEffect(), GravityState.REVERSAL_TICKS + 1,
                    reversal.getAmplifier(), reversal.isAmbient(), reversal.isVisible(), reversal.showIcon()));
        }
    }
    private static boolean carriesStaff(Player player) {
        if (player.getOffhandItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())) return true;
        for (var stack : player.getInventory().items) {
            if (stack.is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())) return true;
        }
        return false;
    }
    public static void reset(Player player) {
        GravityFieldEntity.finish(player);
        player.stopUsingItem();
        player.removeEffect(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get());
        player.removeEffect(StarFantasyBossMobEffectRegistry.GRAVITY_ANOMALY.get());
        player.resetFallDistance();
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) { reset(event.getEntity()); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { reset(event.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { reset(event.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { reset(event.getEntity()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof Player player) reset(player);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { GravityFieldEntity.clear(); }
    private GravityEvents() {}
}
