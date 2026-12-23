package com.starfantasy.bosses.entity.corruptedhero;

import com.starfantasy.bosses.item.StarsteelSlam;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class StarsteelCastEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(StarsteelCastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ECHO = SynchedEntityData.defineId(StarsteelCastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> HIT_AT = SynchedEntityData.defineId(StarsteelCastEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> ECHO_YAW = SynchedEntityData.defineId(StarsteelCastEntity.class, EntityDataSerializers.FLOAT);
    public static final int RECOVERY = 10;
    private static final AABB ECHO_RENDER_BOUNDS = new AABB(-30, -4, -30, 30, 8, 30);
    private static final RawAnimation ANIMATION = RawAnimation.begin().thenPlay("rage_slash");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ServerPlayer caster;
    private float damage;

    public StarsteelCastEntity(EntityType<StarsteelCastEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static StarsteelCastEntity spawn(ServerPlayer caster, Vec3 position, float yaw, boolean echo, float damage) {
        var effect = StarFantasyBossEntityRegistry.STARSTEEL_CAST.get().create(caster.level());
        if (effect == null) return null;
        effect.caster = caster;
        effect.damage = damage;
        effect.entityData.set(CASTER, caster.getId());
        effect.entityData.set(ECHO, echo);
        if (echo) effect.entityData.set(ECHO_YAW, yaw);
        effect.moveTo(position.x, position.y, position.z, yaw, 0);
        effect.yRotO = yaw;
        return caster.serverLevel().addFreshEntity(effect) ? effect : null;
    }

    public boolean echo() { return entityData.get(ECHO); }
    public float echoYaw() { return entityData.get(ECHO_YAW); }
    public float echoAlpha(float partial) {
        float elapsed = hitAt() < 0 ? 0 : level().getGameTime() - hitAt() + partial;
        return .5f * (1 - net.minecraft.util.Mth.clamp(elapsed / CorruptedHeroEntity.SK4_ECHO_FADE_TICKS, 0, 1));
    }
    public boolean belongsTo(Player player) { return entityData.get(CASTER) == player.getId(); }
    public long hitAt() { return entityData.get(HIT_AT); }
    public void markImpact() { entityData.set(HIT_AT, level().getGameTime()); }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!echo() && hitAt() >= 0 && level().getEntity(entityData.get(CASTER)) instanceof Player player)
                com.starfantasy.bosses.client.StarsteelSlamPose.impact(player, hitAt());
            return;
        }
        if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.isSpectator() || caster.level() != level()) {
            discard();
            return;
        }
        if (hitAt() >= 0) {
            if (level().getGameTime() - hitAt() >= (echo() ? CorruptedHeroEntity.SK4_ECHO_FADE_TICKS : RECOVERY)) discard();
            return;
        }
        if (echo()) {
            if (tickCount >= CorruptedHeroEntity.SK4_ECHO_HIT_TICK) {
                markImpact();
                StarsteelSlam.impact(caster, position(), Vec3.directionFromRotation(0, echoYaw()).normalize(), damage);
            }
        } else if (caster.getUseItem().is(StarFantasyBossItemRegistry.STARSTEEL_HALBERD.get())) {
            moveTo(caster.getX(), caster.getY(), caster.getZ(), caster.getYRot(), 0);
        } else {
            discard();
        }
    }

    @Override public AABB getBoundingBoxForCulling() {
        return echo() ? ECHO_RENDER_BOUNDS.move(position()) : super.getBoundingBoxForCulling();
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return echo() ? distance < 128.0 * 128.0 : super.shouldRenderAtSqrDistance(distance);
    }

    @Override protected void defineSynchedData() {
        entityData.define(CASTER, -1);
        entityData.define(ECHO, false);
        entityData.define(ECHO_YAW, 0f);
        entityData.define(HIT_AT, -1L);
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "slam", 0, state -> state.setAndContinue(ANIMATION))
                .setAnimationSpeedHandler(cast -> cast.echo() ? 1.0 : (double)CorruptedHeroEntity.SK4_ECHO_HIT_TICK / StarsteelSlam.CHARGE_TICKS));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean isAttackable() { return false; }
}
