package com.starfantasy.bosses.entity;

import com.starfantasy.bosses.combat.polearm.PolearmDamage;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

public final class ThrownThrenodianLance extends Entity {
    public static final int FLIGHT_TICKS = 20;
    public static final int EMBEDDED_TICKS = 30;
    public static final float BEAM_LENGTH = 12F;
    private static final double HIT_MARGIN = .6;
    private static final EntityDataAccessor<Long> EMBEDDED_AT = SynchedEntityData.defineId(
            ThrownThrenodianLance.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ATTACHED_ID = SynchedEntityData.defineId(
            ThrownThrenodianLance.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> ATTACH_OFFSET = SynchedEntityData.defineId(
            ThrownThrenodianLance.class, EntityDataSerializers.VECTOR3);
    private static final TicketType<UUID> FLIGHT_TICKET = TicketType.create(
            "thrown_threnodian_lance", Comparator.<UUID>naturalOrder(), FLIGHT_TICKS + EMBEDDED_TICKS + 1);
    private ServerPlayer caster;
    private double radius, riftDamage;
    private float strikeDamage;
    private long opensAt;
    private LivingEntity attached;
    private Vec3 attachOffset;
    private ChunkPos heldChunk;

    public ThrownThrenodianLance(EntityType<? extends ThrownThrenodianLance> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static boolean launch(ServerPlayer caster, double radius, double riftMultiplier) {
        ServerLevel level = caster.serverLevel();
        var lance = StarFantasyBossEntityRegistry.THROWN_THRENODIAN_LANCE.get().create(level);
        if (lance == null) return false;
        lance.caster = caster;
        lance.radius = radius;
        double attack = caster.getAttributeValue(Attributes.ATTACK_DAMAGE);
        lance.strikeDamage = (float)attack;
        lance.riftDamage = attack * riftMultiplier;
        lance.opensAt = level.getGameTime() + FLIGHT_TICKS;
        lance.setPos(caster.getEyePosition().subtract(0, .1, 0));
        lance.setYRot(caster.getYRot());
        lance.setXRot(caster.getXRot());
        lance.setDeltaMovement(caster.getLookAngle().scale(2.5));
        if (!level.addFreshEntity(lance)) return false;
        lance.trackChunk(level);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1F, 1F);
        return true;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (caster == null || caster.isRemoved() || caster.level() != level) {
            discard();
            return;
        }
        if (embeddedAt() < 0) {
            fly(level);
        } else if (attached != null) {
            if (attached.isAlive() && attached.level() == level) {
                setPos(attached.position().add(attachOffset));
            } else {
                attached = null;
                entityData.set(ATTACHED_ID, -1);
            }
        }
        if (level.getGameTime() >= opensAt) {
            ThrenodianBlackHoleEntity.openAt(caster, position(), getYRot(), radius, riftDamage);
            discard();
        } else {
            trackChunk(level);
        }
    }

    private void fly(ServerLevel level) {
        Vec3 from = position(), velocity = getDeltaMovement();
        var block = level.clip(new ClipContext(from, from.add(velocity), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getLocation();
        Vec3 nearest = end;
        AABB path = new AABB(from, end).inflate(HIT_MARGIN + 1.0E-6);
        double nearestDistance = from.distanceToSqr(end);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, path, e -> PlayerAreaTargeting.canTarget(caster, e))) {
            AABB box = target.getBoundingBox();
            AABB padded = box.inflate(HIT_MARGIN);
            Vec3 contact = padded.contains(from) ? from : padded.clip(from, end).orElse(null);
            if (contact == null || from.distanceToSqr(contact) >= nearestDistance) continue;
            Vec3 surface = new Vec3(Mth.clamp(contact.x, box.minX, box.maxX),
                    Mth.clamp(contact.y, box.minY, box.maxY), Mth.clamp(contact.z, box.minZ, box.maxZ));
            if (level.clip(new ClipContext(from, surface, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() == HitResult.Type.BLOCK) continue;
            nearestDistance = from.distanceToSqr(contact);
            nearest = surface;
            attached = target;
        }
        setPos(nearest);
        setYRot((float)Math.toDegrees(Math.atan2(-velocity.x, velocity.z)));
        setXRot((float)Math.toDegrees(Math.atan2(-velocity.y, velocity.horizontalDistance())));
        boolean embedded = attached != null || block.getType() == HitResult.Type.BLOCK;
        if (embedded) {
            long now = level.getGameTime();
            entityData.set(EMBEDDED_AT, now);
            opensAt = now + EMBEDDED_TICKS;
        }
        if (attached != null) {
            attachOffset = nearest.subtract(attached.position());
            entityData.set(ATTACH_OFFSET, attachOffset.toVector3f());
            entityData.set(ATTACHED_ID, attached.getId());
            if (strikeDamage > 0) PolearmDamage.hurt(attached, damageSources().playerAttack(caster), strikeDamage);
        }
        setDeltaMovement(embedded ? Vec3.ZERO : velocity.scale(isInWater() ? .8 : .99).subtract(0, .05, 0));
    }

    private void trackChunk(ServerLevel level) {
        ChunkPos next = chunkPosition();
        if (next.equals(heldChunk)) return;
        level.getChunkSource().addRegionTicket(FLIGHT_TICKET, next, 2, getUUID());
        if (heldChunk != null) level.getChunkSource().removeRegionTicket(FLIGHT_TICKET, heldChunk, 2, getUUID());
        heldChunk = next;
    }

    @Override public void remove(RemovalReason reason) {
        if (heldChunk != null && level() instanceof ServerLevel level) {
            level.getChunkSource().removeRegionTicket(FLIGHT_TICKET, heldChunk, 2, getUUID());
            heldChunk = null;
        }
        super.remove(reason);
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }
    @Override public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(embeddedAt() < 0 ? 4 : BEAM_LENGTH + 1);
    }
    @Override public boolean isAttackable() { return false; }
    public long embeddedAt() { return entityData.get(EMBEDDED_AT); }

    public Vec3 attachedRenderOffset(float partial) {
        int id = entityData.get(ATTACHED_ID);
        Entity target = id < 0 ? null : level().getEntity(id);
        if (target == null || !target.isAlive()) return Vec3.ZERO;
        Vec3 anchor = target.getPosition(partial).add(new Vec3(entityData.get(ATTACH_OFFSET)));
        return anchor.subtract(Mth.lerp(partial, xOld, getX()), Mth.lerp(partial, yOld, getY()),
                Mth.lerp(partial, zOld, getZ()));
    }

    @Override protected void defineSynchedData() {
        entityData.define(EMBEDDED_AT, -1L);
        entityData.define(ATTACHED_ID, -1);
        entityData.define(ATTACH_OFFSET, new Vector3f());
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
