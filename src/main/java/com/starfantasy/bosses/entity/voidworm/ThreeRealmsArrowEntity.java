package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.library.vfx.StarFantasyStarArrowVisual;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages;

public final class ThreeRealmsArrowEntity extends Entity implements StarFantasyStarArrowVisual, IEntityAdditionalSpawnData {
    public static final int TURN_TICKS = 5, STRAIGHT_TICKS = ThreeRealmsAttackEntity.HIT_TICKS - TURN_TICKS, TRAIL_TICKS = 10;
    public static final double TURN_SPEED = 2;
    private long birth;
    private int color = 0xAADDFF;
    private ThreeRealmsAttackEntity owner;
    private List<Vec3> path = List.of();
    public ThreeRealmsArrowEntity(EntityType<? extends ThreeRealmsArrowEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public ThreeRealmsArrowEntity(PlayMessages.SpawnEntity packet, Level level) { this(StarFantasyBossEntityRegistry.THREE_REALMS_ARROW.get(), level); }
    public ThreeRealmsArrowEntity(ServerLevel level, ThreeRealmsAttackEntity owner, List<Vec3> path, int color, long birth) {
        this(StarFantasyBossEntityRegistry.THREE_REALMS_ARROW.get(), level);
        this.owner = owner; this.path = List.copyOf(path); this.color = color; this.birth = birth;
        setPos(path.get(0)); xo = xOld = getX(); yo = yOld = getY(); zo = zOld = getZ();
    }
    public static Vec3 turn(Vec3 from, Vec3 to, int remaining) {
        from = from.normalize(); to = to.normalize();
        if (to.lengthSqr() < 1e-12) return from;
        if (remaining <= 1 || from.lengthSqr() < 1e-12) return to;
        double dot = Mth.clamp(from.dot(to), -1, 1), angle = Math.acos(dot) / remaining;
        Vec3 tangent = to.subtract(from.scale(dot));
        if (tangent.lengthSqr() < 1e-12) {
            if (dot > 0) return to;
            tangent = from.cross(Math.abs(from.y) < .9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
        }
        return from.scale(Math.cos(angle)).add(tangent.normalize().scale(Math.sin(angle))).normalize();
    }
    public static List<Vec3> turningTrajectory(Vec3 origin, Vec3 landing, Vec3 direction) {
        var points = new ArrayList<Vec3>(); points.add(origin); Vec3 at = origin;
        for (int step = 1; step <= TURN_TICKS; step++) {
            direction = turn(direction, landing.subtract(at), TURN_TICKS - step + 1);
            at = at.add(direction.scale(Math.min(TURN_SPEED, at.distanceTo(landing)))); points.add(at);
        }
        for (int step = 1; step <= STRAIGHT_TICKS; step++) points.add(at.lerp(landing, (double) step / STRAIGHT_TICKS));
        return List.copyOf(points);
    }
    public static List<Vec3> straightTrajectory(Vec3 origin, Vec3 end, int ticks) {
        var points = new ArrayList<Vec3>();
        for (int i = 0; i <= ticks; i++) points.add(origin.lerp(end, (double) i / ticks));
        return List.copyOf(points);
    }
    public int hitTick() { return Math.max(1, path.size() - 1); }
    public double age(float partial) { return Math.max(0, level().getGameTime() - birth + partial); }
    public Vec3 at(double age) {
        if (path.isEmpty()) return position();
        age = Mth.clamp(age, 0, hitTick());
        int i = (int) age;
        return i >= hitTick() ? path.get(hitTick()) : path.get(i).lerp(path.get(i + 1), age - i);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && (owner == null || owner.isRemoved() || age(0) >= hitTick() + TRAIL_TICKS)) { discard(); return; }
        Vec3 next = at(age(0) + (level().isClientSide ? 1 : 0));
        setDeltaMovement(next.subtract(position())); setPos(next);
    }
    @Override public int starFantasyStarArrowColor() { return color; }
    @Override public int starFantasyStarArrowLifetime() { return hitTick() + TRAIL_TICKS; }
    @Override public float starFantasyStarArrowVisualScale() { return 3; }
    @Override public int starFantasyStarArrowTrailCount() { return 24; }
    @Override public Vec3 starFantasyStarArrowTrailPoint(int index) { return starFantasyStarArrowTrailPoint(index, 0); }
    @Override public Vec3 starFantasyStarArrowTrailPoint(int index, float partial) {
        double time=Math.min(hitTick(),age(partial)-1);
        Vec3 head=at(time),point=at(time-index*.35);
        return head.add(point.subtract(head).scale(3));
    }
    @Override public boolean starFantasyStarArrowDepthTested() { return true; }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {}
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 1024 * 1024; }
    @Override public AABB getBoundingBoxForCulling() {
        AABB bounds=getBoundingBox();
        for(int i=0;i<starFantasyStarArrowTrailCount();i++)
            bounds=bounds.minmax(new AABB(starFantasyStarArrowTrailPoint(i,0),starFantasyStarArrowTrailPoint(i,1)));
        return bounds.inflate(12);
    }
    @Override public boolean isPickable() { return false; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeLong(birth); buffer.writeInt(color); buffer.writeVarInt(path.size());
        for (var point : path) { buffer.writeDouble(point.x); buffer.writeDouble(point.y); buffer.writeDouble(point.z); }
    }
    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        birth = buffer.readLong(); color = buffer.readInt(); int count = buffer.readVarInt();
        if (count != ThreeRealmsAttackEntity.HIT_TICKS + 1) throw new IllegalArgumentException("Invalid Daybreak trajectory length");
        var points = new ArrayList<Vec3>();
        for (int i = 0; i < count; i++) points.add(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        path = List.copyOf(points); setPos(at(age(0))); Vec3 previous = at(age(0) - 1);
        xo = xOld = previous.x; yo = yOld = previous.y; zo = zOld = previous.z;
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
