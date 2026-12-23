package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.posture.PerfectGuardEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class CorruptedHeroCombatEvents {
    private CorruptedHeroCombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCorruptedHeroHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof CorruptedHeroEntity boss)) {
            return;
        }

        event.setAmount(boss.applyNormalDamageTakenMultiplier(event.getSource(), event.getAmount()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCorruptedHeroDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof CorruptedHeroEntity boss)) {
            return;
        }

        event.setAmount(boss.clampFinalDamageForPhaseLock(event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void onPlayerPerfectGuardedCorruptedHeroAttack(PerfectGuardEvent event) {
        ServerPlayer player = event.getPlayer();
        CorruptedHeroEntity boss = findCorruptedHeroAttacker(event.getSource());
        if (boss == null) {
            return;
        }

        boss.recordPosturePerfectGuard(player);
    }

    private static CorruptedHeroEntity findCorruptedHeroAttacker(DamageSource source) {
        if (source == null) {
            return null;
        }

        Entity direct = source.getDirectEntity();
        if (direct instanceof CorruptedHeroEntity boss) {
            return boss;
        }

        Entity attacker = source.getEntity();
        return attacker instanceof CorruptedHeroEntity boss ? boss : null;
    }
}
