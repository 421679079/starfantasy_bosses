package com.starfantasy.bosses.client.denia;

import com.starfantasy.library.vfx.api.LongHandAttack;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

final class DeniaLongHandAnimatable implements GeoAnimatable {
    private static final RawAnimation ATTACK_1 = RawAnimation.begin().thenPlay(LongHandAttack.LEFT.clip());
    private static final RawAnimation ATTACK_1_SLOW = RawAnimation.begin().thenPlay(LongHandAttack.SLOW_LEFT_CLIP);
    private static final RawAnimation ATTACK_2 = RawAnimation.begin().thenPlay(LongHandAttack.RIGHT.clip());
    private static final RawAnimation ATTACK_3 = RawAnimation.begin().thenPlay(LongHandAttack.CROSS.clip());

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private AnimationController<DeniaLongHandAnimatable> controller;
    private String animationName = "";
    private int ownerTick = Integer.MIN_VALUE;

    void syncFrom(DeniaEntity entity) {
        String nextAnimation = entity.longHandAnimationName();
        int nextOwnerTick = entity.tickCount;
        boolean animationRestarted = !nextAnimation.equals(this.animationName)
                || (this.ownerTick != Integer.MIN_VALUE && nextOwnerTick > this.ownerTick + 1);
        this.animationName = nextAnimation;
        this.ownerTick = nextOwnerTick;
        if (animationRestarted && this.controller != null) {
            this.controller.forceAnimationReset();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.controller = new AnimationController<>(this, "long_hand", 0, state -> {
            this.controller.setAnimationSpeed(
                    "attack_1_slow_quarter".equals(this.animationName)
                            ? 0.25D
                            : "attack_1_slow_half".equals(this.animationName)
                            || "attack_2_half".equals(this.animationName)
                            ? 0.5D
                            : 1.0D);
            RawAnimation animation = this.currentAnimation();
            if (animation == null) {
                return PlayState.STOP;
            }
            state.setAnimation(animation);
            return PlayState.CONTINUE;
        });
        controllers.add(this.controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    @Override
    public double getTick(Object relatedObject) {
        return this.ownerTick == Integer.MIN_VALUE ? 0.0D : this.ownerTick;
    }

    private RawAnimation currentAnimation() {
        return switch (this.animationName) {
            case "attack_1" -> ATTACK_1;
            case "attack_1_slow" -> ATTACK_1_SLOW;
            case "attack_1_slow_half" -> ATTACK_1_SLOW;
            case "attack_1_slow_quarter" -> ATTACK_1_SLOW;
            case "attack_2" -> ATTACK_2;
            case "attack_2_half" -> ATTACK_2;
            case "attack_3" -> ATTACK_3;
            default -> null;
        };
    }
}
