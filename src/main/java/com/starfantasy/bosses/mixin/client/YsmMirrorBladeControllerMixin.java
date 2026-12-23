package com.starfantasy.bosses.mixin.client;

import com.starfantasy.mirrorboss.client.blade.YsmBladeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.oo000oooo0OOoo00O0o0OOOO", remap = false)
public abstract class YsmMirrorBladeControllerMixin {
    @Unique private int starFantasy$clearRevision;

    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/elfmcys/yesstevemodel/OO00O0o0OooOOOo00OO00o00;Lcom/elfmcys/yesstevemodel/O0Oooo00oOo00O00OoOOOooO;Z)V", at = @At("HEAD"))
    private void starFantasy$interruptSwing(@Coerce Object context, @Coerce Object data, boolean update, CallbackInfo ci) {
        com.starfantasy.bosses.client.YsmWeaponGuardPose.alignDash(context);
        if (!"player.swing".equals(YsmBladeHooks.invoke(this, "Oo0Oo0o00O00Oo0OOoOOoooo"))) return;
        var boss = YsmBladeHooks.fromContext(context);
        if (boss == null) return;
        int revision = boss.getBladeMotion().getInt("clearRevision");
        if (revision == starFantasy$clearRevision) return;
        starFantasy$clearRevision = revision;
        YsmBladeHooks.invoke(this, "O00OOOooOoooOoo0o0o0oO0O");
    }
}
