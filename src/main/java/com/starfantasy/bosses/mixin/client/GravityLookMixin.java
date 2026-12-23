package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public abstract class GravityLookMixin {
    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double starfantasy$mouseYaw(double value) {
        return (Object)this == Minecraft.getInstance().player && GravityState.inverted((Entity)(Object)this) ? -value : value;
    }
    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double starfantasy$mousePitch(double value) {
        return (Object)this == Minecraft.getInstance().player && GravityState.inverted((Entity)(Object)this) ? -value : value;
    }
}
