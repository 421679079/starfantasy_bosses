package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.YsmBootDash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.oo000oooo0OOoo00O0o0OOOO", priority = 1100, remap = false)
public abstract class YsmBootControllerMixin {
    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/elfmcys/yesstevemodel/OO00O0o0OooOOOo00OO00o00;Lcom/elfmcys/yesstevemodel/O0Oooo00oOo00O00OoOOOooO;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void starFantasy$bootDash(@Coerce Object context, @Coerce Object variables, boolean sounds, CallbackInfo ci) {
        if (YsmBootDash.render(this, context, variables, sounds)) ci.cancel();
    }
}
