package com.starfantasy.mirrorboss;

import com.starfantasy.bosses.effect.DivineShacklesMobEffect;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossA5ExCrossSwords;
import com.starfantasy.mirrorboss.item.ShiningFinalityBowStrikeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class MirrorBossForgeEvents {
    private MirrorBossForgeEvents() {
    }

    @Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Common {
        private Common() {
        }

        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.getServer() == null) {
                return;
            }
            ShiningFinalityBowStrikeManager.tick(event.getServer());
            MirrorBossA5ExCrossSwords.tickActive(event.getServer());
        }

        @SubscribeEvent
        public static void onPlayerDeath(LivingDeathEvent event) {
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                return;
            }
            if (event.getEntity() instanceof ServerPlayer player) {
                MirrorBossCommonEnabledEvents.clearTargetedBossDivineShackles(player, "death");
            }
        }

        @SubscribeEvent
        public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                return;
            }
            if (event.getEntity() instanceof ServerPlayer player) {
                MirrorBossCommonEnabledEvents.onTargetRespawn(player);
            }
        }

        @SubscribeEvent
        public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                return;
            }
            if (event.getEntity() instanceof ServerPlayer player) {
                MirrorBossCommonEnabledEvents.refreshTargetedBosses(player, "login");
            }
        }

        @SubscribeEvent
        public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                return;
            }
            if (event.getEntity() instanceof ServerPlayer player) {
                MirrorBossCommonEnabledEvents.refreshTargetedBosses(player, "dimension_change");
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onMirrorBossDamage(LivingDamageEvent event) {
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                return;
            }
            if (event.getEntity() instanceof MirrorBossEntity boss) {
                event.setAmount(boss.clampFinalDamageForPhaseLock(event.getSource(), event.getAmount()));
            }
        }

        @SubscribeEvent
        public static void onDivineShacklesRemove(MobEffectEvent.Remove event) {
            if (event.getEffect() != StarFantasyBossMobEffectRegistry.DIVINE_SHACKLES.get()) {
                return;
            }
            if (event.getEntity().isAlive() && !DivineShacklesMobEffect.isBossDeathCleanupInProgress()) {
                event.setCanceled(true);
            }
        }
    }
}
