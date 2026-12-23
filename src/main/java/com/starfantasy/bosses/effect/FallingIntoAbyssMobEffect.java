package com.starfantasy.bosses.effect;

import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FallingIntoAbyssMobEffect extends MobEffect {
    private static final double HERO_CHECK_RADIUS = 56.0D;
    private static final double HEIGHT_ALLOWANCE = 3.0D;
    private static final double FALL_ACCELERATION = 0.35D;
    private static final double MAX_FORCED_FALL_SPEED = -2.5D;
    private static final int VOID_DAMAGE_INTERVAL_TICKS = 5;
    private static final float ABYSS_EXECUTION_DAMAGE = 99999.0F;
    private static final String ABYSS_TRUE_KILL_REASON = "falling_into_abyss";

    public FallingIntoAbyssMobEffect() {
        super(MobEffectCategory.NEUTRAL, 0x5B1FAE);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(net.minecraft.world.entity.LivingEntity entity, int amplifier) {
        if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        CorruptedHeroEntity hero = nearestBoundCorruptedHero(level, player);
        if (hero == null) {
            player.removeEffect(this);
            return;
        }

        if (player.getY() < hero.getArenaSpawnPosition().y && player.tickCount % VOID_DAMAGE_INTERVAL_TICKS == 0) {
            StarFantasyTrueKillHelper.trueKillPlayer(player, ABYSS_EXECUTION_DAMAGE, ABYSS_TRUE_KILL_REASON);
            return;
        }

        double heightAboveGround = heightAboveGround(player);
        double allowedHeight = estimatedJumpHeight(player) + HEIGHT_ALLOWANCE;
        if (heightAboveGround > allowedHeight) {
            forceQuickFall(player);
        }
    }

    private static CorruptedHeroEntity nearestBoundCorruptedHero(ServerLevel level, ServerPlayer player) {
        AABB searchBox = player.getBoundingBox().inflate(HERO_CHECK_RADIUS);
        List<CorruptedHeroEntity> heroes = level.getEntitiesOfClass(CorruptedHeroEntity.class, searchBox,
                hero -> hero.isAlive() && hero.isArenaBoundToStructure());
        return heroes.stream()
                .min(Comparator.comparingDouble(hero -> hero.distanceToSqr(player)))
                .orElse(null);
    }

    private static double heightAboveGround(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int x = player.getBlockX();
        int z = player.getBlockZ();
        int startY = Math.min(level.getMaxBuildHeight() - 1, player.getBlockY() - 1);
        int minY = level.getMinBuildHeight();

        for (int y = startY; y >= minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                return player.getY() - (y + 1.0D);
            }
        }
        return Double.MAX_VALUE;
    }

    private static double estimatedJumpHeight(ServerPlayer player) {
        double velocity = 0.42D;
        MobEffectInstance jump = player.getEffect(MobEffects.JUMP);
        if (jump != null) {
            velocity += 0.1D * (jump.getAmplifier() + 1);
        }

        double height = 0.0D;
        double motion = velocity;
        for (int i = 0; i < 64 && motion > 0.0D; i++) {
            height += motion;
            motion = (motion - 0.08D) * 0.98D;
        }
        return height;
    }

    private static void forceQuickFall(ServerPlayer player) {
        Vec3 movement = player.getDeltaMovement();
        double nextY = Math.max(MAX_FORCED_FALL_SPEED, movement.y - FALL_ACCELERATION);
        player.setDeltaMovement(movement.x * 0.25D, nextY, movement.z * 0.25D);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }
}
