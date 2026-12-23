package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.combat.polearm.SpearDash;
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
public abstract class SpearDashMovementMixin implements SpearDash.Holder {
    @Unique private SpearDash starfantasy$dash;
    public SpearDash starfantasy$getDash() { return starfantasy$dash; }
    public void starfantasy$setDash(SpearDash dash) { starfantasy$dash = dash; }

    @Inject(method="travel", at=@At("HEAD"), cancellable=true)
    private void starfantasy$dashTravel(Vec3 input, CallbackInfo ci) {
        Player p = (Player)(Object)this;
        if (starfantasy$dash == null || !starfantasy$dash.travelling(p)) return;
        if (p.level().isClientSide && !p.isLocalPlayer()) return;
        if (p.level().isClientSide)
            starfantasy$dash.moveThrough(p, p.level().getGameTime() - starfantasy$dash.start);
        ci.cancel();
    }
    @Inject(method="maybeBackOffFromEdge", at=@At("HEAD"), cancellable=true)
    private void starfantasy$dashAcrossEdge(Vec3 move, MoverType type, CallbackInfoReturnable<Vec3> ci) {
        if (starfantasy$dash != null && starfantasy$dash.stepping()) ci.setReturnValue(move);
    }
}
