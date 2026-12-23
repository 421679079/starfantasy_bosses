package com.starfantasy.mirrorboss.compat.slashblade;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank;
import mods.flammpfeil.slashblade.capability.mobeffect.CapabilityMobEffect;
import mods.flammpfeil.slashblade.capability.mobeffect.IMobEffectState;
import net.minecraft.world.entity.LivingEntity;
import java.util.Optional;
public final class OptionalSlashBladeHooks {
    public static boolean hasActiveSlashBladeUntouchable(LivingEntity entity) {
        if (entity == null || entity.level() == null) {
            return false;
        }
        long now = entity.level().getGameTime();
        return entity.getCapability(CapabilityMobEffect.MOB_EFFECT)
                .map(state -> state.getUntouchableTimeOut()
                        .filter(timeout -> now < timeout)
                .isPresent())
                .orElse(false);
    }
    public static void addConcentrationRankLevels(LivingEntity entity, double displayedLevels) {
        if (entity == null || entity.level().isClientSide() || displayedLevels <= 0.0D) {
            return;
        }
        entity.getCapability(CapabilityConcentrationRank.RANK_POINT).ifPresent(rank -> {
            long rawPoints = Math.max(1L, Math.round(displayedLevels * rank.getUnitCapacity()));
            rank.addRankPoint(entity, rawPoints);
        });
    }
    public static boolean clearSlashBladeJustGuardUntouchable(LivingEntity target, boolean debugLog, String label) {
        return target.getCapability(CapabilityMobEffect.MOB_EFFECT)
                .map(state -> clearSlashBladeJustGuardUntouchableState(target, state, debugLog, label))
                .orElse(false);
    }
    public static boolean clearSlashBladeJustGuardUntouchableState(LivingEntity target, IMobEffectState state,
                                                                    boolean debugLog, String label) {
        long gameTime = target.level().getGameTime();
        Optional<Long> timeout = state.getUntouchableTimeOut();
        if (timeout.isEmpty() || timeout.get() <= gameTime) {
            return false;
        }

        long remainingTicks = timeout.get() - gameTime;
        state.clearUntouchableTimeOut(false);
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss cleared SlashBlade just-guard untouchable target={} label={} remainingTicks={}.",
                    target.getUUID(), label, remainingTicks);
        }
        return true;
    }
    public static boolean isSlashEffect(net.minecraft.world.entity.Entity entity) { return entity instanceof mods.flammpfeil.slashblade.entity.EntitySlashEffect; }
}
