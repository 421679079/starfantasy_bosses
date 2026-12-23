package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.combat.*;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormFinalCoreEntity extends LivingEntity implements CombatHealthEntity,IEntityAdditionalSpawnData,Enemy {
    public static final int GROW_TICKS=10, WARNING_TICKS=20, SHOT_INTERVAL=2, SHOT_COUNT=20, SHOT_LIFETIME=60;
    public static final double SHOT_SPEED=2, WARNING_RADIUS=8;
    public static final int ATTACK_TICKS=WARNING_TICKS+(SHOT_COUNT-1)*SHOT_INTERVAL+1;
    public static final int CROSS_ROUNDS=3, CROSS_ROUND_TICKS=30, CROSS_RING_TICK=20, RING_COUNT=8;
    public static final int CROSS_ATTACK_TICKS=WARNING_TICKS+CROSS_ROUNDS*CROSS_ROUND_TICKS;
    public static final double RING_RADIUS=4;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> OWNER=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> PAUSE_START=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> PAUSED_TICKS=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> WARNING_RIPPLE=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> CINEMATIC=SynchedEntityData.defineId(VoidWormFinalCoreEntity.class,EntityDataSerializers.COMPOUND_TAG);
    private final CombatHealthProtection protection=new CombatHealthProtection();
    private final List<VoidWormBarrageEntity> shots=new ArrayList<>();
    private final List<VoidWormCoreStarWaveEntity> starWaves=new ArrayList<>();
    private VoidWormCorePatrol patrol;
    private VoidWormEntity owner;
    private boolean announced;
    private int shotsFired;
    private int pauseCast=-1;

    public VoidWormFinalCoreEntity(EntityType<? extends VoidWormFinalCoreEntity> type,Level level) {
        super(type,level);noPhysics=true;setNoGravity(true);protection.enable();
    }
    public VoidWormFinalCoreEntity(ServerLevel level,VoidWormEntity owner,Vec3 original,ServerPlayer target) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_FINAL_CORE.get(),level);
        this.owner=owner;entityData.set(OWNER,owner.getId());entityData.set(START,level.getGameTime());
        Vec3 heading=VoidWormRoaming.horizontal(target.position().subtract(original),owner.getYRot());
        patrol=new VoidWormCorePatrol(VoidWormPlacement.ground(level,original.add(heading.scale(50))),heading);
        setPos(patrol.position(0));xo=xOld=getX();yo=yOld=getY();zo=zOld=getZ();syncHealth();
    }
    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    @Override
    public void canUpdate(boolean value) {
        super.canUpdate(value || BossControl.protects(this));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.KNOCKBACK_RESISTANCE,1);
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(START,0L);entityData.define(OWNER,-1);
        entityData.define(PAUSE_START,-1L);entityData.define(PAUSED_TICKS,0L);
        entityData.define(WARNING_RIPPLE,new CompoundTag());
        entityData.define(CINEMATIC,new CompoundTag());
    }
    public VoidWormEntity head(){return level().getEntity(entityData.get(OWNER)) instanceof VoidWormEntity worm?worm:owner;}
    public VoidWormCorePatrol patrol(){return patrol;}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public float visualScale(float partial){
        int mode=cinematicMode();
        if(mode==3)return Mth.lerp(returnProgress(partial),1,(float)(VoidWormCoreLayout.RADIUS/VoidWormCorePatrol.RADIUS));
        return mode==0?Mth.clamp(age(partial)/GROW_TICKS,0,1):VoidWormCoreRewind.explosionScale(explosionAge(partial));
    }
    public float visualAlpha(float partial){return cinematicMode()==1||cinematicMode()==2?VoidWormCoreRewind.explosionAlpha(explosionAge(partial)):1;}
    public int cinematicMode(){return entityData.get(CINEMATIC).getInt("mode");}
    public float cinematicAge(float partial){return Math.max(0,level().getGameTime()-entityData.get(CINEMATIC).getLong("start")+partial);}
    public float explosionAge(float partial){return cinematicMode()==2?Math.max(0,VoidWormCoreRewind.REWIND_TICKS-cinematicAge(partial)):cinematicMode()==1?cinematicAge(partial):-1;}
    public boolean ready(){return cinematicMode()==0&&age(0)>=GROW_TICKS;}
    private float returnProgress(float partial) {
        var tag=entityData.get(CINEMATIC);var from=new Vec3(tag.getDouble("x"),tag.getDouble("y"),tag.getDouble("z"));
        var travel=new Vec3(tag.getDouble("toX"),tag.getDouble("toY"),tag.getDouble("toZ")).subtract(from);
        if(level().isClientSide&&travel.lengthSqr()>1e-8) {
            var rendered=new Vec3(Mth.lerp(partial,xOld,getX()),Mth.lerp(partial,yOld,getY()),Mth.lerp(partial,zOld,getZ()));
            return (float)Mth.clamp(rendered.subtract(from).dot(travel)/travel.lengthSqr(),0,1);
        }
        float t=Mth.clamp(cinematicAge(partial)/VoidWormCoreRewind.RETURN_TICKS,0,1);
        return t*t*(3-2*t);
    }
    private Vec3 cinematicPosition(float partial) {
        var tag=entityData.get(CINEMATIC);var from=new Vec3(tag.getDouble("x"),tag.getDouble("y"),tag.getDouble("z"));
        if(cinematicMode()!=3)return from;
        var to=new Vec3(tag.getDouble("toX"),tag.getDouble("toY"),tag.getDouble("toZ"));
        double t=Mth.clamp(cinematicAge(partial)/VoidWormCoreRewind.RETURN_TICKS,0,1);return from.lerp(to,t*t*(3-2*t));
    }
    private void cinematic(int mode,Vec3 at,Vec3 destination,int elapsed) {
        var tag=new CompoundTag();tag.putInt("mode",mode);tag.putLong("start",level().getGameTime()-elapsed);
        tag.putDouble("x",at.x);tag.putDouble("y",at.y);tag.putDouble("z",at.z);
        tag.putDouble("toX",destination.x);tag.putDouble("toY",destination.y);tag.putDouble("toZ",destination.z);
        entityData.set(CINEMATIC,tag);setPos(at);setDeltaMovement(Vec3.ZERO);
    }
    void breakApart(Vec3 at,boolean replay) {
        clearAttacks();cinematic(1,at,at,replay?VoidWormCoreRewind.REWIND_TICKS:0);syncHealth();
        if(!replay)VoidWormSounds.playAt(this,StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(),5F);
    }
    void beginRewind(Vec3 at){cinematic(2,at,at,0);}
    void returnTo(Vec3 destination){cinematic(3,position(),destination,0);}
    public int shotsFired(){return shotsFired;}
    public boolean patrolPaused(){return entityData.get(PAUSE_START)>=0;}
    public float warningRippleAge(float partial) {
        var tag=entityData.get(WARNING_RIPPLE);return tag.contains("start")?Math.max(0,level().getGameTime()-tag.getLong("start")+partial):-1;
    }
    public Vec3 warningRipplePosition(){var tag=entityData.get(WARNING_RIPPLE);return new Vec3(tag.getDouble("x"),tag.getDouble("y"),tag.getDouble("z"));}
    private double patrolAge(float partial) {
        double now=patrolPaused()?entityData.get(PAUSE_START):level().getGameTime()+partial;
        return Math.max(0,now-entityData.get(START)-GROW_TICKS-entityData.get(PAUSED_TICKS));
    }
    public boolean owns(VoidWormEntity worm) {
        return worm!=null&&!isRemoved()&&head()==worm&&worm.isAlive()&&!worm.isDying()&&worm.phase()==VoidWormEntity.Phase.FINAL_IDLE
                &&worm.finalSkill()!=null&&worm.finalSkill().coreEntity()==this;
    }
    @Override public void tick() {
        super.tick();if(patrol==null)return;
        Vec3 next=cinematicMode()==0?patrol.position(patrolAge(0)):cinematicPosition(0);setDeltaMovement(next.subtract(position()));setPos(next);
        if(level().isClientSide)return;
        if(!owns(head())){cancel();return;}
        protection.tick();syncHealth();shots.removeIf(Entity::isRemoved);starWaves.removeIf(Entity::isRemoved);
        if(!ready())return;
        if(!announced){announce(true);announced=true;}
        else if(age(0)<GROW_TICKS+60&&(int)age(0)%20==0)announce(false);
        for(var player:level().getEntitiesOfClass(Player.class,getBoundingBox(),p->p.isAlive()&&!p.isSpectator())) {
            Vec3 away=player.position().subtract(position()).multiply(1,0,1);
            if(away.lengthSqr()<1e-8)away=patrol.forward();
            away=away.normalize().scale(.35);
            player.setDeltaMovement(player.getDeltaMovement().add(away));player.hasImpulse=true;player.hurtMarked=true;
        }
    }
    private void announce(boolean chat) {
        Component message=Component.translatableWithFallback("message.starfantasy_bosses.void_worm.final_core","攻击虚质核心可对BOSS造成伤害！")
                .withStyle(net.minecraft.ChatFormatting.GREEN);
        for(var player:((ServerLevel)level()).players())if(player.distanceToSqr(this)<333*333) {
            if(chat)player.sendSystemMessage(message);player.displayClientMessage(message,true);
        }
    }
    void warning(VoidWormFinalAttackEntity cast){
        if(!patrolPaused())entityData.set(PAUSE_START,level().getGameTime());
        pauseCast=cast.getId();setPos(patrol.position(patrolAge(0)));setDeltaMovement(Vec3.ZERO);
        var ripple=new CompoundTag();ripple.putLong("start",level().getGameTime());
        ripple.putDouble("x",getX());ripple.putDouble("y",getY());ripple.putDouble("z",getZ());entityData.set(WARNING_RIPPLE,ripple);
        StarFantasyVfx.redWarningRing(this,WARNING_TICKS,WARNING_RADIUS,0);
    }
    void finishAttack(VoidWormFinalAttackEntity cast) {
        if(pauseCast!=cast.getId()||!patrolPaused())return;
        entityData.set(PAUSED_TICKS,entityData.get(PAUSED_TICKS)+level().getGameTime()-entityData.get(PAUSE_START));
        entityData.set(PAUSE_START,-1L);pauseCast=-1;
    }
    void fire(ServerPlayer target) {
        if(!ready()||!owns(head()))return;
        Vec3 direction=target.getEyePosition().subtract(position()).normalize();
        if(direction.lengthSqr()<1e-8)direction=patrol.forward();
        var shot=new VoidWormBarrageEntity((ServerLevel)level(),this,head(),position(),direction);
        shots.add(shot);level().addFreshEntity(shot);shotsFired++;
        if(shotsFired%2==0)VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_SHOT.get(),6F);
    }
    void fireRing(ServerPlayer target) {
        if(!ready()||!owns(head()))return;
        Vec3 direction=target.getEyePosition().subtract(position()).normalize();
        if(direction.lengthSqr()<1e-8)direction=patrol.forward();
        double offset=getRandom().nextDouble()*Math.PI*2;
        for(int i=0;i<RING_COUNT;i++) {
            var shot=new VoidWormBarrageEntity((ServerLevel)level(),this,head(),position(),direction,ringOffset(direction,offset+i*Math.PI*2/RING_COUNT));
            shots.add(shot);level().addFreshEntity(shot);shotsFired++;
        }
        VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_SHOT.get(),6F);
    }
    public static Vec3 ringOffset(Vec3 forward,double angle) {
        Vec3 side=forward.cross(Math.abs(forward.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        Vec3 up=side.cross(forward).normalize();
        return side.scale(Math.cos(angle)*RING_RADIUS).add(up.scale(Math.sin(angle)*RING_RADIUS));
    }
    void starPursuit(ServerPlayer target,int round) {
        if(!ready()||!owns(head())||round<1||round>2)return;
        for(int volley=0;volley<VoidWormCoreStarWaveEntity.VOLLEYS;volley++) {
            var wave=new VoidWormCoreStarWaveEntity((ServerLevel)level(),this,target,round,volley);
            starWaves.add(wave);level().addFreshEntity(wave);wave.advance();
        }
    }
    private void syncHealth() {
        var head=head();if(head==null)return;
        protection.beginRestore();
        try {
            float maximum=head.getMaxHealth()*.5F;
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(maximum);
            setHealth(cinematicMode()==1?0:Math.max(0,head.getHealth()-maximum));
        }
        finally {protection.endRestore();}
    }
    @Override public boolean hurt(DamageSource source,float amount) {
        var head=head();
        if(source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)&&amount==Float.MAX_VALUE)return false;
        if(level().isClientSide||!ready()||head==null||!owns(head)||source.getEntity() instanceof VoidWormEntity
                ||source.getEntity() instanceof VoidWormFinalCoreEntity)return false;
        boolean accepted=head.hurtFromFinalCore(this,source,amount);
        if(accepted&&!isRemoved()){syncHealth();level().broadcastEntityEvent(this,(byte)2);}
        return accepted;
    }
    public void cancel() {
        discard();
    }
    private void clearAttacks() {
        for(var shot:shots)shot.discard();shots.clear();StarFantasyVfx.clearWarningsForOwner(this);
        for(var wave:starWaves)wave.discard();starWaves.clear();
    }
    @Override public void remove(RemovalReason reason) {
        if(!level().isClientSide&&reason==RemovalReason.KILLED)return;
        if(!isRemoved()&&!level().isClientSide)clearAttacks();
        super.remove(reason);
    }
    @Override public CombatHealthProtection combatHealthProtection(){return protection;}
    @Override public void kill(){}
    @Override public void die(DamageSource source){}
    @Override public boolean combatHealthLocked(){return true;}
    @Override public void aiStep(){}
    @Override protected void tickDeath(){}
    @Override public void knockback(double strength,double x,double z){}
    @Override public boolean isPushable(){return false;}
    @Override public boolean isPickable(){return ready()&&!isRemoved();}
    @Override public boolean canBeSeenByAnyone(){return isPickable()&&getBoundingBox().getSize()>0&&super.canBeSeenByAnyone();}
    @Override public float getPickRadius(){return 0;}
    @Override protected AABB makeBoundingBox(){return new AABB(position(),position()).inflate(VoidWormCorePatrol.RADIUS);}
    @Override protected float getStandingEyeHeight(Pose pose,EntityDimensions dimensions){return 0;}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(cinematicMode()==0?4:36);}
    @Override public Iterable<ItemStack> getArmorSlots(){return List.of();}
    @Override public ItemStack getItemBySlot(EquipmentSlot slot){return ItemStack.EMPTY;}
    @Override public void setItemSlot(EquipmentSlot slot,ItemStack stack){}
    @Override public HumanoidArm getMainArm(){return HumanoidArm.RIGHT;}
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport) {
        if(patrol==null)super.lerpTo(x,y,z,yaw,pitch,steps,teleport);
    }
    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeLong(entityData.get(START));buffer.writeVarInt(entityData.get(OWNER));
        buffer.writeLong(entityData.get(PAUSE_START));buffer.writeLong(entityData.get(PAUSED_TICKS));
        buffer.writeNbt(entityData.get(WARNING_RIPPLE));
        buffer.writeNbt(entityData.get(CINEMATIC));
        var p=patrol.ground();var f=patrol.forward();
        buffer.writeDouble(p.x);buffer.writeDouble(p.y);buffer.writeDouble(p.z);buffer.writeDouble(f.x);buffer.writeDouble(f.z);
    }
    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        entityData.set(START,buffer.readLong());entityData.set(OWNER,buffer.readVarInt());
        entityData.set(PAUSE_START,buffer.readLong());entityData.set(PAUSED_TICKS,buffer.readLong());
        entityData.set(WARNING_RIPPLE,buffer.readNbt());
        entityData.set(CINEMATIC,buffer.readNbt());
        patrol=new VoidWormCorePatrol(new Vec3(buffer.readDouble(),buffer.readDouble(),buffer.readDouble()),new Vec3(buffer.readDouble(),0,buffer.readDouble()));
        setPos(cinematicMode()==0?patrol.position(patrolAge(0)):cinematicPosition(0));xo=xOld=getX();yo=yOld=getY();zo=zOld=getZ();
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){}
    @Override public void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
