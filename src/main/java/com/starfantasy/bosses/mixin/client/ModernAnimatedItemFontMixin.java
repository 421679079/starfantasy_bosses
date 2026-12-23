package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.item.BossItemNameAnimation;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "icyllis.modernui.mc.text.TextLayoutEngine", remap = false)
public abstract class ModernAnimatedItemFontMixin {
    @ModifyVariable(method = "getFontCollection", at = @At("HEAD"), argsOnly = true, remap = false)
    private ResourceLocation starfantasyBossItem$font(ResourceLocation font) {
        return BossItemNameAnimation.effect(font) != null ? Style.DEFAULT_FONT : font;
    }
}
