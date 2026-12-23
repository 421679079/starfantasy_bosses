package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.ExostriderSoundMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.network.ScreenEffectMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.bosses.network.ThreeRealmsExplosionMessage;
import com.starfantasy.library.vfx.*;
import com.starfantasy.library.vfx.entity.FinalExplosionEntity;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.*;

public final class ThreeRealmsAttackEntity extends Entity {
    public static final int HIT_TICKS=10, BURST_TICK=52, END_TICK=102;
    public static final int COLOR=13668570;
    private static final EntityDataAccessor<Integer> MODE=SynchedEntityData.defineId(ThreeRealmsAttackEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BIRTH=SynchedEntityData.defineId(ThreeRealmsAttackEntity.class,EntityDataSerializers.LONG);
    private final List<Entity> children=new ArrayList<>();
    private final List<ServerPlayer> recipients=new ArrayList<>();
    private final UUID radialId=UUID.randomUUID(),flashId=UUID.randomUUID();
    private VoidWormEntity boss;
    private ServerPlayer owner;
    private Vec3 origin=Vec3.ZERO,playerOrigin=Vec3.ZERO;
    private boolean launched,hit,flashed,summoned,burst;
    public ThreeRealmsAttackEntity(EntityType<? extends ThreeRealmsAttackEntity> type,Level level){
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    public ThreeRealmsAttackEntity(ServerLevel level,VoidWormEntity boss,ServerPlayer player,Vec3 landing,int mode){
        this(StarFantasyBossEntityRegistry.THREE_REALMS_ATTACK.get(),level);
        this.boss=boss;owner=player;playerOrigin=player.position();
        Vec3 forward=Vec3.directionFromRotation(0,player.getYRot());
        origin=player.getEyePosition().subtract(forward);
        setPos(mode==9?VoidWormPlacement.ground(level,playerOrigin.add(forward.scale(30))):landing);
        setYRot(player.getYRot());yRotO=getYRot();
        entityData.set(MODE,mode);entityData.set(BIRTH,level.getGameTime());
    }
    public int mode(){return entityData.get(MODE);}
    boolean ownedBy(ServerPlayer player){return owner==player;}
    public long birth(){return entityData.get(BIRTH);}
    public double age(float partial){return level().getGameTime()-birth()+partial;}
    public Vec3 burstCenter(){return position().subtract(Vec3.directionFromRotation(0,getYRot()).scale(10));}
    public List<Entity> children(){return List.copyOf(children);}
    private void add(Entity entity){children.add(entity);level().addFreshEntity(entity);}
    public void launch(){
        if(launched||!(level() instanceof ServerLevel level))return;
        launched=true;
        if(mode()==9){
            for(var player:level.players())if(player==owner||player.distanceToSqr(playerOrigin)<=30*30){
                recipients.add(player);
                StarFantasyScreenEffects.timeStop(player,radialId,position().add(0,4,0),birth(),
                        new TimeStopOptions(0,22,0,.3136F,.025F,0,4));
            }
            sound(false);return;
        }
        if(mode()==4)return;
        Vec3 delta=position().subtract(origin),forward=new Vec3(delta.x,0,delta.z).normalize();
        if(forward.lengthSqr()<1e-12)forward=Vec3.directionFromRotation(0,getYRot());
        for(int i=0;i<9;i++){
            List<Vec3> path;
            if(mode()==1){
                double angle=Math.toRadians(10+i*20);
                path=ThreeRealmsArrowEntity.turningTrajectory(origin,position(),
                        new Vec3(forward.z*Math.cos(angle),Math.sin(angle),-forward.x*Math.cos(angle)));
            }else{
                double angle=i*Math.PI*2/9;
                Vec3 radial=new Vec3(Math.cos(angle),0,Math.sin(angle));
                Vec3 start=position().add(radial.scale(mode()==2?6:10)).add(0,mode()==2?20:1,0);
                Vec3 end=mode()==2?position().add(radial):position();
                path=ThreeRealmsArrowEntity.straightTrajectory(start,end,HIT_TICKS);
            }
            add(new ThreeRealmsArrowEntity(level,this,path,COLOR,birth()));
        }
    }
    private void sound(boolean casting){
        Vec3 at=position().add(0,ThreeRealmsExostriderEntity.RENDER_Y_OFFSET,0);
        var message=new ExostriderSoundMessage(level().dimension().location(),casting,at.x,at.y,at.z);
        for(var player:((ServerLevel)level()).players())if(player==owner||player.distanceToSqr(at)<=30*30)
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),message);
    }
    private void nuclear(Vec3 at,int color,float speed){
        int ticks=(int)Math.ceil(FinalExplosionEntity.DEFAULT_LIFETIME_TICKS/speed);
        var visual=new FinalExplosionEntity((ServerLevel)level(),at,color,FinalExplosionEntity.DEFAULT_ALPHA,
                60/FinalExplosionEntity.DEFAULT_SPHERE_SIZE,true,ticks);
        visual.setPlaybackSpeed(speed);add(visual);
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel level))return;
        if(owner==null||boss==null||!owner.isAlive()||owner.isRemoved()||owner.isSpectator()||owner.level()!=level
                ||!level.players().contains(owner)||!ThreeRealmsProtection.protectedPlayer(owner)
                ||!boss.isAlive()||boss.isRemoved()||!boss.isHopeRewardStage()||boss.combatHealthLocked()
                ||boss.isFinalSequence()||boss.phase()==VoidWormEntity.Phase.HOPE_SUPPORT){
            discard();return;
        }
        double age=age(0);
        if(age>=(mode()==9?END_TICK:20)){discard();return;}
        if(mode()!=9){
            if(!hit&&age>=HIT_TICKS){
                hit=true;
                if(mode()!=4)for(var player:level.players())ThreeRealmsExplosionMessage.send(level,player,position());
                level.playSound(null,getX(),getY(),getZ(),mode()==4?StarFantasyBossSoundRegistry.DIMENSIONAL_SLASH_2.get():SoundEvents.GENERIC_EXPLODE,
                        SoundSource.PLAYERS,15F,1F);
            }
            return;
        }
        if(!flashed&&age>=12){
            flashed=true;nuclear(position(),0xFFFFFF,2);
            for(var player:recipients)if(player.level()==level){
                StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                        new ScreenEffectMessage(level.dimension().location(),flashId,StarFantasyScreenEffects.IMPACT,
                                birth()+12,10,1F,ImpactAlgorithm.LUMINANCE));
            }
            StarFantasyVfx.areaImpactShake(owner,position(),256,0,0,10,1F);
        }
        if(!summoned&&age>=22){
            summoned=true;add(new ThreeRealmsExostriderEntity(level,position(),playerOrigin,birth()+22,birth()+72));sound(true);
        }
        if(!burst&&age>=BURST_TICK){
            burst=true;nuclear(burstCenter(),0xFF5A16,1);
            StarFantasyVfx.areaImpactShake(owner,burstCenter(),256,0,20,20,3F);
        }
    }
    @Override public void remove(RemovalReason reason){
        if(!isRemoved()&&!level().isClientSide){
            children.forEach(Entity::discard);
            for(var player:recipients)if(player.level()==level()){
                StarFantasyScreenEffects.clear(player,radialId);StarFantasyScreenEffects.clear(player,flashId);
            }
            children.clear();recipients.clear();
        }
        super.remove(reason);
    }
    @Override public boolean isPickable(){return false;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(mode()==9?100:64);}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<1024*1024;}
    @Override protected void defineSynchedData(){entityData.define(MODE,1);entityData.define(BIRTH,0L);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
