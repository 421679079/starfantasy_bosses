package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.entity.denia.DeniaFinalArtLongHandEntity;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class TranscendPowerGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void starfantasy$showTranscendPowerOutline(Entity entity,
                                                       CallbackInfoReturnable<Boolean> callbackInfo) {
        if (entity instanceof LivingEntity living
                && (living.hasEffect(StarFantasyBossMobEffectRegistry.TRANSCEND_POWER.get())
                    ||living.hasEffect(StarFantasyBossMobEffectRegistry.OPPRESSION.get()))) {
            callbackInfo.setReturnValue(true);
            return;
        }
        if (entity instanceof MirrorBossEntity mirrorBoss && mirrorBoss.hasMirrorOutline()) {
            callbackInfo.setReturnValue(true);
            return;
        }
        if (entity instanceof DeniaFinalArtLongHandEntity) {
            callbackInfo.setReturnValue(true);
        }
    }
}
