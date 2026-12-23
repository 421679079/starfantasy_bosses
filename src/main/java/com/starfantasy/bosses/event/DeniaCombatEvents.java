package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaArcBladeEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.library.posture.PerfectGuardEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DeniaCombatEvents {
    private DeniaCombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void redirectFinalArtAggro(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getNewTarget() instanceof DeniaEntity denia) {
            event.setNewTarget(denia.finalArtTargetFor(mob));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeniaHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof DeniaEntity denia)) {
            return;
        }

        event.setAmount(denia.applyIncomingDamageReductions(event.getSource(), event.getAmount()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeniaDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof DeniaEntity denia) {
            float finalDamage = denia.clampFinalDamage(event.getSource(), event.getAmount());
            event.setAmount(finalDamage);
        }
    }

    @SubscribeEvent
    public static void onPlayerPerfectGuardedDeniaAttack(PerfectGuardEvent event) {
        ServerPlayer player = event.getPlayer();
        DamageSource source = event.getSource();
        if (source != null && source.getDirectEntity() instanceof DeniaArcBladeEntity blade
                && blade.tryReflectFromPerfectGuard(player)) {
            return;
        }

        DeniaEntity denia = findDeniaAttacker(source);
        if (denia == null) {
            return;
        }

        denia.recordPosturePerfectGuard(player);
    }

    private static DeniaEntity findDeniaAttacker(DamageSource source) {
        if (source == null) {
            return null;
        }

        Entity direct = source.getDirectEntity();
        if (direct instanceof DeniaEntity denia) {
            return denia;
        }

        Entity attacker = source.getEntity();
        return attacker instanceof DeniaEntity denia ? denia : null;
    }
}
