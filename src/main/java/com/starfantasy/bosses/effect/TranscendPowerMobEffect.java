package com.starfantasy.bosses.effect;

import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

public class TranscendPowerMobEffect extends MobEffect {
    private static final int RANK_REFRESH_INTERVAL_TICKS = 20;
    private static final double RANK_BOOST_LEVELS = 1000.0D;

    public TranscendPowerMobEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFE28A);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration > 0 && duration % RANK_REFRESH_INTERVAL_TICKS == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (ModList.get().isLoaded("slashblade")) {
            SlashBladeCompat.addConcentrationRankLevels(entity, RANK_BOOST_LEVELS);
        }
    }
}
