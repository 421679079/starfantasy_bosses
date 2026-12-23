package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public class MirrorBossSlashDriveEntity extends Entity {
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MirrorBossSlashDriveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossSlashDriveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VISUAL_SCALE =
            SynchedEntityData.defineId(MirrorBossSlashDriveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HITBOX_SIZE =
            SynchedEntityData.defineId(MirrorBossSlashDriveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(MirrorBossSlashDriveEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private double damage;
    private boolean damageEnabled = true;
    private boolean magicDamage;
    private String damageLabel = "combo4_slash_drive";
    private final Set<Integer> damagedTargetIds = new HashSet<>();

    public MirrorBossSlashDriveEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossSlashDriveEntity(Level level, MirrorBossEntity boss, Vec3 position, Vec3 direction,
                                      int color, float visualScale, float hitboxSize, double speed,
                                      int lifetime, double damage, float roll, boolean damageEnabled,
                                      String damageLabel) {
        this(level, boss, position, direction, color, visualScale, hitboxSize, speed, lifetime, damage, roll,
                damageEnabled, damageLabel, false);
    }

    public MirrorBossSlashDriveEntity(Level level, MirrorBossEntity boss, Vec3 position, Vec3 direction,
                                      int color, float visualScale, float hitboxSize, double speed,
                                      int lifetime, double damage, float roll, boolean damageEnabled,
                                      String damageLabel, boolean magicDamage) {
        this(MirrorBossEntityRegistry.SLASH_DRIVE.get(), level);
        Vec3 normalizedDirection = direction.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : direction.normalize();
        this.ownerUuid = boss.getUUID();
        this.damage = Math.max(0.0D, damage);
        this.damageEnabled = damageEnabled && this.damage > 0.0D;
        this.magicDamage = magicDamage;
        this.damageLabel = damageLabel == null || damageLabel.isBlank() ? "combo4_slash_drive" : damageLabel;
        this.entityData.set(COLOR, color & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, lifetime));
        this.entityData.set(VISUAL_SCALE, Math.max(0.1F, visualScale));
        this.entityData.set(HITBOX_SIZE, Math.max(0.1F, hitboxSize));
        this.entityData.set(ROLL, roll);
        this.setPos(position);
        Vec3 motion = normalizedDirection.scale(Math.max(0.0D, speed));
        this.setDeltaMovement(motion);
        this.updateRotationFromMotion(motion, true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(COLOR, 0x0053FF);
        this.entityData.define(LIFETIME, 20);
        this.entityData.define(VISUAL_SCALE, 2.0F);
        this.entityData.define(HITBOX_SIZE, 2.0F);
        this.entityData.define(ROLL, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.tickCount >= this.getLifetime()) {
            this.discard();
            return;
        }

        Vec3 start = this.position();
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6D) {
            this.discard();
            return;
        }
        this.updateRotationFromMotion(motion, false);

        Vec3 end = start.add(motion);
        if (!this.level().isClientSide() && this.damageEnabled) {
            for (EntityHitResult hit : this.findHits(start, end)) {
                if (hit.getEntity() instanceof LivingEntity livingTarget) {
                    int targetId = livingTarget.getId();
                    if (this.damagedTargetIds.add(targetId)) {
                        this.damageTarget(livingTarget);
                    }
                }
            }
        }

        this.setPos(end);
        this.hasImpulse = true;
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
        return this.getBoundingBox().inflate(5.0D * Math.max(0.1F, this.getVisualScale()));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.damage = Math.max(0.0D, tag.getDouble("Damage"));
        this.damageLabel = tag.getString("DamageLabel");
        if (this.damageLabel == null || this.damageLabel.isBlank()) {
            this.damageLabel = "combo4_slash_drive";
        }
        this.damageEnabled = !tag.contains("DamageEnabled") || tag.getBoolean("DamageEnabled");
        this.magicDamage = tag.getBoolean("MagicDamage");
        if (this.damage <= 0.0D) {
            this.damageEnabled = false;
        }
        this.entityData.set(COLOR, tag.getInt("Color") & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, tag.getInt("Lifetime")));
        this.entityData.set(VISUAL_SCALE, Math.max(0.1F, tag.getFloat("VisualScale")));
        this.entityData.set(HITBOX_SIZE, Math.max(0.1F, tag.getFloat("HitboxSize")));
        this.entityData.set(ROLL, tag.getFloat("Roll"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putDouble("Damage", this.damage);
        tag.putBoolean("DamageEnabled", this.damageEnabled);
        tag.putBoolean("MagicDamage", this.magicDamage);
        tag.putString("DamageLabel", this.damageLabel);
        tag.putInt("Color", this.getColor());
        tag.putInt("Lifetime", this.getLifetime());
        tag.putFloat("VisualScale", this.getVisualScale());
        tag.putFloat("HitboxSize", this.getHitboxSize());
        tag.putFloat("Roll", this.getRoll());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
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

    public float getHitboxSize() {
        return this.entityData.get(HITBOX_SIZE);
    }

    public float getRoll() {
        return this.entityData.get(ROLL);
    }

    private List<EntityHitResult> findHits(Vec3 start, Vec3 end) {
        float traceRadius = this.getHitboxSize();
        AABB searchBox = new AABB(start, end).inflate(traceRadius);
        Predicate<Entity> predicate = this::canHitCandidate;
        List<EntityHitResult> hits = new ArrayList<>();
        for (Entity entity : this.level().getEntities(this, searchBox, predicate)) {
            AABB inflatedBox = entity.getBoundingBox().inflate(traceRadius);
            Optional<Vec3> clipped = inflatedBox.clip(start, end);
            Vec3 hitPosition = clipped.orElseGet(() -> inflatedBox.contains(start) ? start : null);
            if (hitPosition == null) {
                continue;
            }
            hits.add(new EntityHitResult(entity, hitPosition));
        }
        return hits;
    }

    private boolean canHitCandidate(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.isSpectator() || !entity.isAlive()) {
            return false;
        }
        if (this.damagedTargetIds.contains(entity.getId())) {
            return false;
        }
        MirrorBossEntity owner = this.getOwnerBoss();
        return entity != owner && !(entity instanceof MirrorBossEntity);
    }

    private void damageTarget(LivingEntity target) {
        if (!this.damageEnabled || this.damage <= 0.0D) {
            return;
        }
        MirrorBossEntity owner = this.getOwnerBoss();
        if (owner == null || !owner.isAlive()) {
            return;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        if (this.magicDamage) {
            SlashBladeCompat.applyMirrorDirectMagicDamage(
                    owner,
                    target,
                    this.damage,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    this.damageLabel
            );
        } else {
            SlashBladeCompat.applyMirrorDirectDamage(
                    owner,
                    target,
                    this.damage,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    this.damageLabel
            );
        }
    }

    private MirrorBossEntity getOwnerBoss() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        Entity owner = serverLevel.getEntity(this.ownerUuid);
        return owner instanceof MirrorBossEntity boss ? boss : null;
    }

    private void updateRotationFromMotion(Vec3 motion, boolean initializePrevious) {
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 direction = motion.normalize();
        float yaw = yawFromMotion(direction);
        float pitch = pitchFromMotion(direction);
        this.setYRot(yaw);
        this.setXRot(pitch);
        if (initializePrevious) {
            this.yRotO = yaw;
            this.xRotO = pitch;
        }
    }

    public static float yawFromMotion(Vec3 direction) {
        return (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
    }

    public static float pitchFromMotion(Vec3 direction) {
        double horizontalDistance = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        return (float) (Mth.atan2(direction.y, horizontalDistance) * (180.0D / Math.PI));
    }
}
