package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class VoidWormHopeCameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow public abstract Vec3 getPosition();
    @Shadow public abstract float getYRot();
    @Shadow public abstract float getXRot();
    @Shadow private boolean detached;
    @Inject(method="setup",at=@At("TAIL"))
    private void starfantasy$hopeCamera(BlockGetter level,Entity entity,boolean thirdPerson,boolean reverse,float partial,CallbackInfo ci) {
        var view=VoidWormHopeSceneClient.camera(getPosition(),getYRot(),getXRot(),partial);
        if(view!=null){
            setPosition(view.position());setRotation(view.yaw(),view.pitch());
            boolean close=com.starfantasy.bosses.client.voidworm.VoidWormSupportClient.locked()
                    &&view.position().distanceToSqr(entity.position().add(0,.9,0))<9;
            detached=thirdPerson||!close;
        }
    }
}
