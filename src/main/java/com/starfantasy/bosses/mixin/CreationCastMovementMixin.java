package com.starfantasy.bosses.mixin;
import com.starfantasy.bosses.halo.CreationCastMovement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(Entity.class)
public abstract class CreationCastMovementMixin {
    @ModifyVariable(method="move",at=@At("HEAD"),argsOnly=true)
    private Vec3 starfantasy$limitCastMove(Vec3 movement){return CreationCastMovement.movement((Entity)(Object)this,movement);}
}