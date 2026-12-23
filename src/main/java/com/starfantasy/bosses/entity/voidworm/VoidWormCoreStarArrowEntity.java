package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.vfx.StarFantasyStarArrowVisual;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import static com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarWaveEntity.*;

public final class VoidWormCoreStarArrowEntity extends Entity implements StarFantasyStarArrowVisual,IEntityAdditionalSpawnData {
    public static final double TURN_SPEED=1;
    private long start;
    private VoidWormCoreStarWaveEntity owner;
    private List<Vec3> path=List.of();
    private Vec3 landing=Vec3.ZERO;
    public VoidWormCoreStarArrowEntity(EntityType<? extends VoidWormCoreStarArrowEntity> type,Level level) {
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    VoidWormCoreStarArrowEntity(ServerLevel level,VoidWormCoreStarWaveEntity owner,Vec3 origin,Vec3 landing,Vec3 direction) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STAR_ARROW.get(),level);
        this.owner=owner;this.start=level.getGameTime();this.landing=landing;path=trajectory(origin,landing,direction);
        setPos(origin);xo=xOld=getX();yo=yOld=getY();zo=zOld=getZ();
    }
    public static Vec3 turn(Vec3 from,Vec3 to,int remaining) {
        from=from.normalize();to=to.normalize();
        if(to.lengthSqr()<1e-12)return from;
        if(remaining<=1||from.lengthSqr()<1e-12)return to;
        double dot=Mth.clamp(from.dot(to),-1,1),angle=Math.acos(dot)/remaining;
        Vec3 tangent=to.subtract(from.scale(dot));
        if(tangent.lengthSqr()<1e-12) {
            if(dot>0)return to;
            tangent=from.cross(Math.abs(from.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0));
        }
        return from.scale(Math.cos(angle)).add(tangent.normalize().scale(Math.sin(angle))).normalize();
    }
    public static List<Vec3> trajectory(Vec3 origin,Vec3 landing,Vec3 direction) {
        var points=new ArrayList<Vec3>();points.add(origin);Vec3 at=origin;
        for(int step=1;step<=TURN_TICKS;step++) {
            direction=turn(direction,landing.subtract(at),TURN_TICKS-step+1);
            at=at.add(direction.scale(Math.min(TURN_SPEED,at.distanceTo(landing))));points.add(at);
        }
        return List.copyOf(points);
    }
    public double age(float partial){return Math.max(0,level().getGameTime()-start+partial);}
    public Vec3 landing(){return landing;}
    public Vec3 at(double age) {
        if(path.isEmpty())return position();
        age=Mth.clamp(age,0,HIT_TICK);
        if(age>=TURN_TICKS)return path.get(TURN_TICKS).lerp(landing,(age-TURN_TICKS)/(HIT_TICK-TURN_TICKS));
        int index=(int)age;return path.get(index).lerp(path.get(index+1),age-index);
    }
    @Override public void tick() {
        super.tick();
        if(!level().isClientSide&&(owner==null||owner.isRemoved()||age(0)>=END_TICK)){discard();return;}
        Vec3 next=at(age(0)+(level().isClientSide?1:0));setDeltaMovement(next.subtract(position()));setPos(next);
    }
    @Override public int starFantasyStarArrowColor(){return 0xAADDFF;}
    @Override public int starFantasyStarArrowLifetime(){return END_TICK;}
    @Override public float starFantasyStarArrowVisualScale(){return 1;}
    @Override public int starFantasyStarArrowTrailCount(){return 24;}
    @Override public Vec3 starFantasyStarArrowTrailPoint(int index){return starFantasyStarArrowTrailPoint(index,0);}
    @Override public Vec3 starFantasyStarArrowTrailPoint(int index,float partial){return at(Math.min(HIT_TICK,age(partial)-1)-index*.35);}
    @Override public boolean starFantasyStarArrowDepthTested(){return true;}
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport){}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().minmax(new AABB(at(age(0)-9),position())).inflate(3);}
    @Override public boolean isPickable(){return false;}
    @Override protected void defineSynchedData(){}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeLong(start);write(buffer,landing);for(var p:path)write(buffer,p);
    }
    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        start=buffer.readLong();landing=read(buffer);var points=new ArrayList<Vec3>();
        for(int i=0;i<=TURN_TICKS;i++)points.add(read(buffer));path=List.copyOf(points);
        setPos(at(age(0)));Vec3 previous=at(age(0)-1);xo=xOld=previous.x;yo=yOld=previous.y;zo=zOld=previous.z;
    }
    private static void write(FriendlyByteBuf b,Vec3 p){b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);}
    private static Vec3 read(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
