package com.starfantasy.mirrorboss;

import com.starfantasy.library.posture.PerfectGuardEvent;
import com.starfantasy.library.posture.SlashBladePerfectGuardEvent;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

final class MirrorBossFutureInputEvents {
    private static final List<PendingUntouchableClear> PENDING_UNTOUCHABLE_CLEARS = new ArrayList<>();

    public static void clearRuntimeState() {
        PENDING_UNTOUCHABLE_CLEARS.clear();
    }

    private MirrorBossFutureInputEvents() {
    }

    static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            notifyTargetedBosses(player);
        }
    }

    static void onPlayerPerfectGuardedFutureShadowAttack(PerfectGuardEvent event) {
        ServerPlayer player = event.getPlayer();
        MirrorBossFutureShadowEntity shadow = findFutureShadowAttacker(event.getSource());
        if (shadow != null && shadow.tryMarkFuturePerfectGuard(player)) {
            if (event instanceof SlashBladePerfectGuardEvent) {
                scheduleClearJustGuardUntouchable(player);
            }
        }
    }

    static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || PENDING_UNTOUCHABLE_CLEARS.isEmpty()) {
            return;
        }

        Iterator<PendingUntouchableClear> iterator = PENDING_UNTOUCHABLE_CLEARS.iterator();
        while (iterator.hasNext()) {
            PendingUntouchableClear pending = iterator.next();
            pending.ticksRemaining--;
            if (pending.ticksRemaining > 0) {
                continue;
            }

            ServerLevel level = event.getServer().getLevel(pending.dimension);
            if (level != null) {
                Player player = level.getPlayerByUUID(pending.playerId);
                if (player instanceof ServerPlayer serverPlayer) {
                    MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
                    SlashBladeCompat.clearActiveSlashBladeUntouchable(serverPlayer, settings.debugLog,
                            "combo_future_just_guard_next_tick");
                }
            }
            iterator.remove();
        }
    }

    private static void scheduleClearJustGuardUntouchable(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ResourceKey<Level> dimension = player.level().dimension();
        UUID playerId = player.getUUID();
        PENDING_UNTOUCHABLE_CLEARS.removeIf(pending -> pending.matches(dimension, playerId));
        PENDING_UNTOUCHABLE_CLEARS.add(new PendingUntouchableClear(dimension, playerId, 1));
    }

    private static MirrorBossFutureShadowEntity findFutureShadowAttacker(DamageSource source) {
        if (source == null) {
            return null;
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof MirrorBossFutureShadowEntity shadow) {
            return shadow;
        }
        Entity attacker = source.getEntity();
        return attacker instanceof MirrorBossFutureShadowEntity shadow ? shadow : null;
    }

    private static void notifyTargetedBosses(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof MirrorBossEntity boss && boss.isMirrorTarget(player)) {
                    boss.handleMirrorFutureJumpInput(player);
                }
            }
        }
    }

    private static final class PendingUntouchableClear {
        private final ResourceKey<Level> dimension;
        private final UUID playerId;
        private int ticksRemaining;

        private PendingUntouchableClear(ResourceKey<Level> dimension, UUID playerId, int ticksRemaining) {
            this.dimension = dimension;
            this.playerId = playerId;
            this.ticksRemaining = ticksRemaining;
        }

        private boolean matches(ResourceKey<Level> dimension, UUID playerId) {
            return this.dimension.equals(dimension) && this.playerId.equals(playerId);
        }
    }
}
