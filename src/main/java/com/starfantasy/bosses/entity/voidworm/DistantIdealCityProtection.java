package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DistantIdealCityProtection {
    public enum Protection { NONE, REDUCE_DAMAGE }
    private static final Map<ServerLevel, Set<DistantIdealCityShieldEntity>> DOMAINS = new IdentityHashMap<>();
    private static final Map<Player, RawHit> RAW_HITS = new WeakHashMap<>();
    private record RawHit(DamageSource source, float amount, long time) {}

    private DistantIdealCityProtection() {}

    public static boolean activate(ServerPlayer player, int durationTicks) {
        if (player == null || !player.isAlive() || player.isSpectator()) return false;
        var domain = new DistantIdealCityShieldEntity(player, durationTicks);
        if (!player.serverLevel().addFreshEntity(domain)) return false;
        track(domain);
        player.addEffect(new MobEffectInstance(StarFantasyBossMobEffectRegistry.DISTANT_IDEAL_CITY.get(),
                DistantIdealCityShieldEntity.UNFOLD_TICKS + domain.durationTicks(), 0, false, false, true));
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new VoidWormExecutionMessage(domain.getUUID(), player.level().dimension().location(), VoidWormExecutionMessage.IDEAL_CITY_SHIELD, 0));
        return true;
    }

    static void track(DistantIdealCityShieldEntity domain) {
        if (domain.level() instanceof ServerLevel level && !domain.isRemoved())
            DOMAINS.computeIfAbsent(level, ignored -> new HashSet<>()).add(domain);
    }

    public static Protection protectionFor(Player player) {
        if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) return Protection.NONE;
        Set<DistantIdealCityShieldEntity> domains = DOMAINS.get(level);
        if (domains == null) return Protection.NONE;
        Protection result = Protection.NONE;
        var iterator = domains.iterator();
        while (iterator.hasNext()) {
            var domain = iterator.next();
            if (domain.isRemoved() || domain.level() != level || domain.age(0) >= domain.totalLifetimeTicks()) { iterator.remove(); continue; }
            if (!domain.isProtecting() || !domain.contains(player)) continue;
            result = Protection.REDUCE_DAMAGE;
        }
        return result;
    }

    public static boolean bypassesDomain(DamageSource source, float originalAmount) {
        return StarFantasyTrueKillHelper.isTrueKill(source)
                || source.is(DamageTypes.GENERIC_KILL) && originalAmount == Float.MAX_VALUE;
    }

    private static boolean bypassesDomain(Player player, DamageSource source, float currentAmount) {
        RawHit original = RAW_HITS.get(player);
        float amount = original != null && original.source() == source && original.time() == player.level().getGameTime()
                ? original.amount() : currentAmount;
        return bypassesDomain(source, amount);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rememberAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            RAW_HITS.put(player, new RawHit(event.getSource(), event.getAmount(), player.level().getGameTime()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || bypassesDomain(player, event.getSource(), event.getAmount())) return;
        if (protectionFor(player) == Protection.REDUCE_DAMAGE) event.setAmount(event.getAmount() * .2F);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !StarFantasyTrueKillHelper.isTrueKill(event.getSource())
                && consumeProtection(player)) event.setCanceled(true);
    }

    public static boolean consumeProtection(ServerPlayer player) {
        if (player == null || player.isSpectator() || !player.removeEffect(StarFantasyBossMobEffectRegistry.DISTANT_IDEAL_CITY.get())) return false;
        player.setHealth(player.getMaxHealth());
        player.deathTime = 0;
        player.fallDistance = 0;
        player.clearFire();
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY()+1, player.getZ(), 30, .5, .8, .5, .1);
        player.serverLevel().playSound(player, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1F, 1F);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new VoidWormExecutionMessage(UUID.randomUUID(), player.level().dimension().location(), VoidWormExecutionMessage.PROTECT, 0));
        return true;
    }

    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof DistantIdealCityShieldEntity domain && event.getLevel() instanceof ServerLevel level) {
            var domains = DOMAINS.get(level);
            if (domains != null) { domains.remove(domain); if (domains.isEmpty()) DOMAINS.remove(level); }
        }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { RAW_HITS.remove(event.getEntity()); }
    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            DOMAINS.remove(level);
            RAW_HITS.keySet().removeIf(player -> player.level() == level);
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { DOMAINS.clear(); RAW_HITS.clear(); }
}
