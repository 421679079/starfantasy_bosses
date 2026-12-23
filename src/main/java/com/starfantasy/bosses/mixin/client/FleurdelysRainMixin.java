package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.fleurdelys.FleurdelysBladeRain;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class FleurdelysRainMixin {
    @Inject(method="getRainLevel(F)F",at=@At("RETURN"),cancellable=true)
    private void lightBlade$localRain(float partial,CallbackInfoReturnable<Float> cir) {
        if(FleurdelysBladeRain.activeFor((Level)(Object)this,partial))cir.setReturnValue(1f);
    }
}
