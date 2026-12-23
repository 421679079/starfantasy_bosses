package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.client.polearm.PolearmAnimation;
import com.starfantasy.mirrorboss.animation.MirrorBladeMotion;
import com.starfantasy.mirrorboss.client.YsmMirrorBossClientBridge;
import com.starfantasy.mirrorboss.client.blade.YsmBladeHooks;
import com.starfantasy.mirrorboss.item.MirrorBladeItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.elfmcys.yesstevemodel.oOOoOOOo00OOO00OoOOoo000", remap=false)
public abstract class YsmMirrorBladeMixin {
    @Inject(method="Oo0Oo0o00O00Oo0OOoOOoooo(Lnet/minecraft/world/item/ItemStack;)Z",at=@At("HEAD"),cancellable=true)
    private static void starFantasy$holding(ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (MirrorBladeItem.isBlade(stack)) ci.setReturnValue(true);
    }
    @Inject(method="Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/elfmcys/yesstevemodel/OO00O0o0OooOOOo00OO00o00;)Ljava/lang/String;",at=@At("HEAD"),cancellable=true)
    private static void starFantasy$motion(@Coerce Object context, CallbackInfoReturnable<String> ci) {
        var boss=YsmBladeHooks.fromContext(context);
        if (boss!=null && MirrorBladeItem.isBlade(boss.getMainHandItem())) ci.setReturnValue(MirrorBladeMotion.ysmAnimation(boss));
    }
    @Inject(method="Oo0Oo0o00O00Oo0OOoOOoooo(Lnet/minecraft/world/entity/LivingEntity;Lcom/elfmcys/yesstevemodel/OO00O0o0OooOOOo00OO00o00;Ljava/lang/String;Lcom/elfmcys/yesstevemodel/OooOO0OOOoO0oOO0OOOO0Ooo;)Lcom/elfmcys/yesstevemodel/O0oOo0OoO0O0o0000o0O00o0;",at=@At("HEAD"),cancellable=true)
    private static void starFantasy$base(LivingEntity entity,@Coerce Object context,String name,@Coerce Object loop,CallbackInfoReturnable<Object> ci) {
        if (entity instanceof Player player && ("jump".equals(name) || "fly".equals(name))
                && PolearmAnimation.usesStaffAir(player)) {
            ci.setReturnValue(YsmBladeHooks.baseAnimation(context, name, loop, "idle"));
            return;
        }
        if (entity instanceof Player && ("jump".equals(name) || "fly".equals(name)) && PolearmItems.isSpear(entity.getMainHandItem())) {
            ci.setReturnValue(YsmBladeHooks.playBaseAnimation(context, "slashblade:" + name, loop));
            return;
        }
        if (YsmMirrorBossClientBridge.sourceBoss(entity)!=null && MirrorBladeItem.isBlade(entity.getMainHandItem())) ci.setReturnValue(YsmBladeHooks.baseAnimation(context,name,loop));
    }
}
