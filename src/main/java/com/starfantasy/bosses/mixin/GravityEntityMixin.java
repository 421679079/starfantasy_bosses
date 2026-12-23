package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.gravity.GravityPhysics;
import com.starfantasy.bosses.gravity.GravityAnomalyMotion;
import com.starfantasy.bosses.gravity.GravityState;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class GravityEntityMixin {
    @Shadow private boolean onGroundNoBlocks;
    @Unique private boolean starfantasy$previousGravity;
    @Unique private double starfantasy$ceilingBeforeResize = Double.NaN;

    @ModifyVariable(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 starfantasy$anomalyVelocity(Vec3 wanted) {
        return GravityAnomalyMotion.active((Entity)(Object)this) ? GravityAnomalyMotion.velocity(wanted) : wanted;
    }
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 starfantasy$anomalyMovement(Vec3 wanted, MoverType type, Vec3 original) {
        Entity self = (Entity)(Object)this;
        if (type != MoverType.SELF || !GravityAnomalyMotion.active(self)) return wanted;
        Vec3 limited = GravityAnomalyMotion.movement(wanted);
        self.setDeltaMovement(GravityAnomalyMotion.movement(self.getDeltaMovement()));
        return limited;
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void starfantasy$gravityTransition(CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        boolean inverted = GravityState.inverted(self);
        if (inverted != starfantasy$previousGravity) {
            self.resetFallDistance(); self.setOnGround(false);
            starfantasy$previousGravity = inverted;
        }
    }
    @Inject(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;verticalCollisionBelow:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void starfantasy$ceilingIsGround(MoverType type, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) self.verticalCollisionBelow = self.verticalCollision && movement.y > 0;
    }
    @Inject(method = "collide", at = @At("HEAD"), cancellable = true)
    private void starfantasy$invertedStep(Vec3 wanted, CallbackInfoReturnable<Vec3> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(GravityPhysics.collide(self, wanted));
    }
    @Inject(method = "checkSupportingBlock", at = @At("HEAD"), cancellable = true)
    private void starfantasy$ceilingSupport(boolean grounded, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (!GravityState.inverted(self)) return;
        Optional<BlockPos> support = Optional.empty();
        if (grounded) {
            AABB b = self.getBoundingBox();
            AABB top = new AABB(b.minX, b.maxY, b.minZ, b.maxX, b.maxY + 1.0E-6, b.maxZ);
            support = self.level().findSupportingBlock(self, top);
            if (support.isEmpty() && movement != null) support = self.level().findSupportingBlock(self, top.move(-movement.x, 0, -movement.z));
        }
        self.mainSupportingBlockPos = support;
        onGroundNoBlocks = grounded && support.isEmpty();
        ci.cancel();
    }
    @Inject(method = "getOnPos(F)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void starfantasy$ceilingBlock(float offset, CallbackInfoReturnable<BlockPos> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(self.mainSupportingBlockPos.orElseGet(() ->
                BlockPos.containing(self.getX(), self.getBoundingBox().maxY + Math.max(1.0E-5, offset), self.getZ())));
    }
    @ModifyVariable(method = "checkFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double starfantasy$reverseFallDistance(double dy) { return GravityState.inverted((Entity)(Object)this) ? -dy : dy; }

    @Inject(method = "getEyeHeight()F", at = @At("RETURN"), cancellable = true)
    private void starfantasy$eyeHeight(CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(self.getBbHeight() - cir.getReturnValue());
    }
    @Inject(method = "getEyeHeight(Lnet/minecraft/world/entity/Pose;)F", at = @At("RETURN"), cancellable = true)
    private void starfantasy$poseEyeHeight(Pose pose, CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(self.getDimensions(pose).height - cir.getReturnValue());
    }
    @Inject(method = "getEyeY", at = @At("HEAD"), cancellable = true)
    private void starfantasy$eyeY(CallbackInfoReturnable<Double> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(self.getY() + self.getEyeHeight());
    }
    @Inject(method = "getBoundingBoxForPose", at = @At("RETURN"), cancellable = true)
    private void starfantasy$poseBounds(Pose pose, CallbackInfoReturnable<AABB> cir) {
        Entity self = (Entity)(Object)this;
        if (GravityState.inverted(self)) cir.setReturnValue(cir.getReturnValue().move(0, self.getBbHeight() - self.getDimensions(pose).height, 0));
    }
    @Inject(method = "refreshDimensions", at = @At("HEAD"))
    private void starfantasy$saveCeiling(CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        starfantasy$ceilingBeforeResize = GravityState.inverted(self) ? self.getBoundingBox().maxY : Double.NaN;
    }
    @Inject(method = "refreshDimensions", at = @At("RETURN"))
    private void starfantasy$keepFeetAtCeiling(CallbackInfo ci) {
        if (!Double.isNaN(starfantasy$ceilingBeforeResize)) {
            Entity self = (Entity)(Object)this;
            self.setPos(self.getX(), starfantasy$ceilingBeforeResize - self.getBbHeight(), self.getZ());
            starfantasy$ceilingBeforeResize = Double.NaN;
        }
    }
}
