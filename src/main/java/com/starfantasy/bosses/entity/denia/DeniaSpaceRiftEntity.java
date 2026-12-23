package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaSpaceRiftEntity extends Entity {
    private static final EntityDataAccessor<Boolean> SLASH_ONLY=SynchedEntityData.defineId(DeniaSpaceRiftEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> ROLL=SynchedEntityData.defineId(DeniaSpaceRiftEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> REVERSE=SynchedEntityData.defineId(DeniaSpaceRiftEntity.class,EntityDataSerializers.BOOLEAN);
    public static final int MELEE_LIFETIME=10;
    public static final float MELEE_HALF_LENGTH=15;
    public static DeniaSpaceRiftEntity spawnMelee(ServerLevel level,Vec3 center,float yaw,float roll,boolean reverse) {
        var rift=new DeniaSpaceRiftEntity(StarFantasyBossEntityRegistry.DENIA_SPACE_RIFT.get(),level);
        rift.moveTo(center.x,center.y,center.z,yaw,0);
        rift.entityData.set(SLASH_ONLY,true);rift.entityData.set(ROLL,roll);rift.entityData.set(REVERSE,reverse);
        level.addFreshEntity(rift);return rift;
    }
    public boolean slashOnly(){return entityData.get(SLASH_ONLY);}
    public float getRoll(){return entityData.get(ROLL);}
    public boolean reverse(){return entityData.get(REVERSE);}
    private Vec3 meleeDiagonal(){
        double angle=Math.toRadians(getRoll());
        return horizontalRight().scale(Math.cos(angle)*MELEE_HALF_LENGTH).add(0,Math.sin(angle)*MELEE_HALF_LENGTH,0);
    }
    public static final float HALF_HORIZONTAL_LENGTH = 8.0F;
    public static final float HALF_VERTICAL_LENGTH = 2.5F;
    public static final float TOTAL_WIDTH = HALF_HORIZONTAL_LENGTH * 2.0F;
    public static final float TOTAL_HEIGHT = HALF_VERTICAL_LENGTH * 2.0F + 2.0F;
    public static final float CENTER_HEIGHT = 1.5F;
    public static final int BIRTH_TICKS = 5;
    public static final int HOLD_TICKS = 10;
    public static final int DISAPPEAR_TICKS = 10;
    public static final int LIFETIME_TICKS = BIRTH_TICKS + HOLD_TICKS + DISAPPEAR_TICKS;
    private static final double RENDER_DISTANCE = 512.0D;
    private static final double CULLING_PADDING = 128.0D;

    public static DeniaSpaceRiftEntity spawn(ServerLevel level, Vec3 groundCenter, float yaw) {
        DeniaSpaceRiftEntity rift = new DeniaSpaceRiftEntity(
                StarFantasyBossEntityRegistry.DENIA_SPACE_RIFT.get(), level);
        rift.moveTo(groundCenter.x, groundCenter.y + CENTER_HEIGHT, groundCenter.z, yaw, 0.0F);
        level.addFreshEntity(rift);
        return rift;
    }

    public DeniaSpaceRiftEntity(EntityType<? extends DeniaSpaceRiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public Vec3 startPoint() {
        if(slashOnly())return position().subtract(meleeDiagonal());
        Vec3 right = horizontalRight();
        return this.position().add(right.scale(-HALF_HORIZONTAL_LENGTH))
                .add(0.0D, -HALF_VERTICAL_LENGTH, 0.0D);
    }

    public Vec3 endPoint() {
        if(slashOnly())return position().add(meleeDiagonal());
        Vec3 right = horizontalRight();
        return this.position().add(right.scale(HALF_HORIZONTAL_LENGTH))
                .add(0.0D, HALF_VERTICAL_LENGTH, 0.0D);
    }

    public float reveal(float partialTick) {
        float age = this.tickCount + partialTick;
        if(slashOnly())return easeOutCubic(Mth.clamp(age/2,0,1));
        float appear = easeOutCubic(Mth.clamp(age / BIRTH_TICKS, 0.0F, 1.0F));
        float disappearStart = BIRTH_TICKS + HOLD_TICKS;
        float disappear = 1.0F - smoothstep(disappearStart, LIFETIME_TICKS, age);
        return appear * disappear;
    }

    public float open(float partialTick) {
        float age = this.tickCount + partialTick;
        if(slashOnly())return smoothstep(0,1,age)*(1-smoothstep(4,MELEE_LIFETIME,age));
        float appear = smoothstep(0.0F, BIRTH_TICKS, age);
        float disappearStart = BIRTH_TICKS + HOLD_TICKS;
        float disappear = 1.0F - smoothstep(disappearStart, LIFETIME_TICKS, age);
        return appear * disappear;
    }

    public float openingFlash(float partialTick) {
        float age = this.tickCount + partialTick;
        if(slashOnly())return 1-Mth.clamp(age/3,0,1);
        float distance = Math.abs(age - BIRTH_TICKS) / 2.0F;
        float pulse = 1.0F - Mth.clamp(distance, 0.0F, 1.0F);
        return pulse * pulse;
    }

    private Vec3 horizontalRight() {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
    }

    private static float easeOutCubic(float value) {
        float inverse = 1.0F - value;
        return 1.0F - inverse * inverse * inverse;
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SLASH_ONLY,false);entityData.define(ROLL,0F);entityData.define(REVERSE,false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SLASH_ONLY,tag.getBoolean("SlashOnly"));entityData.set(ROLL,tag.getFloat("Roll"));entityData.set(REVERSE,tag.getBoolean("Reverse"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("SlashOnly",slashOnly());tag.putFloat("Roll",getRoll());tag.putBoolean("Reverse",reverse());
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide && this.tickCount >= (slashOnly()?MELEE_LIFETIME:LIFETIME_TICKS)) {
            this.discard();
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
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULLING_PADDING);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
