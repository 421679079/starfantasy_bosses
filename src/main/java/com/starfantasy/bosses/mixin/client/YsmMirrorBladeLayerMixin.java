package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.mirrorboss.client.blade.YsmBladeHooks;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.elfmcys.yesstevemodel.o000Oo0OO0O00Oo0OOoOoooO",remap=false)
public abstract class YsmMirrorBladeLayerMixin {
    @Inject(method="Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/elfmcys/yesstevemodel/oo0OooOO0oOoOoOoo00oO000;FFFFFF)V",at=@At("HEAD"),cancellable=true)
    private void starFantasy$render(PoseStack pose,MultiBufferSource buffer,int light,@Coerce Object model,
                                    float swing,float amount,float partial,float age,float yaw,float pitch,CallbackInfo ci) {
        if (YsmBladeHooks.renderHeld(pose,buffer,light,model,partial)) ci.cancel();
    }
}
