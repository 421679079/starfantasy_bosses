package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import static com.starfantasy.bosses.entity.voidworm.VoidWormFinalExecution.*;

public final class VoidWormExecutionEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> DATA=SynchedEntityData.defineId(VoidWormExecutionEntity.class,EntityDataSerializers.COMPOUND_TAG);
    private VoidWormEntity owner;
    public VoidWormExecutionEntity(EntityType<? extends VoidWormExecutionEntity> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    VoidWormExecutionEntity(ServerLevel level,VoidWormEntity owner,Vec3 mouth,Vec3 direction,Vec3 ground) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_EXECUTION.get(),level);this.owner=owner;
        var data=new CompoundTag();data.putLong("start",level.getGameTime());
        vector(data,"mouth",mouth);vector(data,"direction",direction);vector(data,"ground",ground);entityData.set(DATA,data);
        setPos(center(0));xo=xOld=getX();yo=yOld=getY();zo=zOld=getZ();
    }
    private static void vector(CompoundTag tag,String key,Vec3 v){tag.putDouble(key+"X",v.x);tag.putDouble(key+"Y",v.y);tag.putDouble(key+"Z",v.z);}
    private Vec3 vector(String key){var tag=entityData.get(DATA);return new Vec3(tag.getDouble(key+"X"),tag.getDouble(key+"Y"),tag.getDouble(key+"Z"));}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(DATA).getLong("start")+partial);}
    public float radius(float partial){return sphereRadius(age(partial));}
    public Vec3 ground(){return vector("ground");}
    public Vec3 center(float partial) {
        Vec3 from=vector("mouth").add(vector("direction").scale(8+radius(partial)));
        float age=sphereAge(age(partial));
        if(age<0)return ground();
        double t=Mth.clamp((age-THROW)/FLIGHT,0,1);
        return from.lerp(ground(),t*t);
    }
    @Override protected void defineSynchedData(){entityData.define(DATA,new CompoundTag());}
    @Override public void tick(){
        super.tick();setPos(center(0));setDeltaMovement(Vec3.ZERO);
        if(!level().isClientSide&&(owner==null||owner.isRemoved()||!owner.isAlive()||owner.isDying()
                ||owner.finalCinematicStage()!=2||owner.finalSkill()==null||owner.finalSkill().execution()==null
                ||owner.finalSkill().execution().orb()!=this||age(0)>=STAGE_THREE))discard();
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<1024*1024;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(100);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
