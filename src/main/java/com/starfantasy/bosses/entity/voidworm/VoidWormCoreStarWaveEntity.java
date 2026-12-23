package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.registry.StarFantasyLibraryParticleRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormCoreStarWaveEntity extends Entity {
    public static final int ARROWS=8, VOLLEYS=3, INTERVAL=10, TURN_TICKS=10, HIT_TICK=20, END_TICK=30;
    public static final double RADIUS=3, EXPLOSION_SIZE=6;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormCoreStarWaveEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ROUND=SynchedEntityData.defineId(VoidWormCoreStarWaveEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VOLLEY=SynchedEntityData.defineId(VoidWormCoreStarWaveEntity.class,EntityDataSerializers.INT);
    private final List<VoidWormCoreStarArrowEntity> arrows=new ArrayList<>();
    private VoidWormFinalCoreEntity core;
    private ServerPlayer target;
    private boolean launched,exploded;

    public VoidWormCoreStarWaveEntity(EntityType<? extends VoidWormCoreStarWaveEntity> type,Level level) {
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    VoidWormCoreStarWaveEntity(ServerLevel level,VoidWormFinalCoreEntity core,ServerPlayer target,int round,int volley) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STAR_WAVE.get(),level);
        this.core=core;this.target=target;setPos(core.position());
        entityData.set(START,level.getGameTime()+volley*INTERVAL);entityData.set(ROUND,round);entityData.set(VOLLEY,volley);
    }
    @Override protected void defineSynchedData(){entityData.define(START,0L);entityData.define(ROUND,1);entityData.define(VOLLEY,0);}
    public float age(float partial){return level().getGameTime()-entityData.get(START)+partial;}
    public int round(){return entityData.get(ROUND);}
    public int volley(){return entityData.get(VOLLEY);}
    public boolean launched(){return launched;}
    public boolean exploded(){return exploded;}
    public List<VoidWormCoreStarArrowEntity> arrows(){return Collections.unmodifiableList(arrows);}
    @Override public void tick(){super.tick();advance();}
    void advance() {
        if(!(level() instanceof ServerLevel level))return;
        if(core==null||!core.owns(core.head())||age(0)>=END_TICK){discard();return;}
        if(age(0)<0)return;
        if(!launched) {
            if(target==null||!target.isAlive()||target.isRemoved()||target.level()!=level){discard();return;}
            launched=true;
            setPos(VoidWormPlacement.ground(level,target.position()).add(0,.06,0));
            VoidWormCoreLaserEntity.sendWarning(level,this,position().subtract(0,.06,0),HIT_TICK,RADIUS,WarningColor.RED);
            Vec3 forward=VoidWormRoaming.horizontal(position().subtract(core.position()),core.head().getYRot());
            for(int i=0;i<ARROWS;i++) {
                var arrow=new VoidWormCoreStarArrowEntity(level,this,core.position(),position(),radial(forward,i));
                arrows.add(arrow);level.addFreshEntity(arrow);
            }
        }
        if(!exploded&&age(0)>=HIT_TICK) {exploded=true;explode(level);}
    }
    public static Vec3 radial(Vec3 forward,int index) {
        double angle=index*Math.PI*2/ARROWS;
        return new Vec3(forward.z*Math.cos(angle),Math.sin(angle),-forward.x*Math.cos(angle));
    }
    private void explode(ServerLevel level) {
        for(var player:level.players())level.sendParticles(player,StarFantasyLibraryParticleRegistry.SWORD_EXPLOSION.get(),true,
                getX(),getY(),getZ(),0,EXPLOSION_SIZE,0,0,1);
        level.playSound(null,getX(),getY(),getZ(),SoundEvents.GENERIC_EXPLODE,SoundSource.HOSTILE,1.4F,1F);
        var source=new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION),core,core.head());
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,new AABB(position(),position()).inflate(RADIUS),VoidWormCoreLaserEntity::eligible)) {
            var box=victim.getBoundingBox();Vec3 nearest=new Vec3(Mth.clamp(getX(),box.minX,box.maxX),Mth.clamp(getY(),box.minY,box.maxY),Mth.clamp(getZ(),box.minZ,box.maxZ));
            if(nearest.distanceToSqr(position())<=RADIUS*RADIUS)
                VoidWormDamage.hurt(victim,VoidWormFinalAttackEntity.front(victim,source),40,.2F);
        }
    }
    @Override public void remove(RemovalReason reason) {
        if(!isRemoved()&&!level().isClientSide){for(var arrow:arrows)arrow.discard();StarFantasyVfx.clearWarningsForOwner(this);}
        super.remove(reason);
    }
    @Override public boolean isPickable(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
