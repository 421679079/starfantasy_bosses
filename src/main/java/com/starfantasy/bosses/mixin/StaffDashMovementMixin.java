package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.combat.polearm.StaffDash;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class StaffDashMovementMixin implements StaffDash.Holder {
    @Unique private StaffDash starfantasy$staffDash;
    public StaffDash starfantasy$getStaffDash() { return starfantasy$staffDash; }
    public void starfantasy$setStaffDash(StaffDash dash) { starfantasy$staffDash = dash; }

    @Inject(method="travel", at=@At("HEAD"), cancellable=true)
    private void starfantasy$staffDashTravel(Vec3 input, CallbackInfo ci) {
        Player p = (Player)(Object)this;
        if (starfantasy$staffDash == null || !starfantasy$staffDash.travelling(p)) return;
        if (p.level().isClientSide && !p.isLocalPlayer()) return;
        if (p.level().isClientSide)
            starfantasy$staffDash.moveThrough(p, p.level().getGameTime() - starfantasy$staffDash.start);
        ci.cancel();
    }
    @Inject(method="maybeBackOffFromEdge", at=@At("HEAD"), cancellable=true)
    private void starfantasy$staffDashAcrossEdge(Vec3 move, MoverType type, CallbackInfoReturnable<Vec3> ci) {
        if (starfantasy$staffDash != null && starfantasy$staffDash.stepping()) ci.setReturnValue(move);
    }
}
