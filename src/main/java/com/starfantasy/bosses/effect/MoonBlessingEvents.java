package com.starfantasy.bosses.effect;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.MoonGuardActivationMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class MoonBlessingEvents {
    private MoonBlessingEvents() {}

    private static boolean blueMoonProtects(LivingEntity entity, DamageSource source) {
        return entity.hasEffect(StarFantasyBossMobEffectRegistry.BLUE_MOON_BLESSING.get())
                && (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        if (blueMoonProtects(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hurt(LivingHurtEvent event) {
        if (blueMoonProtects(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void death(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !entity.hasEffect(StarFantasyBossMobEffectRegistry.YELLOW_MOON_GUARD.get())) return;
        event.setCanceled(true);
        if (!event.isCanceled()) return;
        entity.removeEffect(StarFantasyBossMobEffectRegistry.YELLOW_MOON_GUARD.get());
        entity.setHealth(1);
        entity.fallDistance = 0;
        entity.clearFire();
        entity.invulnerableTime = 20;
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1, false, false, true));
        entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1, false, false, true));
        entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0, false, false, true));
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity),
                new MoonGuardActivationMessage(entity.getId()));
    }
}
