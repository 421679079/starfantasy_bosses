package com.starfantasy.bosses.item;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class BossSummonItem extends Item {
    public static final int SUMMON_COOLDOWN_TICKS = 100;

    public BossSummonItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean canBeHurtBy(DamageSource source) {
        return false;
    }
}
