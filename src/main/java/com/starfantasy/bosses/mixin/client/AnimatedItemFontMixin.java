package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.text.BossItemNameRenderer;
import com.starfantasy.bosses.item.BossItemNameAnimation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Font.class, priority = 900)
public abstract class AnimatedItemFontMixin {
    @ModifyVariable(method = "getFontSet", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation starfantasyBossItem$font(ResourceLocation font) {
        return BossItemNameAnimation.effect(font) != null ? Style.DEFAULT_FONT : font;
    }
    @Inject(method = "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I", at = @At("HEAD"), cancellable = true)
    private void starfantasyBossItem$component(Component text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, CallbackInfoReturnable<Integer> cir) {
        FormattedCharSequence sequence = text.getVisualOrderText();
        if (BossItemNameRenderer.hasEffect(sequence)) cir.setReturnValue(BossItemNameRenderer.draw((Font)(Object)this, sequence, x, y, color, shadow, pose, buffers, mode, background, light));
    }
    @Inject(method = "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I", at = @At("HEAD"), cancellable = true)
    private void starfantasyBossItem$sequence(FormattedCharSequence text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, CallbackInfoReturnable<Integer> cir) {
        if (BossItemNameRenderer.hasEffect(text)) cir.setReturnValue(BossItemNameRenderer.draw((Font)(Object)this, text, x, y, color, shadow, pose, buffers, mode, background, light));
    }
}
