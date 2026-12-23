package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.compat.FleurdelysBetterCombatCompat;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.bettercombat.logic.WeaponRegistry", remap = false)
public abstract class FleurdelysBetterCombatMixin {
    @Inject(method = "getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;", at = @At("RETURN"), cancellable = true, remap = false)
    private static void fleurdelys$configuredRange(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        Object adjusted = FleurdelysBetterCombatCompat.attributes(stack, cir.getReturnValue());
        if (adjusted != cir.getReturnValue()) cir.setReturnValue(adjusted);
    }
}
