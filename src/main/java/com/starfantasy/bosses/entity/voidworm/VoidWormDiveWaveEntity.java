package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.mirrorboss.combat.MirrorBossDamageSources;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormDiveWaveEntity extends Entity {
    public static final int DURATION=30, FADE_TICKS=5, FADE_START=DURATION-FADE_TICKS;
    public static final double EXPANSION_DISTANCE=60;
    public static final double START_RADIUS=VoidWormDiveSkill.IMPACT_RADIUS;
    public static final double END_RADIUS=START_RADIUS+EXPANSION_DISTANCE, WIDTH=1, HEIGHT=.2;
    public static final float DAMAGE=30;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormDiveWaveEntity.class,EntityDataSerializers.LONG);
    private static final TicketType<UUID> TICKET=TicketType.create("void_worm_dive_wave",Comparator.<UUID>naturalOrder(),DURATION+10);
    private final Set<UUID> hit=new HashSet<>();
    private VoidWormEntity owner;
    private VoidWormDiveSkill skill;
    private ChunkPos held;
    private float processedAge;
    private boolean announced;
    private boolean released;
    public VoidWormDiveWaveEntity(EntityType<? extends VoidWormDiveWaveEntity> type,Level level) {
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    public VoidWormDiveWaveEntity(ServerLevel level,VoidWormEntity owner,VoidWormDiveSkill skill,Vec3 center) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_DIVE_WAVE.get(),level);
        this.owner=owner;this.skill=skill;setPos(center);entityData.set(START,level.getGameTime());
    }
    @Override protected void defineSynchedData(){entityData.define(START,0L);}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public long startTime(){return entityData.get(START);}
    public int processedAge(){return (int)processedAge;}
    public void releaseFromSkill(){released=true;skill=null;}
    public static double radiusAt(float age){return START_RADIUS+(END_RADIUS-START_RADIUS)*Mth.clamp(age/DURATION,0,1);}
    public static float opacityAt(float age){return Mth.clamp((DURATION-age)/FADE_TICKS,0F,1F);}
    public double radius(float partial){return radiusAt(age(partial));}
    public void activate() {
        if(!(level() instanceof ServerLevel level))return;
        held=new ChunkPos(BlockPos.containing(position()));
        level.getChunkSource().addRegionTicket(TICKET,held,2,getUUID());
        damage(0,0);
        announced=true;StarFantasyBossNetwork.syncDiveWave(this,false);
    }
    public static boolean intersectsBand(Vec3 center,AABB box,double inner,double outer) {
        if(box.maxY<=center.y||box.minY>=center.y+HEIGHT)return false;
        double nx=Mth.clamp(center.x,box.minX,box.maxX)-center.x,nz=Mth.clamp(center.z,box.minZ,box.maxZ)-center.z;
        double fx=Math.max(Math.abs(box.minX-center.x),Math.abs(box.maxX-center.x));
        double fz=Math.max(Math.abs(box.minZ-center.z),Math.abs(box.maxZ-center.z));
        return nx*nx+nz*nz<=outer*outer&&fx*fx+fz*fz>=inner*inner;
    }
    void damage(float from,float to) {
        if(to>=FADE_START||!(level() instanceof ServerLevel level))return;
        double inner=radiusAt(from)-WIDTH/2,outer=radiusAt(to)+WIDTH/2;
        DamageSource base=new DamageSource(damageSources().magic().typeHolder(),this,owner);
        for(var player:List.copyOf(level.players())) {
            if(player.level()!=level||!VoidWormCoreLaserEntity.eligible(player)||hit.contains(player.getUUID())||!intersectsBand(position(),player.getBoundingBox(),inner,outer))continue;
            hit.add(player.getUUID());VoidWormDamage.hurt(player,MirrorBossDamageSources.rear(player,base),DAMAGE,.2F);
        }
    }
    @Override public void tick() {
        super.tick();if(level().isClientSide)return;
        float age=age(0);
        if(owner==null||owner.isRemoved()||!owner.isAlive()||owner.isDying()||owner.isDisengaged()
                ||(!released&&!owner.ownsDive(skill))||age>DURATION){discard();return;}
        if(age>processedAge){
            damage(processedAge,age);processedAge=age;
            if(announced&&age<DURATION)StarFantasyBossNetwork.syncDiveWave(this,false);
        }
        if(age>=DURATION)discard();
    }
    @Override public void remove(RemovalReason reason) {
        if(announced&&!level().isClientSide){StarFantasyBossNetwork.syncDiveWave(this,true);announced=false;}
        if(held!=null&&level() instanceof ServerLevel level){level.getChunkSource().removeRegionTicket(TICKET,held,2,getUUID());held=null;}
        super.remove(reason);
    }
    @Override public boolean isPickable(){return false;}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
