package com.starfantasy.mirrorboss.entity;

import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public class MirrorBossWorldWillEntity extends PathfinderMob implements Enemy {
    public static final int WORLD_BLESSING_DURATION_TICKS = 600;
    public static final int DEATH_ANIMATION_TICKS = 24;
    private static final String TAG_OWNER = "MirrorBossOwner";
    private static final int DEATH_EXPLOSION_PARTICLE_COUNT = 1000;
    private static final double DEATH_EXPLOSION_PARTICLE_SPEED = 1.0D;

    private UUID ownerUuid;
    private boolean deathBurstPlayed;

    public MirrorBossWorldWillEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setCustomName(Component.translatable("entity.starfantasy_bosses.world_will"));
        this.setCustomNameVisible(true);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    public void configure(MirrorBossEntity owner, double maxHealth) {
        this.ownerUuid = owner == null ? null : owner.getUUID();
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(Math.max(1.0D, maxHealth));
        }
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public void tick() {
        super.tick();
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        this.invulnerableTime = 0;
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide) {
            this.grantBlessing(source);
        }
        this.setCustomNameVisible(false);
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel serverLevel) {
            if (!this.deathBurstPlayed) {
                this.deathBurstPlayed = true;
                this.spawnDeathBurst(serverLevel);
            }
            if (this.deathTime >= DEATH_ANIMATION_TICKS) {
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
    }

    @Override
    protected void dropAllDeathLoot(DamageSource source) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerUuid != null) {
            tag.putUUID(TAG_OWNER, this.ownerUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(TAG_OWNER)) {
            this.ownerUuid = tag.getUUID(TAG_OWNER);
        }
    }

    public Optional<UUID> ownerUuid() {
        return Optional.ofNullable(this.ownerUuid);
    }

    private void grantBlessing(DamageSource source) {
        ServerPlayer player = this.findPlayerSource(source);
        if (player == null) {
            return;
        }
        player.addEffect(new MobEffectInstance(StarFantasyBossMobEffectRegistry.WORLD_BLESSING.get(),
                WORLD_BLESSING_DURATION_TICKS, 0, true, true, true));
    }

    private ServerPlayer findPlayerSource(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer player) {
            return player;
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof ServerPlayer player) {
            return player;
        }
        if (attacker instanceof Player player && player instanceof ServerPlayer serverPlayer) {
            return serverPlayer;
        }
        return null;
    }

    private void spawnDeathBurst(ServerLevel level) {
        Vec3 center = this.position().add(0.0D, 0.75D, 0.0D);
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        spawnDeathExplosionSphere(level, center, ParticleTypes.FLAME);
        spawnDeathExplosionSphere(level, center, ParticleTypes.FLAME);
        spawnDeathExplosionSphere(level, center, ParticleTypes.FLAME);
    }

    private static void spawnDeathExplosionSphere(ServerLevel level, Vec3 center, ParticleOptions particle) {
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < DEATH_EXPLOSION_PARTICLE_COUNT; i++) {
            double velocityY = 1.0D - i / (DEATH_EXPLOSION_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - velocityY * velocityY);
            double theta = phi * i;
            double velocityX = Math.cos(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            double velocityZ = Math.sin(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            level.sendParticles(particle, center.x, center.y, center.z,
                    0, velocityX, velocityY * DEATH_EXPLOSION_PARTICLE_SPEED, velocityZ, 1.0D);
        }
    }
}
