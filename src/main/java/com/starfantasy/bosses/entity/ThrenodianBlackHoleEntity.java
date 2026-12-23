package com.starfantasy.bosses.entity;

import com.starfantasy.bosses.combat.polearm.PolearmDamage;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.ThrenodianBlurMessage;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.network.ScreenShakeMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.api.BlackHoleVisual;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

public final class ThrenodianBlackHoleEntity extends Entity implements BlackHoleVisual {
    public static final int IMPACT_TICK = 100;
    public static final int LIFETIME = 134;
    private static final TicketType<UUID> ANCHOR_TICKET = TicketType.create(
            "threnodian_black_hole", Comparator.<UUID>naturalOrder(), LIFETIME + 1);
    private static final int TICKET_RADIUS = 2;
    private static final double VIEWER_RADIUS = 40;
    private static final double GROUND_CLEARANCE = 5;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(
            ThrenodianBlackHoleEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(
            ThrenodianBlackHoleEntity.class, EntityDataSerializers.FLOAT);

    private ServerPlayer caster;
    private float magicDamage;
    private boolean exploded;
    private ChunkPos heldChunk;

    public ThrenodianBlackHoleEntity(EntityType<? extends ThrenodianBlackHoleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void openAt(ServerPlayer caster, Vec3 anchor, float yaw, double pullRadius, double magicDamage) {
        ServerLevel level = caster.serverLevel();
        ThrenodianBlackHoleEntity hole = StarFantasyBossEntityRegistry.THRENODIAN_BLACK_HOLE.get().create(level);
        if (hole == null) return;
        hole.setPos(raiseAboveGround(level, anchor));
        hole.setYRot(yaw);
        hole.caster = caster;
        hole.magicDamage = (float)magicDamage;
        hole.entityData.set(RADIUS, (float)pullRadius);
        long now = level.getGameTime();
        hole.entityData.set(START, now);
        if (!level.addFreshEntity(hole)) return;
        level.playSound(null, hole.getX(), hole.getY(), hole.getZ(), SoundEvents.END_PORTAL_SPAWN,
                SoundSource.PLAYERS, 3F, 1F);
        hole.heldChunk = hole.chunkPosition();
        level.getChunkSource().addRegionTicket(ANCHOR_TICKET, hole.heldChunk, TICKET_RADIUS, hole.getUUID());
        if (hasClient(caster)) {
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> caster),
                    new ThrenodianBlurMessage(level.dimension().location(), now + IMPACT_TICK));
        }
    }

    private static Vec3 raiseAboveGround(ServerLevel level, Vec3 hit) {
        double epsilon = 1.0E-6;
        int x = Mth.floor(hit.x), z = Mth.floor(hit.z);
        double localX = hit.x - x, localZ = hit.z - z;
        double top = Double.NEGATIVE_INFINITY;
        int bottomY = Math.max(level.getMinBuildHeight(), Mth.floor(hit.y - GROUND_CLEARANCE) - 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Math.min(Mth.floor(hit.y), level.getMaxBuildHeight() - 1); y >= bottomY; y--) {
            pos.set(x, y, z);
            for (AABB box : level.getBlockState(pos).getCollisionShape(level, pos).toAabbs()) {
                if (localX < box.minX || localX > box.maxX || localZ < box.minZ || localZ > box.maxZ) continue;
                double surface = y + box.maxY;
                if (surface <= hit.y + epsilon && surface >= hit.y - GROUND_CLEARANCE - epsilon)
                    top = Math.max(top, surface);
            }
        }
        return Double.isFinite(top) ? new Vec3(hit.x, Math.max(hit.y, top + GROUND_CLEARANCE), hit.z) : hit;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(START, -1L);
        entityData.define(RADIUS, 20F);
    }

    @Override
    public float age(float partialTick) {
        long start = entityData.get(START);
        return start < 0 ? 0 : Math.max(0, level().getGameTime() - start + partialTick);
    }

    public float pullRadius() {
        return entityData.get(RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        float age = age(0);
        if (age >= LIFETIME) {
            discard();
        } else if (age >= IMPACT_TICK) {
            if (!exploded) {
                exploded = true;
                explode(level);
            }
        } else if (caster != null) {
            ServerPlayer owner = caster.isRemoved() ? currentCaster(level) : caster;
            if (owner != null) for (LivingEntity target : targets(level, owner, pullRadius())) attract(target);
        }
    }

    private ServerPlayer currentCaster(ServerLevel level) {
        if (caster == null) return null;
        ServerPlayer online = level.getServer().getPlayerList().getPlayer(caster.getUUID());
        if (online != null) return online;
        return caster.isRemoved() ? null : caster;
    }

    private List<LivingEntity> targets(ServerLevel level, ServerPlayer owner, double radius) {
        Vec3 center = position();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 1.0E-6),
                target -> PlayerAreaTargeting.canTarget(owner, target)
                        && target.getBoundingBox().distanceToSqr(center) <= radius * radius);
    }

    private void attract(LivingEntity target) {
        if (!PlayerAreaTargeting.canBePulled(target)) return;
        double susceptibility = 1 - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        Vec3 inward = position().subtract(target.getBoundingBox().getCenter());
        double distance = inward.length();
        Vec3 desired = inward.scale(susceptibility * Math.min(.50, .95 / Math.max(.001, distance)));
        target.setDeltaMovement(target.getDeltaMovement().lerp(desired, .40 * susceptibility));
        target.hurtMarked = true;
        target.hasImpulse = true;
    }

    private void explode(ServerLevel level) {
        level.playSound(null, getX(), getY(), getZ(), StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(),
                SoundSource.PLAYERS, 5F, 1F);
        ServerPlayer owner = currentCaster(level);
        if (owner != null && magicDamage > 0) {
            var source = damageSources().indirectMagic(this, owner);
            for (LivingEntity target : targets(level, owner, pullRadius() * .5)) PolearmDamage.hurt(target, source, magicDamage);
        }
        for (ServerPlayer player : level.players()) {
            double x = player.getX() - getX(), z = player.getZ() - getZ();
            if ((owner == null || !player.getUUID().equals(owner.getUUID()))
                    && x*x + z*z <= VIEWER_RADIUS*VIEWER_RADIUS) impactScreen(player);
        }
        if (owner != null) impactScreen(owner);
    }

    private static boolean hasClient(ServerPlayer player) {
        return !(player instanceof FakePlayer) && player.connection != null;
    }

    private void impactScreen(ServerPlayer player) {
        if (!hasClient(player)) return;
        StarFantasyScreenEffects.impact(player, getUUID());
        StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new ScreenShakeMessage(0, 20, 20, 3F));
    }

    @Override public AABB getBoundingBoxForCulling() { return blackHoleCullingBounds(position()); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return blackHoleInRenderRange(distance); }
    @Override public int blackHoleImpactTick() { return IMPACT_TICK; }
    @Override public Scales blackHoleScales() { return new Scales(pullRadius() / 20F, 1F, 1F, 1F); }

    @Override public boolean isAttackable() { return false; }
    @Override
    public void remove(RemovalReason reason) {
        if (heldChunk != null && level() instanceof ServerLevel level) {
            level.getChunkSource().removeRegionTicket(ANCHOR_TICKET, heldChunk, TICKET_RADIUS, getUUID());
            heldChunk = null;
        }
        super.remove(reason);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
