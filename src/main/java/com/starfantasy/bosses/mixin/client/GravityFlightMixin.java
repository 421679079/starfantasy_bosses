package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LocalPlayer.class)
public abstract class GravityFlightMixin {
    @ModifyArg(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Abilities;getFlyingSpeed()F")), index = 1)
    private double starfantasy$invertedFlight(double lift) {
        LocalPlayer self = (LocalPlayer)(Object)this;
        return self.getAbilities().flying && GravityState.inverted(self) ? -lift : lift;
    }
}
