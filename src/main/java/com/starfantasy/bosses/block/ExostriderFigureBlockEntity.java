package com.starfantasy.bosses.block;

import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class ExostriderFigureBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int materialFigureCount = 8;

    public ExostriderFigureBlockEntity(BlockPos pos, BlockState state) {
        super(StarFantasyBossBlockEntityRegistry.EXOSTRIDER_FIGURE.get(), pos, state);
    }

    void recordMaterials(int figures) {
        materialFigureCount = figures;
        setChanged();
    }

    public int materialFigureCount() { return materialFigureCount; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (getBlockState().getBlock() instanceof ExostriderGiantFigureBlock) tag.putInt("MaterialFigureCount", materialFigureCount);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        materialFigureCount = tag.getInt("MaterialFigureCount") == ExostriderGiantFigureBlock.FIGURE_COUNT
                ? ExostriderGiantFigureBlock.FIGURE_COUNT : 8;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public AABB getRenderBoundingBox() {
        if (getBlockState().getBlock() instanceof ExostriderGiantFigureBlock statue) {
            return new AABB(worldPosition).inflate(statue.width() / 2.0 + 1, 0, statue.width() / 2.0 + 1)
                    .expandTowards(0, Math.max(statue.height(), statue.modelScale() * 2.1), 0);
        }
        if (getBlockState().getValue(ExostriderFigureBlock.SMALL)) return new AABB(worldPosition).inflate(0.02);
        return new AABB(worldPosition).inflate(1.5, 0, 1.5).expandTowards(0, 1.2, 0);
    }
}
