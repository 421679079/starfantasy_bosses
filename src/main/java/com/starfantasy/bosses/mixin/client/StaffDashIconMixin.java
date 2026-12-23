package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.polearm.StaffDashBorder;
import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class StaffDashIconMixin {
    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", shift = At.Shift.AFTER))
    private void starfantasy$staffIcon(LivingEntity entity, Level level, ItemStack stack, int x, int y,
                                        int seed, int depth, CallbackInfo ci) {
        if (PolearmItems.isStaff(stack)) StaffDashBorder.render((GuiGraphics)(Object)this, stack);
    }
}
