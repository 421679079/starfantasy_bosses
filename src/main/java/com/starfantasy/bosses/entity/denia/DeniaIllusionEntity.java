package com.starfantasy.bosses.entity.denia;

import com.starfantasy.library.vfx.api.LongHandAttack;
import com.starfantasy.bosses.config.DeniaConfig;
import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

public final class DeniaIllusionEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(DeniaIllusionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_FADE_START_TICK =
            SynchedEntityData.defineId(DeniaIllusionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FADE_TICKS =
            SynchedEntityData.defineId(DeniaIllusionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_START_GAME_TIME =
            SynchedEntityData.defineId(DeniaIllusionEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_ANIMATION_MODE =
            SynchedEntityData.defineId(DeniaIllusionEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ATTACK_1_SLOW = RawAnimation.begin().thenPlay(LongHandAttack.SLOW_LEFT_CLIP);
    private static final RawAnimation AERIAL_CLEAVE_LOOP =
            RawAnimation.begin().thenPlay("aerial_cleave_loop");
    private static final int DEFAULT_WARNING_TICKS = 42;
    private static final int DEFAULT_FADE_TICKS = 10;
    private static final int ANIMATION_MODE_LASER = 0;
    private static final int ANIMATION_MODE_PHASE_3_SLAM = 1;
    private static final int FIRST_STAFF_MODE = 2;
    private static final RawAnimation[] STAFF_ATTACKS = {
            RawAnimation.begin().thenPlay(LongHandAttack.LEFT.clip()), RawAnimation.begin().thenPlay(LongHandAttack.RIGHT.clip()),
            RawAnimation.begin().thenPlay(LongHandAttack.CROSS.clip())
    };
    private static final int PHASE_3_SLAM_TELEPORT_EFFECT_TICK = 5;
    private static final int PHASE_3_SLAM_APPEAR_TICK = 10;
    private static final int PHASE_3_SLAM_MOVE_START_TICK = 15;
    private static final int PHASE_3_SLAM_CLIENT_LERP_TICKS = 5;
    private static final int PHASE_3_SLAM_LAND_TICK =
            PHASE_3_SLAM_MOVE_START_TICK + PHASE_3_SLAM_CLIENT_LERP_TICKS;
    private static final int PHASE_3_SLAM_FADE_TICKS = 10;
    private static final double PHASE_3_SLAM_EFFECT_RADIUS = 4.0D;
    private static final double HIDDEN_TELEPORT_EFFECT_Y_OFFSET = 64.0D;
    private static final int PURPLE_WARNING_COLOR = 0x8E1CFF;
    private static final double LASER_HIT_LISTENER_RADIUS = 40.0D;
    private static final double LASER_VISUAL_Y_OFFSET = 2.0D;
    private static final double ATTACK_HEIGHT = 6.0D;
    private static final double RENDER_DISTANCE = 128.0D;
    private static final double CULLING_BOUNDS_INFLATION = 4.0D;
    private static final int ANIMATION_BLEND_TICKS = 0;
    private static final double DEFAULT_ANIMATION_SPEED = 0.5D;
    private static final double PHASE_3_SLAM_ANIMATION_SPEED = 1.0D;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private Vec3 attackForward = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 anchor = Vec3.ZERO;
    private int warningTicks = DEFAULT_WARNING_TICKS;
    private int fadeStartTick = DEFAULT_WARNING_TICKS;
    private int fadeTicks = DEFAULT_FADE_TICKS;
    private double attackWidth = 6.0D;
    private double attackLength = 40.0D;
    private float attackDamage = 15.0F;
    private boolean playHitSound;
    private boolean attackPerformed;
    private Vec3 landingCenter = Vec3.ZERO;
    private int clientLerpSteps;
    private double clientLerpX;
    private double clientLerpY;
    private double clientLerpZ;

    public DeniaIllusionEntity(EntityType<? extends DeniaIllusionEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, DeniaEntity owner, Vec3 position, Vec3 anchor, Vec3 forward,
                             int warningTicks, double width, double length, float damage, boolean playHitSound) {
        DeniaIllusionEntity illusion = new DeniaIllusionEntity(
                StarFantasyBossEntityRegistry.DENIA_ILLUSION.get(),
                level
        );
        illusion.ownerUuid = owner.getUUID();
        illusion.warningTicks = Math.max(1, warningTicks);
        illusion.fadeStartTick = illusion.warningTicks;
        illusion.fadeTicks = DEFAULT_FADE_TICKS;
        illusion.syncFadeData();
        illusion.entityData.set(DATA_START_GAME_TIME, level.getGameTime());
        illusion.attackWidth = Math.max(0.1D, width);
        illusion.attackLength = Math.max(0.1D, length);
        illusion.attackDamage = Math.max(0.0F, damage);
        illusion.anchor = anchor == null ? position : anchor;
        illusion.playHitSound = playHitSound;
        illusion.setPos(position);
        illusion.setAttackForward(forward);
        level.addFreshEntity(illusion);
        illusion.spawnWarning();
    }

    public static boolean spawnStaffClaw(ServerLevel level, Player owner, int stage, float damage, Vec3 origin, Vec3 forward) {
        var hand = new DeniaIllusionEntity(StarFantasyBossEntityRegistry.DENIA_ILLUSION.get(), level);
        hand.ownerUuid = owner.getUUID();
        hand.entityData.set(DATA_ANIMATION_MODE, FIRST_STAFF_MODE + stage - 1);
        hand.entityData.set(DATA_START_GAME_TIME, level.getGameTime());
        hand.fadeStartTick = 20;
        hand.fadeTicks = 6;
        hand.syncFadeData();
        hand.attackDamage = damage;
        hand.setPos(origin);
        hand.setAttackForward(forward);
        return level.addFreshEntity(hand);
    }

    public static void spawnPhase3Slam(ServerLevel level, DeniaEntity owner,
                                       Vec3 spawnPosition, Vec3 landingCenter, Vec3 forward) {
        DeniaIllusionEntity illusion = new DeniaIllusionEntity(
                StarFantasyBossEntityRegistry.DENIA_ILLUSION.get(), level);
        illusion.ownerUuid = owner.getUUID();
        illusion.entityData.set(DATA_ANIMATION_MODE, ANIMATION_MODE_PHASE_3_SLAM);
        illusion.entityData.set(DATA_START_GAME_TIME, level.getGameTime());
        illusion.fadeStartTick = PHASE_3_SLAM_LAND_TICK;
        illusion.fadeTicks = PHASE_3_SLAM_FADE_TICKS;
        illusion.syncFadeData();
        illusion.attackPerformed = true;
        illusion.landingCenter = landingCenter;
        illusion.setPos(spawnPosition);
        Vec3 towardLanding = new Vec3(
                landingCenter.x - spawnPosition.x,
                0.0D,
                landingCenter.z - spawnPosition.z);
        illusion.setAttackForward(towardLanding.lengthSqr() > 1.0E-6D ? towardLanding : forward);
        level.addFreshEntity(illusion);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_FADE_START_TICK, DEFAULT_WARNING_TICKS);
        this.entityData.define(DATA_FADE_TICKS, DEFAULT_FADE_TICKS);
        this.entityData.define(DATA_START_GAME_TIME, 0L);
        this.entityData.define(DATA_ANIMATION_MODE, ANIMATION_MODE_LASER);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.applySyncedYaw();

        if (this.level().isClientSide) {
            this.tickClientLandingInterpolation();
            return;
        }

        Entity owner = this.ownerEntity();
        int stage = staffStage();
        if (stage > 0) {
            int age = (int)entityAge(0);
            if (!(owner instanceof Player player) || !player.isAlive() || age >= 26) {
                discard();
            } else if (!attackPerformed && age >= (stage == 3 ? 8 : 5)) {
                attackPerformed = true;
                DreamMakerClaw.strike((ServerLevel)level(), player, this, attackForward, stage, attackDamage);
            }
            return;
        }
        if (!(owner instanceof DeniaEntity denia) || !denia.isAlive()) {
            this.discard();
            return;
        }

        if (this.usesSlamAnimation()) {
            this.tickPhase3Slam(denia);
            return;
        }

        if (!this.attackPerformed && this.tickCount >= this.warningTicks) {
            this.attackPerformed = true;
            this.performLaserAttack(denia);
            this.spawnLaserVisual(denia);
            this.playLaserHitSound();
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
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot,
                       int interpolationSteps, boolean teleport) {
        if (this.level().isClientSide && this.usesSlamAnimation()
                && this.entityAge(0.0F) >= PHASE_3_SLAM_MOVE_START_TICK - 1.0D) {
            this.clientLerpX = x;
            this.clientLerpY = y;
            this.clientLerpZ = z;
            this.clientLerpSteps = PHASE_3_SLAM_CLIENT_LERP_TICKS;
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, interpolationSteps, teleport);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULLING_BOUNDS_INFLATION);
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
        this.anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        this.warningTicks = tag.contains("WarningTicks") ? Math.max(1, tag.getInt("WarningTicks")) :
                DEFAULT_WARNING_TICKS;
        this.fadeStartTick = tag.contains("FadeStartTick") ? Math.max(this.warningTicks,
                tag.getInt("FadeStartTick")) : this.warningTicks;
        this.fadeTicks = tag.contains("FadeTicks") ? Math.max(1, tag.getInt("FadeTicks")) : DEFAULT_FADE_TICKS;
        this.syncFadeData();
        this.attackWidth = tag.contains("AttackWidth") ? Math.max(0.1D, tag.getDouble("AttackWidth")) : 6.0D;
        this.attackLength = tag.contains("AttackLength") ? Math.max(0.1D, tag.getDouble("AttackLength")) : 40.0D;
        this.attackDamage = tag.contains("AttackDamage") ? Math.max(0.0F, tag.getFloat("AttackDamage")) : 15.0F;
        this.playHitSound = tag.getBoolean("PlayHitSound");
        this.attackPerformed = tag.getBoolean("AttackPerformed");
        this.entityData.set(DATA_ANIMATION_MODE,
                tag.contains("AnimationMode") ? tag.getInt("AnimationMode") : ANIMATION_MODE_LASER);
        this.landingCenter = new Vec3(
                tag.getDouble("LandingX"), tag.getDouble("LandingY"), tag.getDouble("LandingZ"));
        this.setAttackForward(this.attackForward);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putDouble("ForwardX", this.attackForward.x);
        tag.putDouble("ForwardZ", this.attackForward.z);
        tag.putDouble("AnchorX", this.anchor.x);
        tag.putDouble("AnchorY", this.anchor.y);
        tag.putDouble("AnchorZ", this.anchor.z);
        tag.putInt("WarningTicks", this.warningTicks);
        tag.putInt("FadeStartTick", this.fadeStartTick);
        tag.putInt("FadeTicks", this.fadeTicks);
        tag.putDouble("AttackWidth", this.attackWidth);
        tag.putDouble("AttackLength", this.attackLength);
        tag.putFloat("AttackDamage", this.attackDamage);
        tag.putBoolean("PlayHitSound", this.playHitSound);
        tag.putBoolean("AttackPerformed", this.attackPerformed);
        tag.putInt("AnimationMode", this.entityData.get(DATA_ANIMATION_MODE));
        tag.putDouble("LandingX", this.landingCenter.x);
        tag.putDouble("LandingY", this.landingCenter.y);
        tag.putDouble("LandingZ", this.landingCenter.z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<DeniaIllusionEntity> controller = new SpawnSynchronizedAnimationController(
                this,
                "body",
                ANIMATION_BLEND_TICKS,
                state -> {
                    int stage = staffStage();
                    state.setAnimation(stage > 0 ? STAFF_ATTACKS[stage - 1]
                            : this.usesSlamAnimation() ? AERIAL_CLEAVE_LOOP : ATTACK_1_SLOW);
                    return PlayState.CONTINUE;
                }
        );
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    @Override
    public double getTick(Object relatedObject) {
        return this.animationAge(0.0F);
    }

    public float renderAlpha(float partialTick) {
        float age = (float) this.entityAge(partialTick);
        if (this.usesSlamAnimation() && age < PHASE_3_SLAM_APPEAR_TICK) {
            return 0.0F;
        }
        int syncedFadeStartTick = this.syncedFadeStartTick();
        if (age <= syncedFadeStartTick) {
            return 0.55F;
        }
        float fadeProgress = Mth.clamp((age - syncedFadeStartTick) / Math.max(1.0F, (float) this.syncedFadeTicks()),
                0.0F, 1.0F);
        return 0.55F * (1.0F - fadeProgress);
    }

    private double animationAge(float partialTick) {
        double age = this.entityAge(partialTick);
        return this.usesSlamAnimation()
                ? Math.max(0.0D, age - PHASE_3_SLAM_APPEAR_TICK)
                : age;
    }

    private double entityAge(float partialTick) {
        long startGameTime = this.entityData.get(DATA_START_GAME_TIME);
        if (startGameTime <= 0L) {
            return Math.max(0.0D, this.tickCount + partialTick);
        }
        return Math.max(0.0D, this.level().getGameTime() - startGameTime + partialTick);
    }

    public float syncedYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public boolean usesSlamAnimation() {
        return this.entityData.get(DATA_ANIMATION_MODE) == ANIMATION_MODE_PHASE_3_SLAM;
    }

    private int staffStage() {
        int stage = entityData.get(DATA_ANIMATION_MODE) - FIRST_STAFF_MODE + 1;
        return stage >= 1 && stage <= STAFF_ATTACKS.length ? stage : 0;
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

    private void tickPhase3Slam(DeniaEntity owner) {
        if (this.tickCount == PHASE_3_SLAM_TELEPORT_EFFECT_TICK) {
            Vec3 destination = this.position();
            StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                    this,
                    destination.add(0.0D, -HIDDEN_TELEPORT_EFFECT_Y_OFFSET, 0.0D),
                    destination,
                    this.getBbHeight() * 0.5F);
        }
        if (this.tickCount == PHASE_3_SLAM_MOVE_START_TICK) {
            this.beginLandingTeleport(this.landingCenter);
        }
        if (this.tickCount == PHASE_3_SLAM_LAND_TICK) {
            this.finishLandingTeleport(this.landingCenter);
            StarFantasyVfx.slamShockwave(this, this.landingCenter, PHASE_3_SLAM_EFFECT_RADIUS * 1.5D);
            DeniaSlamEchoEntity.spawn(owner, this.landingCenter, PHASE_3_SLAM_EFFECT_RADIUS);
            StarFantasyVfx.stomp(this, this.landingCenter, 1.5F,
                    0.94F + this.random.nextFloat() * 0.12F);
        }
        if (this.tickCount >= PHASE_3_SLAM_LAND_TICK + PHASE_3_SLAM_FADE_TICKS) {
            this.discard();
        }
    }

    private void beginLandingTeleport(Vec3 destination) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 from = this.position();
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                0.9F + this.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.PORTAL,
                from.x, from.y + this.getBbHeight() * 0.5D, from.z,
                32, 0.45D, 0.7D, 0.45D, 0.07D);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setOldPosAndRot();
    }

    private void finishLandingTeleport(Vec3 destination) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        level.playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                1.0F + this.random.nextFloat() * 0.15F);
        level.sendParticles(ParticleTypes.PORTAL,
                destination.x, destination.y + this.getBbHeight() * 0.5D, destination.z,
                32, 0.45D, 0.7D, 0.45D, 0.07D);
    }

    private void tickClientLandingInterpolation() {
        if (this.clientLerpSteps <= 0) {
            return;
        }

        double steps = this.clientLerpSteps;
        this.setPos(
                this.getX() + (this.clientLerpX - this.getX()) / steps,
                this.getY() + (this.clientLerpY - this.getY()) / steps,
                this.getZ() + (this.clientLerpZ - this.getZ()) / steps);
        this.clientLerpSteps--;
        if (this.clientLerpSteps <= 0) {
            this.setPos(this.clientLerpX, this.clientLerpY, this.clientLerpZ);
        }
    }

    private void spawnWarning() {
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        StarFantasyVfx.groundRectangleWarning(
                this,
                this.position().add(0.0D, 0.06D, 0.0D),
                this.warningTicks,
                this.attackWidth,
                this.attackLength,
                this.getYRot(),
                PURPLE_WARNING_COLOR,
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

    private void performLaserAttack(DeniaEntity owner) {
        Vec3 forward = this.attackForward.lengthSqr() > 1.0E-6D ? this.attackForward.normalize() :
                this.horizontalForward();
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x).normalize();
        double halfWidth = this.attackWidth * 0.5D;
        Vec3 origin = this.position();
        double verticalHeight = Math.max(ATTACK_HEIGHT, this.attackWidth);
        AABB area = new AABB(
                origin.x - this.attackLength - this.attackWidth,
                origin.y - 0.25D,
                origin.z - this.attackLength - this.attackWidth,
                origin.x + this.attackLength + this.attackWidth,
                origin.y + verticalHeight,
                origin.z + this.attackLength + this.attackWidth
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class,
                area,
                target -> this.canDamageWithIllusion(target, owner)
        )) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(forward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > this.attackLength || sideDistance > halfWidth) {
                continue;
            }

            entity.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    entity, this.damageSources().fellOutOfWorld(), this.scaledDamage(this.attackDamage));
        }
    }

    private boolean canDamageWithIllusion(LivingEntity entity, DeniaEntity owner) {
        return entity != owner
                && entity.isAlive()
                && !isCreativeOrSpectatorPlayer(entity)
                && !(entity instanceof DeniaEntity)
                && !owner.isAlliedTo(entity)
                && !entity.isAlliedTo(owner);
    }

    private static boolean isCreativeOrSpectatorPlayer(LivingEntity entity) {
        return entity instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private float scaledDamage(float baseDamage) {
        if (baseDamage <= 0.0F) {
            return baseDamage;
        }
        double multiplier = Mth.clamp(DeniaConfig.damageMultiplier(), 0.0D, 1000.0D);
        return (float) (baseDamage * multiplier);
    }

    private void spawnLaserVisual(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        DeniaLaserEntity.spawn(level, owner, this.position().add(0.0D, LASER_VISUAL_Y_OFFSET, 0.0D),
                this.attackForward, this.attackWidth, this.attackLength, DeniaLaserEntity.DEFAULT_DURATION_TICKS);
    }

    private void playLaserHitSound() {
        if (!this.playHitSound || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        double maxDistanceSqr = LASER_HIT_LISTENER_RADIUS * LASER_HIT_LISTENER_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this.anchor) <= maxDistanceSqr) {
                player.playNotifySound(StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get(),
                        SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }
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
        return (float) (Mth.atan2(forward.z, forward.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static final class SpawnSynchronizedAnimationController
            extends AnimationController<DeniaIllusionEntity> {
        private final DeniaIllusionEntity illusion;

        private SpawnSynchronizedAnimationController(
                DeniaIllusionEntity animatable,
                String name,
                int transitionLength,
                AnimationStateHandler<DeniaIllusionEntity> stateHandler) {
            super(animatable, name, transitionLength, stateHandler);
            this.illusion = animatable;
        }

        @Override
        protected double adjustTick(double tick) {
            this.shouldResetTick = false;
            this.tickOffset = 0.0D;
            double speed = this.illusion.usesSlamAnimation() || this.illusion.staffStage() > 0
                    ? PHASE_3_SLAM_ANIMATION_SPEED
                    : DEFAULT_ANIMATION_SPEED;
            return speed * Math.max(0.0D, tick);
        }
    }
}
