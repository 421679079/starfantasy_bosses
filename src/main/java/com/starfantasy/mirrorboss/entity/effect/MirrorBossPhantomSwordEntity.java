package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MirrorBossPhantomSwordEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final int MODE_STANDARD = 0;
    private static final int MODE_HEAVY_RAIN = 1;
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FIRED =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> HORIZONTAL_OFFSET =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VERTICAL_OFFSET =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VISUAL_SCALE =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STANDBY_GROW_TICKS =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HITBOX_SIZE =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STANDBY_YAW =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STANDBY_PITCH =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FOLLOW_OWNER_STANDBY =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> RAIN_HOVER_TICKS =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RAIN_FALL_TICKS =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RAIN_FADE_TICKS =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RAIN_START_Y =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RAIN_GROUND_Y =
            SynchedEntityData.defineId(MirrorBossPhantomSwordEntity.class, EntityDataSerializers.FLOAT);

    private final Set<Integer> damagedTargetIds = new HashSet<>();
    private UUID ownerUuid;
    private int warmupRemaining;
    private int firedTicks;
    private double speed = 2.0D;
    private double damage = 1.0D;
    private double targetRange = 24.0D;
    private String damageLabel = "combo5_phantom_sword";

    public MirrorBossPhantomSwordEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossPhantomSwordEntity(Level level) {
        this(MirrorBossEntityRegistry.PHANTOM_SWORD.get(), level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER_ID, -1);
        this.entityData.define(COLOR, 0x66CCFF);
        this.entityData.define(LIFETIME, 40);
        this.entityData.define(FIRED, false);
        this.entityData.define(HORIZONTAL_OFFSET, 0.0F);
        this.entityData.define(VERTICAL_OFFSET, 0.0F);
        this.entityData.define(VISUAL_SCALE, 1.0F);
        this.entityData.define(STANDBY_GROW_TICKS, 0);
        this.entityData.define(HITBOX_SIZE, 1.0F);
        this.entityData.define(ROLL, 0.0F);
        this.entityData.define(STANDBY_YAW, 0.0F);
        this.entityData.define(STANDBY_PITCH, 0.0F);
        this.entityData.define(MODE, MODE_STANDARD);
        this.entityData.define(FOLLOW_OWNER_STANDBY, false);
        this.entityData.define(RAIN_HOVER_TICKS, 18);
        this.entityData.define(RAIN_FALL_TICKS, 2);
        this.entityData.define(RAIN_FADE_TICKS, 10);
        this.entityData.define(RAIN_START_Y, 0.0F);
        this.entityData.define(RAIN_GROUND_Y, 0.0F);
    }

    public void configureStandby(MirrorBossEntity owner, int warmupTicks, int travelLifetimeTicks,
                                 double speed, double damage, double hitboxSize, double targetRange,
                                 float horizontalOffset, float verticalOffset, float visualScale,
                                 int standbyGrowTicks, int color, float roll, String damageLabel) {
        this.ownerUuid = owner.getUUID();
        this.setOwnerId(owner.getId());
        this.warmupRemaining = Math.max(0, warmupTicks);
        this.setLifetime(Math.max(1, travelLifetimeTicks));
        this.speed = Math.max(0.0D, speed);
        this.damage = Math.max(0.0D, damage);
        this.targetRange = Math.max(1.0D, targetRange);
        this.damageLabel = damageLabel == null || damageLabel.isBlank() ? "combo5_phantom_sword" : damageLabel;
        this.setColor(color & 0xFFFFFF);
        this.setRoll(roll);
        this.setStandbyOffsets(horizontalOffset, verticalOffset);
        this.setVisualScale(visualScale);
        this.setStandbyGrowTicks(standbyGrowTicks);
        this.setHitboxSize(hitboxSize);
        this.setFired(false);
        this.setMode(MODE_STANDARD);
        this.setFollowOwnerStandby(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInitialStandbyRotation(owner);
    }

    public void configureAttachedStandby(MirrorBossEntity owner, int warmupTicks, int travelLifetimeTicks,
                                         double speed, double damage, double hitboxSize, double targetRange,
                                         float horizontalOffset, float verticalOffset, float visualScale,
                                         int standbyGrowTicks, int color, float roll, String damageLabel) {
        this.configureStandby(owner, warmupTicks, travelLifetimeTicks, speed, damage, hitboxSize, targetRange,
                horizontalOffset, verticalOffset, visualScale, standbyGrowTicks, color, roll, damageLabel);
        this.setFollowOwnerStandby(true);
        this.updateAttachedStandbyTransform(owner);
    }

    public void configureHeavyRain(MirrorBossEntity owner, int hoverTicks, int fallTicks, int fadeTicks,
                                   float visualScale, int growTicks, int color, float roll,
                                   double groundY) {
        this.ownerUuid = owner.getUUID();
        this.setOwnerId(owner.getId());
        this.setMode(MODE_HEAVY_RAIN);
        this.setFollowOwnerStandby(false);
        this.setFired(false);
        this.setVisualScale(visualScale);
        this.setStandbyGrowTicks(growTicks);
        this.setColor(color);
        this.setRoll(roll);
        this.entityData.set(RAIN_HOVER_TICKS, Math.max(0, hoverTicks));
        this.entityData.set(RAIN_FALL_TICKS, Math.max(1, fallTicks));
        this.entityData.set(RAIN_FADE_TICKS, Math.max(1, fadeTicks));
        this.entityData.set(RAIN_START_Y, (float) this.getY());
        this.entityData.set(RAIN_GROUND_Y, (float) groundY);
        this.setStandbyRotation(owner.getRandom().nextFloat() * 360.0F, -90.0F);
        this.applyRotation(this.getStandbyYaw(), this.getStandbyPitch(), true);
        this.setDeltaMovement(Vec3.ZERO);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.getMode() == MODE_HEAVY_RAIN) {
            this.tickHeavyRain();
            return;
        }
        if (!this.hasFired()) {
            this.tickStandby();
            return;
        }

        this.tickFired();
        if (!this.level().isClientSide()) {
            this.firedTicks++;
            if (this.firedTicks >= this.getLifetime()) {
                this.discard();
            }
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double renderDistance = Math.max(64.0D, this.getVisualScale() * 96.0D);
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(4.0D * Math.max(.1F, this.getVisualScale()))
                .expandTowards(this.attachedRenderOffset(0)).expandTowards(this.attachedRenderOffset(1));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeInt(this.getOwnerId());
        buffer.writeInt(this.getColor());
        buffer.writeInt(this.getLifetime());
        buffer.writeBoolean(this.hasFired());
        buffer.writeFloat(this.getHorizontalOffset());
        buffer.writeFloat(this.getVerticalOffset());
        buffer.writeFloat(this.getVisualScale());
        buffer.writeInt(this.getStandbyGrowTicks());
        buffer.writeFloat(this.getHitboxSize());
        buffer.writeFloat(this.getRoll());
        buffer.writeFloat(this.getStandbyYaw());
        buffer.writeFloat(this.getStandbyPitch());
        buffer.writeInt(this.getMode());
        buffer.writeBoolean(this.shouldFollowOwnerStandby());
        buffer.writeInt(this.entityData.get(RAIN_HOVER_TICKS));
        buffer.writeInt(this.entityData.get(RAIN_FALL_TICKS));
        buffer.writeInt(this.entityData.get(RAIN_FADE_TICKS));
        buffer.writeFloat(this.entityData.get(RAIN_START_Y));
        buffer.writeFloat(this.entityData.get(RAIN_GROUND_Y));
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        this.setOwnerId(buffer.readInt());
        this.setColor(buffer.readInt());
        this.setLifetime(buffer.readInt());
        this.setFired(buffer.readBoolean());
        this.setStandbyOffsets(buffer.readFloat(), buffer.readFloat());
        this.setVisualScale(buffer.readFloat());
        this.setStandbyGrowTicks(buffer.readInt());
        this.setHitboxSize(buffer.readFloat());
        this.setRoll(buffer.readFloat());
        this.setStandbyRotation(buffer.readFloat(), buffer.readFloat());
        this.setMode(buffer.readInt());
        this.setFollowOwnerStandby(buffer.readBoolean());
        this.entityData.set(RAIN_HOVER_TICKS, buffer.readInt());
        this.entityData.set(RAIN_FALL_TICKS, buffer.readInt());
        this.entityData.set(RAIN_FADE_TICKS, buffer.readInt());
        this.entityData.set(RAIN_START_Y, buffer.readFloat());
        this.entityData.set(RAIN_GROUND_Y, buffer.readFloat());
        this.applyRotation(this.getStandbyYaw(), this.getStandbyPitch(), true);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putInt("OwnerId", this.getOwnerId());
        tag.putBoolean("Fired", this.hasFired());
        tag.putInt("WarmupRemaining", this.warmupRemaining);
        tag.putInt("FiredTicks", this.firedTicks);
        tag.putInt("TravelLifetime", this.getLifetime());
        tag.putDouble("Speed", this.speed);
        tag.putDouble("Damage", this.damage);
        tag.putDouble("TargetRange", this.targetRange);
        tag.putString("DamageLabel", this.damageLabel);
        tag.putInt("Color", this.getColor());
        tag.putFloat("HorizontalOffset", this.getHorizontalOffset());
        tag.putFloat("VerticalOffset", this.getVerticalOffset());
        tag.putFloat("VisualScale", this.getVisualScale());
        tag.putInt("StandbyGrowTicks", this.getStandbyGrowTicks());
        tag.putFloat("HitboxSize", this.getHitboxSize());
        tag.putFloat("Roll", this.getRoll());
        tag.putFloat("StandbyYaw", this.getStandbyYaw());
        tag.putFloat("StandbyPitch", this.getStandbyPitch());
        tag.putInt("Mode", this.getMode());
        tag.putBoolean("FollowOwnerStandby", this.shouldFollowOwnerStandby());
        tag.putInt("RainHoverTicks", this.entityData.get(RAIN_HOVER_TICKS));
        tag.putInt("RainFallTicks", this.entityData.get(RAIN_FALL_TICKS));
        tag.putInt("RainFadeTicks", this.entityData.get(RAIN_FADE_TICKS));
        tag.putFloat("RainStartY", this.entityData.get(RAIN_START_Y));
        tag.putFloat("RainGroundY", this.entityData.get(RAIN_GROUND_Y));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.setOwnerId(tag.contains("OwnerId") ? tag.getInt("OwnerId") : -1);
        this.setFired(tag.getBoolean("Fired"));
        this.warmupRemaining = Math.max(0, tag.getInt("WarmupRemaining"));
        this.firedTicks = Math.max(0, tag.getInt("FiredTicks"));
        this.setLifetime(tag.contains("TravelLifetime") ? tag.getInt("TravelLifetime") : 40);
        this.speed = tag.contains("Speed") ? Math.max(0.0D, tag.getDouble("Speed")) : 2.0D;
        this.damage = tag.contains("Damage") ? Math.max(0.0D, tag.getDouble("Damage")) : 1.0D;
        this.targetRange = tag.contains("TargetRange") ? Math.max(1.0D, tag.getDouble("TargetRange")) : 24.0D;
        this.damageLabel = tag.contains("DamageLabel") ? tag.getString("DamageLabel") : "combo5_phantom_sword";
        if (this.damageLabel == null || this.damageLabel.isBlank()) {
            this.damageLabel = "combo5_phantom_sword";
        }
        this.setColor(tag.contains("Color") ? tag.getInt("Color") : 0x66CCFF);
        this.setStandbyOffsets(tag.contains("HorizontalOffset") ? tag.getFloat("HorizontalOffset") : 0.0F,
                tag.contains("VerticalOffset") ? tag.getFloat("VerticalOffset") : 0.0F);
        this.setVisualScale(tag.contains("VisualScale") ? tag.getFloat("VisualScale") : 1.0F);
        this.setStandbyGrowTicks(tag.contains("StandbyGrowTicks") ? tag.getInt("StandbyGrowTicks") : 0);
        this.setHitboxSize(tag.contains("HitboxSize") ? tag.getFloat("HitboxSize") : 1.0F);
        this.setRoll(tag.contains("Roll") ? tag.getFloat("Roll") : 0.0F);
        this.setStandbyRotation(tag.contains("StandbyYaw") ? tag.getFloat("StandbyYaw") : this.getYRot(),
                tag.contains("StandbyPitch") ? tag.getFloat("StandbyPitch") : this.getXRot());
        this.setMode(tag.contains("Mode") ? tag.getInt("Mode") : MODE_STANDARD);
        this.setFollowOwnerStandby(tag.getBoolean("FollowOwnerStandby"));
        this.entityData.set(RAIN_HOVER_TICKS, tag.contains("RainHoverTicks") ? tag.getInt("RainHoverTicks") : 18);
        this.entityData.set(RAIN_FALL_TICKS, tag.contains("RainFallTicks") ? tag.getInt("RainFallTicks") : 2);
        this.entityData.set(RAIN_FADE_TICKS, tag.contains("RainFadeTicks") ? tag.getInt("RainFadeTicks") : 10);
        this.entityData.set(RAIN_START_Y, tag.contains("RainStartY") ? tag.getFloat("RainStartY") : (float) this.getY());
        this.entityData.set(RAIN_GROUND_Y, tag.contains("RainGroundY") ? tag.getFloat("RainGroundY") : (float) this.getY());
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public int getColor() {
        return this.entityData.get(COLOR);
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public float getVisualScale() {
        return this.entityData.get(VISUAL_SCALE);
    }

    public int getStandbyGrowTicks() {
        return this.entityData.get(STANDBY_GROW_TICKS);
    }

    public float getHitboxSize() {
        return this.entityData.get(HITBOX_SIZE);
    }

    public float getRoll() {
        return this.entityData.get(ROLL);
    }

    public float getRenderAlpha(float partialTick) {
        if (this.getMode() != MODE_HEAVY_RAIN) {
            return 1.0F;
        }
        float age = this.tickCount + partialTick;
        int fadeStart = this.entityData.get(RAIN_HOVER_TICKS) + this.entityData.get(RAIN_FALL_TICKS);
        int fadeTicks = Math.max(1, this.entityData.get(RAIN_FADE_TICKS));
        return Mth.clamp(1.0F - (age - fadeStart) / fadeTicks, 0.0F, 1.0F);
    }

    public float getRenderTrailStrength(float partialTick) {
        if (this.getMode() == MODE_HEAVY_RAIN) {
            float fallAge = this.tickCount + partialTick - this.entityData.get(RAIN_HOVER_TICKS);
            float fallTicks = Math.max(1, this.entityData.get(RAIN_FALL_TICKS));
            return Mth.clamp(fallAge / .65F, 0, 1) * Mth.clamp((fallTicks + 2 - fallAge) / 2, 0, 1);
        }
        return this.hasFired() ? (float) Math.min(1, this.getDeltaMovement().length()) : 0;
    }

    public Vec3 attachedRenderOffset(float partialTick) {
        if (!this.isAttachedStandbyActive()) {
            return Vec3.ZERO;
        }
        Entity owner = this.getOwnerEntity();
        if (!(owner instanceof MirrorBossEntity boss)) {
            return Vec3.ZERO;
        }
        Vec3 desiredPosition = this.attachedPosition(boss, this.getMirrorTargetEntity(boss), partialTick);
        return desiredPosition.subtract(this.getPosition(partialTick));
    }

    public float renderYaw(float partialTick) {
        Vec3 direction = this.attachedAimDirection(partialTick);
        return direction == null
                ? Mth.lerp(partialTick, this.yRotO, this.getYRot())
                : yawFromMotion(direction);
    }

    public float renderPitch(float partialTick) {
        Vec3 direction = this.attachedAimDirection(partialTick);
        return direction == null
                ? Mth.lerp(partialTick, this.xRotO, this.getXRot())
                : pitchFromMotion(direction);
    }

    private int getOwnerId() {
        return this.entityData.get(OWNER_ID);
    }

    private void setOwnerId(int ownerId) {
        this.entityData.set(OWNER_ID, ownerId);
    }

    private void setColor(int color) {
        this.entityData.set(COLOR, color & 0xFFFFFF);
    }

    private void setLifetime(int lifetime) {
        this.entityData.set(LIFETIME, Math.max(1, lifetime));
    }

    private boolean hasFired() {
        return this.entityData.get(FIRED);
    }

    private void setFired(boolean fired) {
        this.entityData.set(FIRED, fired);
    }

    private float getHorizontalOffset() {
        return this.entityData.get(HORIZONTAL_OFFSET);
    }

    private float getVerticalOffset() {
        return this.entityData.get(VERTICAL_OFFSET);
    }

    private void setStandbyOffsets(float horizontalOffset, float verticalOffset) {
        this.entityData.set(HORIZONTAL_OFFSET, horizontalOffset);
        this.entityData.set(VERTICAL_OFFSET, verticalOffset);
    }

    private void setVisualScale(float visualScale) {
        this.entityData.set(VISUAL_SCALE, Math.max(0.1F, visualScale));
    }

    private void setStandbyGrowTicks(int standbyGrowTicks) {
        this.entityData.set(STANDBY_GROW_TICKS, Math.max(0, standbyGrowTicks));
    }

    private void setHitboxSize(double hitboxSize) {
        this.entityData.set(HITBOX_SIZE, (float) Math.max(0.1D, hitboxSize));
    }

    private void setRoll(float roll) {
        this.entityData.set(ROLL, roll);
    }

    private float getStandbyYaw() {
        return this.entityData.get(STANDBY_YAW);
    }

    private float getStandbyPitch() {
        return this.entityData.get(STANDBY_PITCH);
    }

    private void setStandbyRotation(float yaw, float pitch) {
        this.entityData.set(STANDBY_YAW, yaw);
        this.entityData.set(STANDBY_PITCH, pitch);
    }

    private int getMode() {
        return this.entityData.get(MODE);
    }

    private void setMode(int mode) {
        this.entityData.set(MODE, mode);
    }

    private boolean shouldFollowOwnerStandby() {
        return this.entityData.get(FOLLOW_OWNER_STANDBY);
    }

    private void setFollowOwnerStandby(boolean follow) {
        this.entityData.set(FOLLOW_OWNER_STANDBY, follow);
    }

    private void tickStandby() {
        Entity owner = this.getOwnerEntity();
        if (!(owner instanceof MirrorBossEntity boss) || !owner.isAlive()) {
            if (!this.level().isClientSide()) {
                this.discard();
            }
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (this.shouldFollowOwnerStandby()) {
            this.updateAttachedStandbyTransform(boss);
        } else {
            this.applyRotation(this.getStandbyYaw(), this.getStandbyPitch(), true);
        }
        this.setDeltaMovement(Vec3.ZERO);

        if (!this.level().isClientSide()) {
            if (this.warmupRemaining > 0) {
                this.warmupRemaining--;
            }
            if (this.warmupRemaining <= 0) {
                this.fireFromStandby(boss);
            }
        }
    }

    private void updateAttachedStandbyTransform(MirrorBossEntity owner) {
        Entity target = this.getMirrorTargetEntity(owner);
        Vec3 attachedPosition = this.attachedPosition(owner, target, 1.0F);
        this.setPos(attachedPosition.x, attachedPosition.y, attachedPosition.z);

        if (!this.level().isClientSide()) {
            Vec3 direction = this.aimDirection(owner, target, 1.0F);
            this.setStandbyRotation(yawFromMotion(direction), pitchFromMotion(direction));
        }
        this.applyRotation(this.getStandbyYaw(), this.getStandbyPitch(), true);
        this.hasImpulse = true;
    }

    private boolean isAttachedStandbyActive() {
        return this.shouldFollowOwnerStandby() && !this.hasFired() && this.getMode() == MODE_STANDARD;
    }

    private Entity getMirrorTargetEntity(MirrorBossEntity owner) {
        return owner.getMirrorTargetUuid()
                .map(uuid -> owner.level().getPlayerByUUID(uuid))
                .filter(Entity::isAlive)
                .orElse(null);
    }

    private Vec3 attachedPosition(MirrorBossEntity owner, Entity target, float partialTick) {
        Vec3 ownerPosition = owner.getPosition(partialTick);
        Vec3 forward = target == null
                ? owner.getLookAngle()
                : target.getPosition(partialTick).subtract(ownerPosition);
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() < 1.0E-6D) {
            Vec3 look = owner.getLookAngle();
            forward = new Vec3(look.x, 0.0D, look.z);
        }
        if (forward.lengthSqr() < 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return ownerPosition
                .add(right.scale(this.getHorizontalOffset()))
                .add(0.0D, this.getVerticalOffset(), 0.0D);
    }

    private Vec3 attachedAimDirection(float partialTick) {
        if (!this.isAttachedStandbyActive()) {
            return null;
        }
        Entity owner = this.getOwnerEntity();
        if (!(owner instanceof MirrorBossEntity boss)) {
            return null;
        }
        return this.aimDirection(boss, this.getMirrorTargetEntity(boss), partialTick);
    }

    private Vec3 aimDirection(MirrorBossEntity owner, Entity target, float partialTick) {
        Vec3 direction;
        if (target != null) {
            Vec3 ownerEye = owner.getPosition(partialTick).add(0.0D, owner.getBbHeight() * 0.85D, 0.0D);
            Vec3 targetCenter = target.getPosition(partialTick).add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            direction = targetCenter.subtract(ownerEye);
        } else {
            direction = owner.getLookAngle();
        }
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    private void tickHeavyRain() {
        int hoverTicks = Math.max(0, this.entityData.get(RAIN_HOVER_TICKS));
        int fallTicks = Math.max(1, this.entityData.get(RAIN_FALL_TICKS));
        int fadeTicks = Math.max(1, this.entityData.get(RAIN_FADE_TICKS));
        double progress = Mth.clamp((this.tickCount - hoverTicks) / (double) fallTicks, 0.0D, 1.0D);
        double y = Mth.lerp(progress, this.entityData.get(RAIN_START_Y), this.entityData.get(RAIN_GROUND_Y));
        this.setPos(this.getX(), y, this.getZ());
        this.applyRotation(this.getStandbyYaw(), this.getStandbyPitch(), true);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide() && this.tickCount >= hoverTicks + fallTicks + fadeTicks) {
            this.discard();
        }
    }

    private void fireFromStandby(MirrorBossEntity owner) {
        Vec3 targetPosition = this.resolveTargetPosition(owner);
        Vec3 direction = targetPosition.subtract(this.position());
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = owner.getLookAngle();
        }
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }

        direction = direction.normalize();
        this.setFired(true);
        this.firedTicks = 0;
        this.setDeltaMovement(direction.scale(this.speed));
        this.updateRotationFromMotion(this.getDeltaMovement(), true);
        this.hasImpulse = true;
    }

    private void tickFired() {
        Vec3 start = this.position();
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6D) {
            if (!this.level().isClientSide()) {
                this.discard();
            }
            return;
        }

        this.updateRotationFromMotion(motion, false);
        Vec3 end = start.add(motion);
        if (!this.level().isClientSide()) {
            for (Entity entity : this.findHits(start, end)) {
                this.damageCandidate(entity);
            }
        }

        this.setPos(end.x, end.y, end.z);
        this.hasImpulse = true;
    }

    private List<Entity> findHits(Vec3 start, Vec3 end) {
        float traceRadius = this.getHitboxSize();
        AABB searchBox = new AABB(start, end).inflate(traceRadius);
        List<Entity> hits = new ArrayList<>();
        for (Entity entity : this.level().getEntities(this, searchBox, this::canHitCandidate)) {
            AABB inflatedBox = entity.getBoundingBox().inflate(traceRadius);
            Optional<Vec3> clipped = inflatedBox.clip(start, end);
            if (clipped.isPresent() || inflatedBox.contains(start)) {
                hits.add(entity);
            }
        }
        return hits;
    }

    private void damageCandidate(Entity rawTarget) {
        int targetId = this.getTrackedTargetId(rawTarget);
        if (!this.damagedTargetIds.add(targetId)) {
            return;
        }
        Entity target = this.resolveParent(rawTarget);
        MirrorBossEntity owner = this.getOwnerBoss();
        if (owner == null || !(target instanceof LivingEntity livingTarget) || !livingTarget.isAlive()) {
            return;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        SlashBladeCompat.applyMirrorDirectDamage(
                owner,
                livingTarget,
                this.damage,
                0.0D,
                0.0D,
                settings,
                settings.debugLog,
                this.damageLabel
        );
    }

    private Vec3 resolveTargetPosition(MirrorBossEntity owner) {
        ServerPlayer target = owner.getMirrorTargetPlayer();
        if (target != null && target.isAlive()
                && target.position().distanceToSqr(this.position()) <= this.targetRange * this.targetRange) {
            return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        }
        return owner.getEyePosition(1.0F).add(owner.getLookAngle().scale(Math.max(40.0D, this.targetRange)));
    }

    private boolean canHitCandidate(Entity entity) {
        if (entity == this || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        Entity resolved = this.resolveParent(entity);
        if (!(resolved instanceof LivingEntity) || resolved instanceof MirrorBossEntity) {
            return false;
        }
        Entity owner = this.getOwnerEntity();
        if (resolved == owner || entity == owner) {
            return false;
        }
        return !this.damagedTargetIds.contains(this.getTrackedTargetId(entity));
    }

    private Entity resolveParent(Entity entity) {
        if (entity instanceof PartEntity<?> part && part.getParent() != null) {
            return part.getParent();
        }
        return entity;
    }

    private int getTrackedTargetId(Entity entity) {
        Entity resolved = this.resolveParent(entity);
        return resolved.getId();
    }

    private MirrorBossEntity getOwnerBoss() {
        Entity owner = this.getOwnerEntity();
        return owner instanceof MirrorBossEntity boss ? boss : null;
    }

    private Entity getOwnerEntity() {
        if (this.ownerUuid != null && this.level() instanceof ServerLevel serverLevel) {
            Entity owner = serverLevel.getEntity(this.ownerUuid);
            if (owner != null) {
                return owner;
            }
        }
        int ownerId = this.getOwnerId();
        return ownerId >= 0 ? this.level().getEntity(ownerId) : null;
    }

    private void updateRotationFromMotion(Vec3 motion, boolean initializePrevious) {
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 direction = motion.normalize();
        float yaw = yawFromMotion(direction);
        float pitch = pitchFromMotion(direction);
        this.applyRotation(yaw, pitch, initializePrevious);
    }

    private void applyRotation(float yaw, float pitch, boolean initializePrevious) {
        this.setYRot(yaw);
        this.setXRot(pitch);
        if (initializePrevious) {
            this.yRotO = yaw;
            this.xRotO = pitch;
        }
    }

    private static float yawFromMotion(Vec3 direction) {
        return (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
    }

    private static float pitchFromMotion(Vec3 direction) {
        double horizontalDistance = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        return (float) (Mth.atan2(direction.y, horizontalDistance) * (180.0D / Math.PI));
    }

    private void setInitialStandbyRotation(MirrorBossEntity owner) {
        Vec3 direction = owner.getLookAngle();
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = Vec3.directionFromRotation(owner.getXRot(), owner.getYRot());
        }
        direction = direction.normalize();
        float yaw = yawFromMotion(direction);
        float pitch = pitchFromMotion(direction);
        this.setStandbyRotation(yaw, pitch);
        this.applyRotation(yaw, pitch, true);
    }
}
