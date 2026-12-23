package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import static com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleSkill.*;

public final class VoidWormWhiteHoleEntity extends Entity {
    private static final int[] RING_START_SLOTS={12,13,26,27,10,21,4,25,20,1,14,9,22,15,8,29};
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormWhiteHoleEntity.class,EntityDataSerializers.LONG);
    private VoidWormEntity owner;
    private final ArrayList<VoidWormBarrageEntity> shots=new ArrayList<>();
    private int lastRound=-1;
    private boolean ripplePlayed, completed;
    public VoidWormWhiteHoleEntity(EntityType<? extends VoidWormWhiteHoleEntity> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    public VoidWormWhiteHoleEntity(ServerLevel level,VoidWormEntity head,Vec3 anchor){
        this(StarFantasyBossEntityRegistry.VOID_WORM_WHITE_HOLE.get(),level);owner=head;setPos(anchor);entityData.set(START,level.getGameTime());
    }
    @Override protected void defineSynchedData(){entityData.define(START,0L);}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public long recallTime(){return entityData.get(START)+RECALL_START;}
    public static float growth(float age){return Mth.clamp(age/GROW_TICKS,0,1)*(1-Mth.clamp((age-CLOSE_START)/CLOSE_TICKS,0,1));}
    public float radius(float partial){return (float)HOLE_RADIUS*growth(age(partial));}
    public static float heartRatio(float age){
        float time=Math.max(0,age);
        float accelerated=Mth.clamp(time-FIRE_START,0,FIRE_TICKS)+Mth.clamp(time-RECALL_START,0,RECALL_TICKS);
        return .7F+.2F*(float)Math.sin((time+accelerated)*Math.PI*2/20);
    }
    public boolean active(){return !isRemoved()&&owner!=null&&!owner.isRemoved()&&owner.isAlive()&&!owner.isDying()&&owner.ownsWhiteHole(this);}
    public boolean owns(VoidWormEntity head){return owner==head&&active();}
    public static Vec3 shotDirection(int round,int index){
        double plane=index*Math.PI/SHOTS_PER_ROUND;
        double angle=Math.toRadians((RING_START_SLOTS[index]+round*((index&1)==0?-1:1))*ANGLE_STEP);
        return new Vec3(Math.cos(plane)*Math.cos(angle),Math.sin(angle),Math.sin(plane)*Math.cos(angle));
    }
    @Override public void tick(){
        super.tick();if(level().isClientSide)return;
        if(!active()){discard();return;}
        if(age(0)>=END_TICKS){finish();return;}
        shots.removeIf(Entity::isRemoved);
        int age=(int)age(0);
        if(!ripplePlayed&&age>=RIPPLE_START&&age<RIPPLE_START+RIPPLE_TICKS){
            ripplePlayed=true;VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),RIPPLE_SOUND_VOLUME);
        }
        if(age>=CLOSE_START)return;
        if(age>FIRE_START&&age<=FIRE_START+FIRE_TICKS&&(age-FIRE_START)%SHOT_INTERVAL==0){
            int round=(age-FIRE_START)/SHOT_INTERVAL-1;
            if(round<=lastRound)return;lastRound=round;
            if((round&1)==1)VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_SHOT.get(),SOUND_VOLUME);
            for(int i=0;i<SHOTS_PER_ROUND;i++){
                var shot=new VoidWormBarrageEntity((ServerLevel)level(),this,owner,shotDirection(round,i));
                if(level().addFreshEntity(shot))shots.add(shot);
            }
        }
    }
    public void finish(){
        if(!completed&&active()&&level() instanceof ServerLevel server){
            completed=true;
            var blast=new VoidWormElectromagneticBlastEntity(server,owner,position());
            if(server.addFreshEntity(blast))blast.announce();
        }
        discard();
    }
    private void clearShots(){for(var shot:shots)if(!shot.isRemoved())shot.discard();shots.clear();}
    @Override public void remove(RemovalReason reason){if(isRemoved())return;super.remove(reason);if(!level().isClientSide)clearShots();}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(HOLE_RADIUS*1.1);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
