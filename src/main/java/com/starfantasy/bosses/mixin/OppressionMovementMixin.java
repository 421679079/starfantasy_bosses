package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.effect.OppressionMobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class OppressionMovementMixin {
    @Inject(method="move",at=@At("HEAD"),cancellable=true)
    private void starfantasy$stopOppressedPlayer(MoverType type,Vec3 movement,CallbackInfo ci) {
        var entity=(Entity)(Object)this;
        if(OppressionMobEffect.immobilized(entity)){entity.setDeltaMovement(Vec3.ZERO);ci.cancel();}
    }
}
