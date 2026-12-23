package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.OoOo0oO0O0OO00O00OOoOo0o", remap = false)
public abstract class YsmPolearmPoseCategoryMixin {
    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true)
    private static void starfantasy$polearmPose(String prefix, LivingEntity holder, InteractionHand hand,
                                               CallbackInfoReturnable<String> result) {
        if (!(holder instanceof Player)) return;
        var stack = holder.getItemInHand(hand);
        if (!PolearmItems.isHalberd(stack) && !PolearmItems.isSpear(stack)) return;
        switch (prefix) {
            case "hold_mainhand:", "hold_offhand:" ->
                    result.setReturnValue(prefix + "spear");
        }
    }
}
