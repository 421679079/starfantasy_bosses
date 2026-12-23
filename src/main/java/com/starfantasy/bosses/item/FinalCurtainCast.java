package com.starfantasy.bosses.item;

import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class FinalCurtainCast {
    static final int USE_TICKS = 40;
    private static final double TARGET_DISTANCE = 15.0D;
    private static final double FALLBACK_DROP_DISTANCE = 5.0D;
    private static final float FINAL_ART_SCALE = 0.5F;

    private FinalCurtainCast() {}

    static InteractionResultHolder<ItemStack> start(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    static ItemStack finish(ItemStack stack, Level level, LivingEntity entity, double pull, double explosion, int cooldown) {
        if (level instanceof ServerLevel server && entity instanceof ServerPlayer player
                && !player.getCooldowns().isOnCooldown(stack.getItem())) {
            DeniaFinalArtEntity.spawnDoll(server, player, resolveActivationPoint(server, player), FINAL_ART_SCALE,
                    ItemConfig.deniaDollDurationTicks(), pull, explosion);
            player.getCooldowns().addCooldown(stack.getItem(), cooldown);
        }
        return stack;
    }

    private static Vec3 resolveActivationPoint(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 rayEnd = eye.add(player.getLookAngle().scale(TARGET_DISTANCE));
        BlockHitResult hit = level.clip(new ClipContext(
                eye,
                rayEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 directGround = directGroundHit(level, hit);
            if (directGround != null) {
                return directGround;
            }
            Vec3 grounded = findGroundBelow(level, hit.getLocation());
            if (grounded != null) {
                return grounded;
            }
        } else {
            Vec3 grounded = findGroundBelow(level, rayEnd);
            if (grounded != null) {
                return grounded;
            }
        }

        return rayEnd.add(0.0D, -FALLBACK_DROP_DISTANCE, 0.0D);
    }

    static Vec3 bubbleActivationPoint(ServerLevel level, ServerPlayer player) {
        Vec3 point = resolveActivationPoint(level, player);
        Vec3 eye = player.getEyePosition();
        double minimum = 10.0D;
        if (point.distanceToSqr(eye) >= minimum * minimum
                && point.distanceToSqr(player.position()) >= minimum * minimum) return point;

        Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 edge = new Vec3(eye.x + heading.x * minimum, point.y, eye.z + heading.z * minimum);
        Vec3 grounded = findGroundBelow(level, new Vec3(edge.x, Math.max(eye.y, point.y), edge.z));
        return grounded != null ? grounded : edge;
    }

    private static Vec3 directGroundHit(ServerLevel level, BlockHitResult hit) {
        if (hit.getDirection() != Direction.UP) {
            return null;
        }
        BlockPos blockPos = hit.getBlockPos();
        BlockState state = level.getBlockState(blockPos);
        if (!state.isFaceSturdy(level, blockPos, Direction.UP)) {
            return null;
        }
        return hit.getLocation().add(0.0D, 0.01D, 0.0D);
    }

    private static Vec3 findGroundBelow(ServerLevel level, Vec3 probe) {
        int x = Mth.floor(probe.x);
        int z = Mth.floor(probe.z);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(probe.y));
        int minY = level.getMinBuildHeight();
        for (int y = maxY; y >= minY; y--) {
            BlockPos surfacePos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(surfacePos);
            VoxelShape shape = state.getCollisionShape(level, surfacePos);
            if (shape.isEmpty() || !state.isFaceSturdy(level, surfacePos, Direction.UP)) {
                continue;
            }
            double surfaceY = y + shape.max(Direction.Axis.Y);
            if (surfaceY > probe.y + 1.0E-4D) {
                continue;
            }
            return new Vec3(probe.x, surfaceY + 0.01D, probe.z);
        }
        return null;
    }
}
