package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.world.inventory.SmithingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public abstract class StarsteelSmithingTemplateMixin {
    @Inject(method = "shrinkStackInSlot", at = @At("HEAD"), cancellable = true)
    private void starsteel$retainTemplate(int slot, CallbackInfo ci) {
        if (slot != 0) return;
        var template = ((SmithingMenu) (Object) this).getSlot(slot).getItem();
        if (template.is(StarFantasyBossItemRegistry.STARSTEEL_UPGRADE_TEMPLATE.get())
                || template.is(StarFantasyBossItemRegistry.QUESTIONING_US.get())) {
            ci.cancel();
        }
    }
}
