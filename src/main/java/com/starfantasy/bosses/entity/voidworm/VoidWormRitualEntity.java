package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.bosses.outworld.OutWorlds;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormRitualEntity extends Entity {
    private static final int PORTAL_AT = VoidWormTuning.ITEM_RISE_TICKS + VoidWormTuning.ALEPH_TICKS;
    private static final int HEAD_AT = PORTAL_AT + VoidWormTuning.PORTAL_GROW_TICKS + VoidWormTuning.PORTAL_HOLD_TICKS;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(VoidWormRitualEntity.class, EntityDataSerializers.LONG);
    private final VoidWormChunks chunks = new VoidWormChunks();
    private Vec3 origin = Vec3.ZERO, forward = new Vec3(0, 0, 1), itemEnd = Vec3.ZERO;
    private Vec3 summonGround;
    private UUID playerId;
    private VoidWormEffectEntity aleph, portal;
    private VoidWormEntity head;
    private boolean skyAcquired;
    private int age;
    private boolean configured;
    private Vec3 lerpPosition = Vec3.ZERO;
    private int lerpSteps;

    public VoidWormRitualEntity(EntityType<? extends VoidWormRitualEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public void initialize(ServerPlayer player, Vec3 origin, Vec3 forward) {
        playerId = player.getUUID(); this.origin = origin; this.forward = forward.normalize();
        summonGround = VoidWormPlacement.ground((ServerLevel)level(), origin);
        itemEnd = origin.add(forward.scale(10)).add(0, 10, 0);
        setPos(origin.add(0, 1, 0));
        entityData.set(START, level().getGameTime()); configured = true;
    }
    public int age() { return (int)Math.max(0, level().getGameTime() - entityData.get(START)); }
    public Vec3 summonGround() { return summonGround != null ? summonGround : VoidWormPlacement.ground((ServerLevel)level(), position()); }
    boolean restore(VoidWormEntity head, Vec3 portalPosition) {
        this.head = head;
        configured = true;
        age = HEAD_AT + 1;
        entityData.set(START, level().getGameTime() - age);
        setPos(portalPosition);
        if (!head.isDying()) {
            if (!openReturnPortal(portalPosition)) return false;
            portal.fullyOpen();
        }
        VoidWormSkyLease.acquire((ServerLevel)level(), head.finalCinematicStage()==4);
        skyAcquired = true;
        return true;
    }
    @Override public void onAddedToWorld() { super.onAddedToWorld(); VoidWormSummoning.reserve(this); }
    @Override protected void defineSynchedData() { entityData.define(START, 0L); }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                setPos(position().lerp(lerpPosition, 1.0 / lerpSteps));
                --lerpSteps;
            }
            return;
        }
        ServerLevel server = (ServerLevel)level();
        if (!configured || !OutWorlds.isOutWorld(server)) { discard(); return; }
        ServerPlayer player = playerId == null ? null : server.getServer().getPlayerList().getPlayer(playerId);
        age++;
        if (skyAcquired && age % VoidWormTuning.SKY_REFRESH_TICKS == 0) VoidWormSkyLease.maintain(server);
        if (age <= VoidWormTuning.ITEM_RISE_TICKS) {
            double t = age / (double)VoidWormTuning.ITEM_RISE_TICKS;
            t = t * t * (3 - 2 * t);
            setPos(origin.add(0, 1, 0).lerp(itemEnd, t));
        }
        if (age == VoidWormTuning.ITEM_RISE_TICKS) {
            server.playSound(null, itemEnd.x, itemEnd.y, itemEnd.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 1.0F);
            Vec3 location = VoidWormPlacement.aboveGround(server, itemEnd);
            Vec3 lookAt = player != null && player.isAlive() && player.level() == server ? player.getEyePosition() : origin.add(0, 1.62, 0);
            forward = lookAt.subtract(location).normalize();
            aleph = StarFantasyBossEntityRegistry.ALEPH1.get().create(server);
            if (aleph == null) { discard(); return; }
            aleph.initialize(this, location, forward);
            if (!server.addFreshEntity(aleph)) { discard(); return; }
            VoidWormSkyLease.acquire(server);
            skyAcquired = true;
        }
        if (age == PORTAL_AT) {
            portal = StarFantasyBossEntityRegistry.VOID_WORMHOLE.get().create(server);
            if (portal == null || aleph == null) { discard(); return; }
            portal.initialize(this, aleph.position().add(forward.scale(10)), forward);
            if (!server.addFreshEntity(portal)) { discard(); return; }
            VoidWormSounds.play(portal, StarFantasyBossSoundRegistry.BURST_START.get());
        }
        if (age == HEAD_AT) {
            head = StarFantasyBossEntityRegistry.VOID_WORM.get().create(server);
            if (head == null || portal == null || portal.isRemoved()) { discard(); return; }
            head.setPos(portal.position());
            head.initialize(this, playerId, forward);
            if (!server.addFreshEntity(head)) { discard(); return; }
        }
        if (head != null) {
            if (head.isRemoved()) { discard(); return; }
            if (!head.isDisengaged() && !head.isWormholeSkill() && !head.isWormholeChargeSkill() && portal != null && !portal.isRemoved()
                    && head.tailClearedPortal(portal.position(), portal.fullRadius()))
                portal.startClosing();
        }
        if (age % 5 == 0) {
            var positions = new HashSet<ChunkPos>();
            positions.add(chunkPosition());
            if (aleph != null && !aleph.isRemoved()) positions.add(aleph.chunkPosition());
            if (portal != null && !portal.isRemoved()) positions.add(portal.chunkPosition());
            chunks.update(server, getUUID(), positions);
        }
    }
    public boolean openReturnPortal(Vec3 position) {
        return openReturnPortal(position, VoidWormTuning.PORTAL_RADIUS, VoidWormTuning.PORTAL_GROW_TICKS, true);
    }
    boolean openReturnPortal(Vec3 position, float radius, int growTicks, boolean lens) {
        if (portal != null && !portal.isRemoved()) portal.discard();
        portal = StarFantasyBossEntityRegistry.VOID_WORMHOLE.get().create(level());
        if (portal == null) return false;
        portal.initialize(this, position, new Vec3(0, 1, 0));
        portal.setPortalRadius(radius);
        portal.setPortalGrowthTicks(growTicks);
        portal.setLensEnabled(lens);
        return level().addFreshEntity(portal);
    }
    void holdDormantPortal() {
        if (portal == null || portal.isRemoved()) return;
        setPos(portal.position());
        chunks.dormant((ServerLevel)level(),getUUID(),chunkPosition());
    }
    boolean relocateDormantPortal(Vec3 position) {
        if (portal == null || portal.isRemoved()) return false;
        portal.setPos(position);
        portal.fullyOpen();
        holdDormantPortal();
        return true;
    }
    public VoidWormEffectEntity portal() { return portal; }
    void adoptChargePortal(VoidWormEffectEntity next) {
        if(portal!=null&&portal!=next&&!portal.isRemoved())portal.startClosing();
        portal=next;
    }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        setYRot(yaw); setXRot(pitch);
        lerpPosition = new Vec3(x, y, z);
        if (!level().isClientSide || teleport || position().distanceToSqr(lerpPosition) > 64 * 64) {
            setPos(lerpPosition); xo = x; yo = y; zo = z; lerpSteps = 0;
        } else {
            lerpSteps = Math.max(1, Math.min(3, steps));
        }
    }
    VoidWormEntity head() { return head; }
    @Override public void remove(RemovalReason reason) {
        if (isRemoved()) return;
        super.remove(reason);
        VoidWormSummoning.release(this);
        if (level() instanceof ServerLevel server) {
            if (aleph != null && !aleph.isRemoved()) aleph.discard();
            if (portal != null && !portal.isRemoved()) portal.discard();
            if (reason.shouldDestroy() && head != null && !head.isRemoved()) head.discard();
            chunks.clear(server, getUUID());
            if (skyAcquired && reason.shouldDestroy()&&!VoidWormSupportSessions.active(server)) VoidWormSkyLease.release(server);
        }
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 512 * 512; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
