package com.starfantasy.bosses.effect;

import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public class DivineShacklesMobEffect extends MobEffect {
    private static final String MAX_HEALTH_MODIFIER_UUID = "80a83907-dab9-4b63-9de9-9fa7dd246f51";
    private static final ThreadLocal<Boolean> BOSS_DEATH_CLEANUP = ThreadLocal.withInitial(() -> false);

    public DivineShacklesMobEffect() {
        super(MobEffectCategory.NEUTRAL, 0xE8B84A);
        this.addAttributeModifier(Attributes.MAX_HEALTH, MAX_HEALTH_MODIFIER_UUID,
                -0.05D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    public static boolean isBossDeathCleanupInProgress() {
        return BOSS_DEATH_CLEANUP.get();
    }

    public static void runBossDeathCleanup(Runnable cleanup) {
        BOSS_DEATH_CLEANUP.set(true);
        try {
            cleanup.run();
        } finally {
            BOSS_DEATH_CLEANUP.set(false);
        }
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return List.of();
    }
}
