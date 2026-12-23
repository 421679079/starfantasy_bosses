package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.entity.denia.DeniaFinalArtLongHandEntity;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class TranscendPowerTeamColorMixin {
    private static final int TRANSCEND_POWER_OUTLINE_COLOR = 0xFFE28A;

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void starfantasy$useTranscendPowerOutlineColor(CallbackInfoReturnable<Integer> callbackInfo) {
        Entity entity = (Entity) (Object) this;
        if(entity instanceof LivingEntity living&&living.hasEffect(StarFantasyBossMobEffectRegistry.OPPRESSION.get())) {
            callbackInfo.setReturnValue(com.starfantasy.bosses.effect.OppressionMobEffect.OUTLINE_COLOR);return;
        }
        if (entity instanceof LivingEntity living
                && living.hasEffect(StarFantasyBossMobEffectRegistry.TRANSCEND_POWER.get())) {
            callbackInfo.setReturnValue(TRANSCEND_POWER_OUTLINE_COLOR);
            return;
        }
        if (entity instanceof MirrorBossEntity mirrorBoss && mirrorBoss.hasMirrorOutline()) {
            callbackInfo.setReturnValue(mirrorBoss.getMirrorOutlineColor());
            return;
        }
        if (entity instanceof DeniaFinalArtLongHandEntity) {
            callbackInfo.setReturnValue(DeniaFinalArtLongHandEntity.OUTLINE_COLOR);
        }
    }
}
