package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.GroundWarningCircleOptions;
import com.starfantasy.library.vfx.particle.GroundWarningTrackingMode;
import com.starfantasy.library.vfx.particle.WarningColor;
import com.starfantasy.mirrorboss.combat.MirrorBossDamageSources;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import java.util.List;

public final class VoidWormCoreLaserEntity extends Entity {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(VoidWormCoreLaserEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(VoidWormCoreLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final List<EntityDataAccessor<Float>> GROUND = java.util.stream.IntStream.range(0, 4)
            .mapToObj(i -> SynchedEntityData.defineId(VoidWormCoreLaserEntity.class, EntityDataSerializers.FLOAT)).toList();
    private VoidWormEntity owner;
    private int combatPhase=1;
    private final VoidWormForceField forceField = new VoidWormForceField(this);
    private boolean warned;
    private boolean laserSoundPlayed;
    private int lastInnerWave = -1;
    private final java.util.ArrayList<VoidWormCoreStrikeEntity> strikes = new java.util.ArrayList<>();
    private final double[] renderedGround = new double[4], previousGround = new double[4];
    private boolean groundInitialized;
    private static final EntityDataAccessor<Float> FIELD_Y = SynchedEntityData.defineId(VoidWormCoreLaserEntity.class, EntityDataSerializers.FLOAT);

    public VoidWormCoreLaserEntity(EntityType<? extends VoidWormCoreLaserEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public VoidWormCoreLaserEntity(ServerLevel level, VoidWormEntity owner, Vec3 core, float yaw) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_CORE_LASER.get(), level);
        this.owner = owner;combatPhase=owner.combatPhase();setPos(core);
        entityData.set(START, level.getGameTime());
        entityData.set(ANGLE, (float)Math.toRadians(yaw));
        entityData.set(FIELD_Y, (float)VoidWormPlacement.ground(level, core).y);
        updateGround(level);
    }
    @Override protected void defineSynchedData() {
        entityData.define(START, 0L); entityData.define(ANGLE, 0F);
        entityData.define(FIELD_Y, 65F);
        for (var field : GROUND) entityData.define(field, 65F);
    }
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START) + partial); }
    public float initialAngle() { return entityData.get(ANGLE); }
    public int combatPhase(){return combatPhase;}
    public Vec3 fieldCenter() { return new Vec3(getX(), entityData.get(FIELD_Y), getZ()); }
    public VoidWormForceField forceField() { return forceField; }
    public Vec3 satellite(int index, float age) { return position().add(VoidWormCoreLaser.offset(index, age, initialAngle())); }
    public double groundY(int index) { return entityData.get(GROUND.get(index)); }
    public Vec3 renderImpact(int index, float age, float partial) {
        Vec3 p = impact(index, age);
        double y = groundInitialized ? net.minecraft.util.Mth.lerp(partial, previousGround[index], renderedGround[index]) : p.y;
        return new Vec3(p.x, y, p.z);
    }
    public Vec3 impact(int index, float age) {
        Vec3 p = position().add(VoidWormCoreLaser.impactOffset(index, age, initialAngle()));
        return new Vec3(p.x, groundY(index), p.z);
    }
    private void updateGround(ServerLevel level) {
        for (int i = 0; i < 4; i++) {
            Vec3 p = position().add(VoidWormCoreLaser.impactOffset(i, age(0), initialAngle()));
            entityData.set(GROUND.get(i), (float)VoidWormPlacement.ground(level, p).y + .035F);
        }
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.starfantasy.bosses.client.voidworm.VoidWormCoreSounds.tick(this));
            for (int i=0;i<4;i++) {
                previousGround[i] = groundInitialized ? renderedGround[i] : groundY(i);
                renderedGround[i] = groundInitialized ? net.minecraft.util.Mth.lerp(.5, renderedGround[i], groundY(i)) : groundY(i);
            }
            groundInitialized = true; return;
        }
        boolean live = owner != null && owner.isAlive() && !owner.isRemoved() && !owner.isDying() && owner.ownsCoreLaser(this);
        if (!live || age(0) >= VoidWormCoreLaser.END_TICKS + VoidWormCoreLaser.INNER_WARNING_TICKS) { discard(); return; }
        if (age(0) >= VoidWormCoreLaser.END_TICKS) forceField.finish();
        if (age(0) >= VoidWormCoreLaser.END_TICKS + VoidWormCoreLaser.FADE_TICKS) return;
        updateGround(server);
        if (!warned) {
            warned = true;
            int remaining = VoidWormCoreLaser.LAUNCH_TICKS - (int)age(0);
            if (remaining > 0) for (int i = 0; i < 4; i++) {
                Vec3 at = impact(i, 0);
                sendWarning(server, this, at.subtract(0, .035, 0), remaining, VoidWormCoreLaser.DAMAGE_RADIUS, WarningColor.PURPLE);
            }
        }
        forceField.tick();
        int interval=VoidWormCoreLaser.innerInterval(combatPhase);
        int wave = (int)age(0) / interval * interval;
        if (wave > lastInnerWave && wave + VoidWormCoreLaser.innerWarningTicks(combatPhase) <= VoidWormCoreLaser.END_TICKS) {
            lastInnerWave = wave;
            strikes.removeIf(Entity::isRemoved);
            for (var player : server.players()) if (insideTargetZone(player)) pointAt(server, player, wave);
            var mobs = new java.util.ArrayList<Mob>(VoidWormCoreLaser.MAX_EXTRA_TARGETS);
            server.getEntities(EntityTypeTest.forClass(Mob.class), new AABB(fieldCenter(),fieldCenter()).inflate(VoidWormCoreLaser.FIELD_RADIUS),
                    this::insideTargetZone, mobs, VoidWormCoreLaser.MAX_EXTRA_TARGETS);
            for (Mob mob : mobs) pointAt(server, mob, wave);
        }
        if (!VoidWormCoreLaser.firing(age(0))) return;
        if(!laserSoundPlayed) {
            laserSoundPlayed=true;
            VoidWormSounds.play(this,com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get());
        }
        DamageSource source = new DamageSource(server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.MAGIC), this, owner);
        Vec3[] footprints = new Vec3[4];
        AABB area = null;
        for (int i = 0; i < 4; i++) {
            footprints[i] = impact(i, age(0));
            AABB sphere = new AABB(footprints[i], footprints[i]).inflate(VoidWormCoreLaser.DAMAGE_RADIUS);
            area = area == null ? sphere : area.minmax(sphere);
        }
        for (Entity victim : server.getEntities(this, area, VoidWormCoreLaserEntity::eligible)) {
            if (!eligible(victim)) continue;
            boolean hit = false;
            for (int i = 0; i < 4 && !hit; i++) hit = VoidWormCoreLaser.hits(footprints[i], victim.position());
            if (!hit) continue;
            VoidWormDamage.hurt(victim,victim instanceof LivingEntity living ? MirrorBossDamageSources.rear(living, source) : source,VoidWormCoreLaser.DAMAGE,.2F);
        }
    }
    private boolean insideTargetZone(LivingEntity target) {
        return eligible(target) && forceField.contains(target.position());
    }
    private void pointAt(ServerLevel server, LivingEntity target, int wave) {
        var strike = new VoidWormCoreStrikeEntity(server, this, owner, VoidWormPlacement.ground(server, target.position()).add(0,.06,0),
                entityData.get(START) + wave,target);
        if (server.addFreshEntity(strike)) strikes.add(strike);
    }
    public static void sendWarning(ServerLevel level, Entity source, Vec3 at, int ticks, double radius, WarningColor color) {
        var options = new GroundWarningCircleOptions(ticks, (float)radius, color, source.getId(), GroundWarningTrackingMode.NONE, 0, 0);
        for (var player : level.players()) if (player.distanceToSqr(at) < 512*512)
            level.sendParticles(player, options, true, at.x, at.y, at.z, 0, 0, 0, 0, 1);
    }
    public static boolean eligible(Entity e) {
        return !e.isRemoved() && e.isAlive() && !(e instanceof VoidWormEntity)
                && !(e instanceof VoidWormFinalCoreEntity)
                && !(e instanceof VoidWormCoreLaserEntity) && !(e instanceof VoidWormRitualEntity)
                && !(e instanceof VoidWormCoreStrikeEntity)
                && !(e instanceof VoidWormBarrageEntity)
                && !(e instanceof VoidWormWhiteHoleEntity) && !(e instanceof VoidWormElectromagneticBlastEntity)
                && !(e instanceof VoidWormEffectEntity) && (!(e instanceof Player p) || !p.isCreative() && !p.isSpectator());
    }
    @Override public AABB getBoundingBoxForCulling() {
        double bottom = getY(); for (int i = 0; i < 4; i++) bottom = Math.min(bottom, groundY(i));
        bottom = Math.min(bottom, fieldCenter().y);
        double extent = Math.max(VoidWormCoreLaser.IMPACT_RADIUS + VoidWormCoreLaser.MAX_EXPANSION + 12, VoidWormCoreLaser.FIELD_RADIUS + 2);
        return new AABB(getX()-extent, bottom-VoidWormCoreLaser.DAMAGE_RADIUS, getZ()-extent, getX()+extent,
                Math.max(getY()+12,fieldCenter().y+VoidWormCoreLaser.FIELD_RADIUS+2), getZ()+extent);
    }
    @Override public void remove(RemovalReason reason) {
        if (isRemoved()) return;
        if(level().isClientSide)net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.starfantasy.bosses.client.voidworm.VoidWormCoreSounds.stop(this));
        if (!level().isClientSide) StarFantasyVfx.clearWarningsForOwner(this);
        for (var strike : strikes) strike.discard(); strikes.clear();
        forceField.clear(); super.remove(reason);
    }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 512*512; }
    @Override public boolean isPickable() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
