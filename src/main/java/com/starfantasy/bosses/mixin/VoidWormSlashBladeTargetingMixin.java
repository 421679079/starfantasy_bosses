package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TargetingConditions.class)
public abstract class VoidWormSlashBladeTargetingMixin {
    @Redirect(method = "test", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;distanceToSqr(DDD)D"))
    private double starFantasy$wormSurfaceDistance(LivingEntity measuring, double x, double y, double z,
                                                   LivingEntity attacker, LivingEntity target) {
        if ((target instanceof VoidWormEntity || target instanceof VoidWormFinalCoreEntity || target instanceof RuinGraderEntity)
                && ((Object)this).getClass().getName().equals("mods.flammpfeil.slashblade.util.TargetSelector$SlashBladeTargetingConditions")) {
            var box = target.getBoundingBox();
            return measuring.distanceToSqr(Mth.clamp(measuring.getX(), box.minX, box.maxX),
                    Mth.clamp(measuring.getY(), box.minY, box.maxY), Mth.clamp(measuring.getZ(), box.minZ, box.maxZ));
        }
        return measuring.distanceToSqr(x, y, z);
    }
}
