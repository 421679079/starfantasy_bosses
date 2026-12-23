package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.YsmWeaponGuardPose;
import java.util.ArrayDeque;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.OOoo0o0oO000ooO0Oo00OoOo", remap = false)
public abstract class YsmWeaponGuardMixin {
    @Unique private static final String STARFANTASY_DRAW = "Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/elfmcys/yesstevemodel/o0O0oOooOo0OoOo0oOo00O00;Lnet/minecraft/resources/ResourceLocation;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    @Unique private final ArrayDeque<Runnable> starfantasy$guardPasses = new ArrayDeque<>();

    @Inject(method = STARFANTASY_DRAW, at = @At(value = "INVOKE",
            target = "Lcom/elfmcys/yesstevemodel/o0O0oOooOo0OoOo0oOo00O00;OOOoOO000000o0o0oOooo0o0()Lcom/elfmcys/yesstevemodel/OOOO0O0O000O000000oOOO0o;"))
    private void starfantasy$pose(@Coerce Object model, ResourceLocation texture, float yaw, float partial,
            PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        starfantasy$guardPasses.push(YsmWeaponGuardPose.apply(model, partial));
    }

    @Inject(method = STARFANTASY_DRAW, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", remap = true))
    private void starfantasy$restore(@Coerce Object model, ResourceLocation texture, float yaw, float partial,
            PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        starfantasy$guardPasses.pop().run();
    }
}
