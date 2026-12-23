package com.starfantasy.bosses.mixin.client;

import com.starfantasy.mirrorboss.client.blade.YsmBladeHooks;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.elfmcys.yesstevemodel.oOoOoO0O000OOoo000O0OO00",remap=false)
public abstract class YsmMirrorBladeQueryMixin {
    @Inject(method="O00OOOooOoooOoo0o0o0oO0O",at=@At("HEAD"),cancellable=true)
    private void starFantasy$query(String name,@Coerce Object function,CallbackInfo ci) {
        if (YsmBladeHooks.wrapQuery(this,name,function)) ci.cancel();
    }
}
