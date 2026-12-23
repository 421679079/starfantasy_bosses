package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.entity.voidworm.VoidWormWebArena;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class VoidWormArenaMovementMixin {
    @Unique private boolean starfantasy$settingArenaPosition;
    @ModifyVariable(method="move",at=@At("HEAD"),argsOnly=true)
    private Vec3 starfantasy$clipArenaMove(Vec3 movement){return VoidWormWebArena.movement((Entity)(Object)this,movement);}
    @Inject(method="setPosRaw",at=@At("HEAD"),cancellable=true)
    private void starfantasy$clipDirectPosition(double x,double y,double z,CallbackInfo ci) {
        if(starfantasy$settingArenaPosition)return;
        var entity=(Entity)(Object)this;var requested=new Vec3(x,y,z);var safe=VoidWormWebArena.constrain(entity,requested);
        if(safe.equals(requested))return;
        starfantasy$settingArenaPosition=true;
        try{entity.setPosRaw(safe.x,safe.y,safe.z);}finally{starfantasy$settingArenaPosition=false;}
        VoidWormWebArena.trimVelocity(entity,safe);ci.cancel();
    }
}
