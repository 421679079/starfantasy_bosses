package com.starfantasy.bosses.client;

import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

public final class MoonGuardClientEffects {
    private MoonGuardClientEffects() {}

    public static void activate(int entityId) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        var entity = minecraft.level.getEntity(entityId);
        if (entity == null) return;
        minecraft.particleEngine.createTrackingEmitter(entity, ParticleTypes.TOTEM_OF_UNDYING, 30);
        minecraft.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.TOTEM_USE, entity.getSoundSource(), 1, 1, false);
        if (entity == minecraft.player) {
            minecraft.gameRenderer.displayItemActivation(new ItemStack(StarFantasyBossItemRegistry.YELLOW_MOON_FRAGMENT.get()));
        }
    }
}
