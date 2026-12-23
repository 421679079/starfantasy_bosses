package com.starfantasy.mirrorboss.entity;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.block.PowerChairBlock;
import com.starfantasy.mirrorboss.compat.MirrorBossOrbitalCannonScreenEffects;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import com.starfantasy.mirrorboss.registry.MirrorBossBlockRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class MirrorBossSummonSequence {
    public static final double NEARBY_SUMMON_REJECT_DISTANCE = 500.0D;

    private static final List<MirrorBossSummonSequence> ACTIVE = new ArrayList<>();
    private static final int GATHER_START_TICK = 30;
    private static final int SPAWN_TICK = 60;
    private static final int BURST_LIFETIME_TICKS = 50;
    private static final int HALF_EXPLOSION_PARTICLE_COUNT = 500;
    private static final double HALF_EXPLOSION_PARTICLE_SPEED = 0.5D;
    private static final double HALF_SHAKE_INTENSITY_SCALE = 0.125D;
    private static final double GATHER_START_RADIUS = 5.5D;
    private static final double GATHER_END_RADIUS = 0.75D;
    private static final int GATHER_PARTICLE_COUNT = 24;

    private final ServerLevel level;
    private final ResourceKey<Level> dimension;
    private final UUID summonerUuid;
    private final BlockPos chairPos;
    private final Direction facing;
    private int age;

    public static void clearRuntimeState() {
        ACTIVE.clear();
    }

    private MirrorBossSummonSequence(ServerLevel level, ServerPlayer summoner, BlockPos chairPos, Direction facing) {
        this.level = level;
        this.dimension = level.dimension();
        this.summonerUuid = summoner.getUUID();
        this.chairPos = chairPos.immutable();
        this.facing = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : facing;
    }

    public static void start(ServerLevel level, ServerPlayer summoner, BlockPos chairPos, Direction facing) {
        if (com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.hasVoidWorm(level)) {
            summoner.displayClientMessage(com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.blockedMessage(), true);
            return;
        }
        ACTIVE.add(new MirrorBossSummonSequence(level, summoner, chairPos, facing));
    }

    public static boolean hasNearbyActiveOrPendingMirrorBoss(ServerLevel level, Vec3 origin) {
        double maxDistanceSqr = NEARBY_SUMMON_REJECT_DISTANCE * NEARBY_SUMMON_REJECT_DISTANCE;
        if (hasPendingSummonNear(level.dimension(), origin, maxDistanceSqr)) {
            return true;
        }
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof MirrorBossEntity boss
                    && isSummonBlockingMirrorBoss(boss)
                    && boss.position().distanceToSqr(origin) <= maxDistanceSqr) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasActiveOrPendingMirrorBoss(ServerLevel level) {
        if (level == null) {
            return false;
        }
        if (hasPendingSummonIn(level.dimension())) {
            return true;
        }
        return hasActiveMirrorBoss(level);
    }

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }

        Iterator<MirrorBossSummonSequence> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().tick()) {
                iterator.remove();
            }
        }
    }

    private static boolean hasPendingSummonNear(ResourceKey<Level> dimension, Vec3 origin, double maxDistanceSqr) {
        for (MirrorBossSummonSequence sequence : ACTIVE) {
            if (sequence.dimension.equals(dimension)
                    && Vec3.atCenterOf(sequence.chairPos).distanceToSqr(origin) <= maxDistanceSqr) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPendingSummonIn(ResourceKey<Level> dimension) {
        for (MirrorBossSummonSequence sequence : ACTIVE) {
            if (sequence.dimension.equals(dimension)) {
                return true;
            }
        }
        return false;
    }

    private boolean tick() {
        ServerPlayer summoner = this.getSummoner();
        if (summoner == null) {
            return true;
        }

        if (this.age == 0) {
            this.playOpening(summoner);
        }
        if (this.age >= GATHER_START_TICK && this.age < SPAWN_TICK) {
            this.spawnReverseSoulFire();
        }
        if (this.age >= SPAWN_TICK) {
            this.spawnBoss(summoner);
            return true;
        }

        this.age++;
        return false;
    }

    private ServerPlayer getSummoner() {
        return this.level.getServer().getPlayerList().getPlayer(this.summonerUuid);
    }

    private void playOpening(ServerPlayer summoner) {
        Vec3 center = this.summonCenter();
        StarFantasyVfx.finalExplosion(this.level, center, 0x9DEBFF, 0.76F, 0.5D, false, BURST_LIFETIME_TICKS);
        this.spawnHalfDeathExplosionSphere(center, ParticleTypes.SOUL_FIRE_FLAME);
        this.spawnHalfDeathExplosionSphere(center, ParticleTypes.SOUL);
        this.spawnHalfDeathExplosionSphere(center, ParticleTypes.LARGE_SMOKE);

        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        MirrorBossOrbitalCannonScreenEffects.playImpact(this.level, center, tuning.effectRange());
        int shakeHoldTicks = Math.min(40, tuning.shakeTicks());
        int shakeFadeTicks = Math.max(0, tuning.shakeTicks() - shakeHoldTicks);
        StarFantasyVfx.areaImpactShake(summoner, center, tuning.effectRange(), 0, shakeHoldTicks,
                shakeFadeTicks, (float) (tuning.shakeAmplitude() * HALF_SHAKE_INTENSITY_SCALE));
        this.level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.MIRROR_BOSS_SUMMON.get(),
                SoundSource.HOSTILE, 1.0F, 1.0F);
        this.launchSummoner(summoner, center);
    }

    private void spawnHalfDeathExplosionSphere(Vec3 center, ParticleOptions particle) {
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < HALF_EXPLOSION_PARTICLE_COUNT; i++) {
            double velocityY = 1.0D - i / (HALF_EXPLOSION_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - velocityY * velocityY);
            double theta = phi * i;
            double velocityX = Math.cos(theta) * radius * HALF_EXPLOSION_PARTICLE_SPEED;
            double velocityZ = Math.sin(theta) * radius * HALF_EXPLOSION_PARTICLE_SPEED;
            this.level.sendParticles(particle, center.x, center.y, center.z,
                    0, velocityX, velocityY * HALF_EXPLOSION_PARTICLE_SPEED, velocityZ, 1.0D);
        }
    }

    private void launchSummoner(ServerPlayer summoner, Vec3 center) {
        if (!summoner.isAlive()) {
            return;
        }
        Vec3 away = summoner.position().subtract(center);
        Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z);
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            horizontalAway = Vec3.directionFromRotation(0.0F, this.facing.toYRot());
        }
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            horizontalAway = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 push = horizontalAway.normalize()
                .scale(MirrorBossEntity.JUST_GUARD_DIRECT_PLAYER_PUSH_HORIZONTAL)
                .add(0.0D, MirrorBossEntity.JUST_GUARD_DIRECT_PLAYER_PUSH_UPWARD, 0.0D);
        summoner.setDeltaMovement(push);
        summoner.fallDistance = 0.0F;
        summoner.setOnGround(false);
        summoner.hasImpulse = true;
        summoner.hurtMarked = true;
        summoner.connection.send(new ClientboundSetEntityMotionPacket(summoner));
    }

    private void spawnReverseSoulFire() {
        Vec3 center = this.summonCenter().add(0.0D, 0.45D, 0.0D);
        double progress = Mth.clamp((this.age - GATHER_START_TICK) / (double) (SPAWN_TICK - GATHER_START_TICK),
                0.0D, 1.0D);
        double sphereRadius = Mth.lerp(progress, GATHER_START_RADIUS, GATHER_END_RADIUS);
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < GATHER_PARTICLE_COUNT; i++) {
            double y = 1.0D - i / (GATHER_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - y * y);
            double angle = phi * i + this.age * 0.35D;
            Vec3 origin = center.add(
                    Math.cos(angle) * radius * sphereRadius,
                    y * sphereRadius * 0.65D,
                    Math.sin(angle) * radius * sphereRadius
            );
            Vec3 velocity = center.subtract(origin);
            if (velocity.lengthSqr() > 1.0E-6D) {
                velocity = velocity.normalize().scale(0.22D + this.level.random.nextDouble() * 0.08D);
                this.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z,
                        0, velocity.x, velocity.y, velocity.z, 1.0D);
            }
        }
        if (this.age % 4 == 0) {
            this.level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z,
                    8, sphereRadius * 0.2D, sphereRadius * 0.12D, sphereRadius * 0.2D, 0.02D);
        }
    }

    private void spawnBoss(ServerPlayer summoner) {
        if (summoner.level() != this.level || hasActiveMirrorBoss(this.level)
                || com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.hasVoidWorm(this.level)) {
            return;
        }

        MirrorBossEntity boss = MirrorBossEntityRegistry.MIRROR_BOSS.get().create(this.level);
        if (boss == null) {
            return;
        }

        this.level.setBlock(this.chairPos, MirrorBossBlockRegistry.POWER_CHAIR.get()
                .defaultBlockState()
                .setValue(PowerChairBlock.FACING, this.facing), 3);
        Vec3 seatPosition = PowerChairBlock.bossSeatPosition(this.chairPos, this.facing);
        float yaw = this.facing.toYRot();
        boss.moveTo(seatPosition.x, seatPosition.y, seatPosition.z, yaw, 0.0F);
        this.level.addFreshEntity(boss);
        boss.copyAppearanceFrom(summoner);
        boss.bindMirrorPowerChair(this.chairPos, this.facing, "kamiyo_eye_summon");
        boss.sitOnMirrorPowerChair(this.chairPos, this.facing, "kamiyo_eye_summon");
        boss.enterMirrorUnengaged();
        this.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                seatPosition.x, seatPosition.y + 1.0D, seatPosition.z,
                48, 0.35D, 0.65D, 0.35D, 0.04D);
        StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} summoned by kamiyo eye target={} chairPos={} facing={}.",
                boss.getUUID(), summoner.getGameProfile().getName(), this.chairPos, this.facing);
    }

    private static boolean hasActiveMirrorBoss(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (isSummonBlockingMirrorBoss(entity)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSummonBlockingMirrorBoss(Entity entity) {
        return entity instanceof MirrorBossEntity boss
                && !boss.isMirrorPredictionShadow()
                && boss.isAlive()
                && !boss.isRemoved();
    }

    private Vec3 summonCenter() {
        return Vec3.atCenterOf(this.chairPos).add(0.0D, 0.75D, 0.0D);
    }
}
