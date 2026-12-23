package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.RuinGraderConfig;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.library.combat.StarFantasyDamageTypeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class RuinGraderCombatEvents {
    private RuinGraderCombatEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof RuinGraderEntity boss) || boss.level().isClientSide
                || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        double amount = event.getAmount() * (1.0D - RuinGraderConfig.fixedDamageReduction());
        if (event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)
                || event.getSource().is(StarFantasyDamageTypeTags.MAGIC_DAMAGE)) {
            amount *= 1.0D - RuinGraderConfig.magicDamageReduction();
        }
        if (!boss.isPostureStunnedForDamage()) amount *= RuinGraderConfig.damageTakenMultiplier();
        event.setAmount((float) amount);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof RuinGraderEntity boss)
                || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        if (boss.combatHealthLocked() || boss.combatHealthProtection().invulnerabilityTicks() > 0) {
            event.setAmount(0.0F);
        } else if (boss.combatDamageCap() > 0.0D) {
            event.setAmount(Math.min(event.getAmount(), (float) boss.combatDamageCap()));
        }
    }
}
