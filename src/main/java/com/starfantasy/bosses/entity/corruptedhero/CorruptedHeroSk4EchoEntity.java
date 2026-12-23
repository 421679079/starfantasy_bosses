package com.starfantasy.bosses.entity.corruptedhero;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CorruptedHeroSk4EchoEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_FOURTH_PHASE =
            SynchedEntityData.defineId(CorruptedHeroSk4EchoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(CorruptedHeroSk4EchoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_FADE_START_TICK =
            SynchedEntityData.defineId(CorruptedHeroSk4EchoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FADE_TICKS =
            SynchedEntityData.defineId(CorruptedHeroSk4EchoEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation SK2_ANIMATION = RawAnimation.begin().thenPlay("rage_slash");
    private static final int DEFAULT_HIT_TICK = 51;
    private static final int DEFAULT_FADE_TICKS = 20;
    private static final double ATTACK_HEIGHT = 4.0D;
    private static final double LINE_SLAM_STEP_DISTANCE = 4.0D;
    private static final double LINE_SLAM_RADIUS = 6.0D;
    private static final double CULLING_RADIUS = 30.0D;
    private static final int LINE_SLAM_SHAKE_TICKS = 8;
    private static final float LINE_SLAM_SHAKE_INTENSITY = 0.9F;
    private static final float LINE_SLAM_STOMP_VOLUME = 0.65F;
    private static final int ANIMATION_BLEND_TICKS = 0;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private Vec3 attackForward = new Vec3(0.0D, 0.0D, 1.0D);
    private int hitTick = DEFAULT_HIT_TICK;
    private int fadeStartTick = DEFAULT_HIT_TICK;
    private int fadeTicks = DEFAULT_FADE_TICKS;
    private double attackWidth = 8.0D;
    private double attackLength = 30.0D;
    private float attackDamage = 20.0F;
    private double knockbackHorizontalSpeed = 4.0D;
    private double knockbackUpwardSpeed = 0.45D;
    private double warningYOffset = 0.1D;
    private boolean attackPerformed;
    private int lineSlamStepIndex;
    private int lineSlamStepsRemaining;

    public CorruptedHeroSk4EchoEntity(EntityType<? extends CorruptedHeroSk4EchoEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, CorruptedHeroEntity owner, Vec3 position, Vec3 forward,
                             int hitTick, int fadeStartTick, int fadeTicks, double width, double length, float damage,
                             double knockbackHorizontalSpeed, double knockbackUpwardSpeed, int warningColor,
                             double warningYOffset) {
        CorruptedHeroSk4EchoEntity echo = new CorruptedHeroSk4EchoEntity(
                StarFantasyBossEntityRegistry.CORRUPTED_HERO_SK4_ECHO.get(),
                level
        );
        echo.ownerUuid = owner.getUUID();
        echo.hitTick = Math.max(1, hitTick);
        echo.fadeStartTick = Math.max(echo.hitTick, fadeStartTick);
        echo.fadeTicks = Math.max(1, fadeTicks);
        echo.syncFadeData();
        echo.attackWidth = Math.max(0.1D, width);
        echo.attackLength = Math.max(0.1D, length);
        echo.attackDamage = damage;
        echo.knockbackHorizontalSpeed = knockbackHorizontalSpeed;
        echo.knockbackUpwardSpeed = knockbackUpwardSpeed;
        echo.warningYOffset = Math.max(0.0D, warningYOffset);
        echo.setPos(position.x, position.y, position.z);
        echo.setAttackForward(forward);
        level.addFreshEntity(echo);
        echo.spawnWarnings(warningColor);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FOURTH_PHASE, false);
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_FADE_START_TICK, DEFAULT_HIT_TICK);
        this.entityData.define(DATA_FADE_TICKS, DEFAULT_FADE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);

        if (this.level().isClientSide) {
            this.applySyncedYaw();
            return;
        }

        Entity owner = this.ownerEntity();
        if (!(owner instanceof CorruptedHeroEntity corruptedHero) || !corruptedHero.isAlive()) {
            this.discard();
            return;
        }

        this.entityData.set(DATA_FOURTH_PHASE, corruptedHero.isFourthPhase());
        if (!this.attackPerformed && this.tickCount >= this.hitTick) {
            this.attackPerformed = true;
            this.performVoidRectangleAttack(corruptedHero);
            this.spawnRageImpactVisual();
        }

        if (this.tickCount >= this.fadeStartTick + this.fadeTicks) {
            this.discard();
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double renderDistance = 128.0D;
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(
                this.getX() - CULLING_RADIUS,
                this.getY() - 4.0D,
                this.getZ() - CULLING_RADIUS,
                this.getX() + CULLING_RADIUS,
                this.getY() + 8.0D,
                this.getZ() + CULLING_RADIUS
        );
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.attackForward = new Vec3(tag.getDouble("ForwardX"), 0.0D, tag.getDouble("ForwardZ"));
        if (this.attackForward.lengthSqr() <= 1.0E-6D) {
            this.attackForward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            this.attackForward = this.attackForward.normalize();
        }
        this.hitTick = Math.max(1, tag.getInt("HitTick"));
        this.fadeStartTick = tag.contains("FadeStartTick")
                ? Math.max(this.hitTick, tag.getInt("FadeStartTick"))
                : this.hitTick;
        this.fadeTicks = Math.max(1, tag.getInt("FadeTicks"));
        this.syncFadeData();
        this.attackWidth = Math.max(0.1D, tag.getDouble("AttackWidth"));
        this.attackLength = Math.max(0.1D, tag.getDouble("AttackLength"));
        this.attackDamage = tag.getFloat("AttackDamage");
        this.knockbackHorizontalSpeed = tag.getDouble("KnockbackHorizontalSpeed");
        this.knockbackUpwardSpeed = tag.getDouble("KnockbackUpwardSpeed");
        this.warningYOffset = tag.contains("WarningYOffset") ? Math.max(0.0D, tag.getDouble("WarningYOffset")) : 0.1D;
        this.attackPerformed = tag.getBoolean("AttackPerformed");
        this.lineSlamStepIndex = tag.getInt("LineSlamStepIndex");
        this.lineSlamStepsRemaining = tag.getInt("LineSlamStepsRemaining");
        this.setAttackForward(this.attackForward);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putDouble("ForwardX", this.attackForward.x);
        tag.putDouble("ForwardZ", this.attackForward.z);
        tag.putInt("HitTick", this.hitTick);
        tag.putInt("FadeStartTick", this.fadeStartTick);
        tag.putInt("FadeTicks", this.fadeTicks);
        tag.putDouble("AttackWidth", this.attackWidth);
        tag.putDouble("AttackLength", this.attackLength);
        tag.putFloat("AttackDamage", this.attackDamage);
        tag.putDouble("KnockbackHorizontalSpeed", this.knockbackHorizontalSpeed);
        tag.putDouble("KnockbackUpwardSpeed", this.knockbackUpwardSpeed);
        tag.putDouble("WarningYOffset", this.warningYOffset);
        tag.putBoolean("AttackPerformed", this.attackPerformed);
        tag.putInt("LineSlamStepIndex", this.lineSlamStepIndex);
        tag.putInt("LineSlamStepsRemaining", this.lineSlamStepsRemaining);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", ANIMATION_BLEND_TICKS, state -> {
            state.setAnimation(SK2_ANIMATION);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    public float renderAlpha(float partialTick) {
        float age = this.tickCount + partialTick;
        int syncedFadeStartTick = this.syncedFadeStartTick();
        if (age <= syncedFadeStartTick) {
            return 0.5F;
        }
        float fadeProgress = Mth.clamp((age - syncedFadeStartTick) / Math.max(1.0F, (float) this.syncedFadeTicks()), 0.0F, 1.0F);
        return 0.5F * (1.0F - fadeProgress);
    }

    public float syncedYaw() {
        return this.entityData.get(DATA_YAW);
    }

    private void syncFadeData() {
        this.entityData.set(DATA_FADE_START_TICK, Math.max(1, this.fadeStartTick));
        this.entityData.set(DATA_FADE_TICKS, Math.max(1, this.fadeTicks));
    }

    private int syncedFadeStartTick() {
        return Math.max(1, this.entityData.get(DATA_FADE_START_TICK));
    }

    private int syncedFadeTicks() {
        return Math.max(1, this.entityData.get(DATA_FADE_TICKS));
    }

    private void spawnWarnings(int warningColor) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        StarFantasyVfx.groundRectangleWarning(
                this,
                this.position().add(0.0D, this.warningYOffset, 0.0D),
                this.hitTick,
                this.attackWidth,
                this.attackLength,
                this.getYRot(),
                warningColor,
                false,
                false
        );
    }

    private Entity ownerEntity() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(this.ownerUuid);
    }

    private void performVoidRectangleAttack(CorruptedHeroEntity owner) {
        Vec3 forward = this.attackForward.lengthSqr() > 1.0E-6D
                ? this.attackForward.normalize()
                : this.horizontalForward();
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x).normalize();
        double halfWidth = this.attackWidth * 0.5D;
        Vec3 origin = this.position();
        AABB area = new AABB(
                origin.x - this.attackLength - this.attackWidth,
                this.getY(),
                origin.z - this.attackLength - this.attackWidth,
                origin.x + this.attackLength + this.attackWidth,
                this.getY() + ATTACK_HEIGHT,
                origin.z + this.attackLength + this.attackWidth
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class,
                area,
                target -> this.canDamageWithEcho(target, owner)
        )) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(forward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > this.attackLength || sideDistance > halfWidth) {
                continue;
            }

            entity.invulnerableTime = 0;
            if (entity.hurt(this.damageSources().fellOutOfWorld(), owner.scaledDamage(this.attackDamage))) {
                owner.applyAttackHitEffects(entity);
                owner.applyStrongKnockback(entity, forward, this.knockbackHorizontalSpeed, this.knockbackUpwardSpeed);
            }
        }
    }

    private void startLineSlamVisuals() {
        this.lineSlamStepIndex = 0;
        this.lineSlamStepsRemaining = Math.max(1, Mth.ceil((float) (this.attackLength / LINE_SLAM_STEP_DISTANCE)));
    }

    private void spawnRageImpactVisual() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        CorruptedHeroRageImpactEntity.spawn(level, this, this.position(), this.attackForward,
                LINE_SLAM_SHAKE_TICKS, LINE_SLAM_SHAKE_INTENSITY,
                LINE_SLAM_STOMP_VOLUME, 0.96F + this.random.nextFloat() * 0.08F);
    }

    private void tickLineSlamVisuals() {
        if (this.lineSlamStepsRemaining <= 0) {
            return;
        }

        double distance = Math.min(this.attackLength, (this.lineSlamStepIndex + 1) * LINE_SLAM_STEP_DISTANCE);
        Vec3 center = this.position().add(this.attackForward.normalize().scale(distance));
        StarFantasyVfx.slamShockwave(this, center, LINE_SLAM_RADIUS, 8, 1.0D);
        StarFantasyVfx.stomp(this, center, LINE_SLAM_STOMP_VOLUME, 0.96F + this.random.nextFloat() * 0.08F);
        StarFantasyVfx.areaShake(this, center, Math.max(18.0D, LINE_SLAM_RADIUS * 3.0D),
                LINE_SLAM_SHAKE_TICKS, LINE_SLAM_SHAKE_INTENSITY);

        this.lineSlamStepIndex++;
        this.lineSlamStepsRemaining--;
    }

    private boolean canDamageWithEcho(LivingEntity entity, CorruptedHeroEntity owner) {
        return entity != owner
                && entity.isAlive()
                && !isCreativeOrSpectatorPlayer(entity)
                && !(entity instanceof CorruptedHeroEntity)
                && !owner.isAlliedTo(entity)
                && !entity.isAlliedTo(owner);
    }

    public boolean isFourthPhase() {
        return this.entityData.get(DATA_FOURTH_PHASE);
    }

    private static boolean isCreativeOrSpectatorPlayer(LivingEntity entity) {
        return entity instanceof ServerPlayer player && (player.isCreative() || player.isSpectator());
    }

    private void setAttackForward(Vec3 forward) {
        this.attackForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        float yaw = this.yawFromForward(this.attackForward);
        this.entityData.set(DATA_YAW, yaw);
        this.applyYaw(yaw);
    }

    private void applySyncedYaw() {
        this.applyYaw(this.syncedYaw());
    }

    private void applyYaw(float yaw) {
        this.moveTo(this.getX(), this.getY(), this.getZ(), yaw, 0.0F);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
    }

    private Vec3 horizontalForward() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        return forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private float yawFromForward(Vec3 forward) {
        if (forward.lengthSqr() <= 1.0E-6D) {
            return this.getYRot();
        }
        return (float) (Mth.atan2(forward.z, forward.x) * Mth.RAD_TO_DEG) - 90.0F;
    }
}
