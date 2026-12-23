package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormFinalAttackEntity extends Entity {
    public static final int ROAR=0, SWEEP=1, CORE=2, CORE_CROSS=3, ROAR_OPEN=24, ROAR_CLOSE=84;
    public static final int ROAR_TRAP_WARNING=30, ROAR_EXPAND_WARNING=40, ROAR_EXPAND_WAVES=5, ROAR_WAVE_INTERVAL=5;
    public static final int ROAR_EXPAND_START=ROAR_OPEN+2*ROAR_TRAP_WARNING;
    public static final int ROAR_END=ROAR_EXPAND_START+ROAR_EXPAND_WARNING+(ROAR_EXPAND_WAVES-1)*ROAR_WAVE_INTERVAL+1;
    public static final int SWEEP_OPEN=12, SWEEP_FADE=20, SWEEP_MOVE_TICKS=30, CLOSE_TICKS=18, SWEEP_ADJUST=10, WARNING_FADE_OUT=10;
    public static final int LANE_COUNT=5, CENTER_LANE=LANE_COUNT/2;
    public static final double LANE_DEGREES=20;
    public static final float BLAST_RADIUS=5, BLAST_RING_RADIUS=6;
    public static final String ROAR_ANIMATION="animation.xudan.roar_open";
    public static final int LENGTH=120, BLAST_SPACING=10, BLAST_COUNT=LENGTH/BLAST_SPACING;
    public static final double WIDTH=10;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormFinalAttackEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> KIND=SynchedEntityData.defineId(VoidWormFinalAttackEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER=SynchedEntityData.defineId(VoidWormFinalAttackEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROUND=SynchedEntityData.defineId(VoidWormFinalAttackEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> GEOMETRY=SynchedEntityData.defineId(VoidWormFinalAttackEntity.class,EntityDataSerializers.COMPOUND_TAG);
    public record Wave(int warning,int hit,float radius,List<Vec3> points) {}
    private final List<Wave> waves=new ArrayList<>();
    private final List<List<Vec3>> lanes=new ArrayList<>();
    private VoidWormEntity owner;
    private ServerPlayer target;
    private int processed=-1;
    private Vec3 crossCenter;
    private double ringAngle;
    private boolean canceled;

    public VoidWormFinalAttackEntity(EntityType<? extends VoidWormFinalAttackEntity> type,Level level) {
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    public VoidWormFinalAttackEntity(ServerLevel level,VoidWormEntity owner,ServerPlayer target,int kind) {
        this(level,owner,target,kind,1);
    }
    public VoidWormFinalAttackEntity(ServerLevel level,VoidWormEntity owner,ServerPlayer target,int kind,int round) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_FINAL_ATTACK.get(),level);
        this.owner=owner;this.target=target;setPos(owner.position());
        entityData.set(OWNER,owner.getId());entityData.set(KIND,kind);entityData.set(START,level.getGameTime());
        entityData.set(ROUND,Mth.clamp(round,1,3));
        ringAngle=owner.getRandom().nextDouble()*Math.PI*2;
    }
    @Override protected void defineSynchedData() {
        entityData.define(START,0L);entityData.define(KIND,ROAR);entityData.define(OWNER,-1);entityData.define(ROUND,1);entityData.define(GEOMETRY,new CompoundTag());
    }
    public int kind(){return entityData.get(KIND);}
    public boolean isCoreAttack(){return kind()==CORE||kind()==CORE_CROSS;}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public int round(){return entityData.get(ROUND);}
    public int openingTicks(){return round()==1?SWEEP_OPEN:0;}
    public int moveStart(){return openingTicks()+SWEEP_FADE;}
    public int hitTick(){return moveStart()+SWEEP_MOVE_TICKS;}
    public int duration(){return kind()==CORE_CROSS?VoidWormFinalCoreEntity.CROSS_ATTACK_TICKS:kind()==CORE?VoidWormFinalCoreEntity.ATTACK_TICKS:kind()==ROAR?ROAR_END:hitTick()+(round()==3?0:SWEEP_ADJUST);}
    public int visualEnd(){return isCoreAttack()?duration():kind()==ROAR?ROAR_END+30:hitTick()+BLAST_COUNT-1+15;}
    public List<Wave> waves(){return Collections.unmodifiableList(waves);}
    public List<List<Vec3>> lanes(){return Collections.unmodifiableList(lanes);}
    public VoidWormEntity head(){return level().getEntity(entityData.get(OWNER)) instanceof VoidWormEntity h?h:owner;}
    public boolean aiming(){return kind()==SWEEP&&age(0)>=openingTicks()&&age(0)<hitTick()&&!lanes.isEmpty();}
    public boolean adjusting(){return kind()==SWEEP&&round()<3&&age(0)>=hitTick()&&age(0)<duration();}
    public Vec3 aimPoint(){return impact(CENTER_LANE,age(0));}
    public float warningAlpha(float age){return Mth.clamp((age-openingTicks())/SWEEP_FADE,0,1)*Mth.clamp((hitTick()+WARNING_FADE_OUT-age)/WARNING_FADE_OUT,0,1);}
    public static int blastPoint(int step){return (step+1)*BLAST_SPACING;}
    public double sweepProgress(float age){double t=Mth.clamp((age-moveStart())/(double)SWEEP_MOVE_TICKS,0,1);return t*t;}
    public Vec3 impact(int lane,float age) {
        if(lanes.isEmpty())return position();
        var points=lanes.get(lane);double d=sweepProgress(age)*LENGTH;int i=Math.min(LENGTH-1,(int)d);
        return points.get(i).lerp(points.get(i+1),d-i);
    }
    public int animation() {
        if(isCoreAttack())return 0;
        float a=age(0);
        if(kind()==ROAR)return a<24?1:a<84?2:a<102?3:0;
        if(a<openingTicks())return 4;
        return round()<3||a<hitTick()?5:a<hitTick()+CLOSE_TICKS?3:0;
    }
    public static Vec3 mouth(VoidWormEntity head,float partial) {
        double yaw=Math.toRadians(head.renderYaw(partial)),pitch=Math.toRadians(head.renderPitch(partial));
        Vec3 direction=new Vec3(-Math.sin(yaw)*Math.cos(pitch),-Math.sin(pitch),Math.cos(yaw)*Math.cos(pitch));
        return head.getPosition(partial).add(direction.scale(.25));
    }
    public static List<Vec3> cross(Vec3 center) {
        var points=new ArrayList<Vec3>();points.add(center);
        for(int d=3;d<=9;d+=3){points.add(center.add(d,0,0));points.add(center.add(-d,0,0));points.add(center.add(0,0,d));points.add(center.add(0,0,-d));}
        return points;
    }
    public static List<Vec3> ring(Vec3 center,int wave,double offset,net.minecraft.util.RandomSource random) {
        if(wave==0)return List.of(center);
        int count=wave*8;var indices=new ArrayList<Integer>();for(int i=0;i<count;i++)indices.add(i);
        for(int i=0;i<(count+2)/3;i++)indices.remove(random.nextInt(indices.size()));
        var points=new ArrayList<Vec3>();for(int i:indices){double a=offset+i*Math.PI*2/count;points.add(center.add(Math.cos(a)*wave*8,0,Math.sin(a)*wave*8));}
        return points;
    }
    private void wave(ServerLevel level,int warn,int hit,float radius,List<Vec3> points) {
        var grounded=points.stream().map(p->VoidWormPlacement.ground(level,p).add(0,.06,0)).toList();
        waves.add(new Wave(warn,hit,radius,grounded));
    }
    private void prepareSweep(ServerLevel level) {
        Vec3 core=owner.finalSkill().corePosition();
        if(core==null)throw new IllegalStateException("Final sweep requires the settled energy core");
        Vec3 start=VoidWormPlacement.ground(level,core).add(0,.06,0);
        Vec3 forward=VoidWormRoaming.horizontal(target.position().subtract(start),owner.getYRot());
        for(int lane=0;lane<LANE_COUNT;lane++) {
            double angle=Math.toRadians((lane-CENTER_LANE)*LANE_DEGREES),cos=Math.cos(angle),sin=Math.sin(angle);
            Vec3 dir=new Vec3(forward.x*cos+forward.z*sin,0,forward.z*cos-forward.x*sin);var row=new ArrayList<Vec3>();
            for(int d=0;d<=LENGTH;d++)row.add(VoidWormPlacement.ground(level,start.add(dir.scale(d))).add(0,.06,0));
            lanes.add(List.copyOf(row));
        }
        syncGeometry();
    }
    @Override public void tick() {
        super.tick();advance();
    }
    void advance() {
        if(!(level() instanceof ServerLevel level))return;
        if(!live()||age(0)>=visualEnd()){discard();return;}
        int now=(int)age(0);
        for(int a=processed+1;a<=now;a++) {
            if(kind()==ROAR) {
                if(a==ROAR_OPEN) {
                    crossCenter=target.position();wave(level,ROAR_OPEN,ROAR_OPEN+ROAR_TRAP_WARNING,2.5F,cross(crossCenter));
                    var circle=new ArrayList<Vec3>();for(int i=0;i<18;i++){double angle=i*Math.PI/9;circle.add(crossCenter.add(Math.cos(angle)*9,0,Math.sin(angle)*9));}
                    wave(level,ROAR_OPEN+ROAR_TRAP_WARNING,ROAR_EXPAND_START,2.5F,circle);syncGeometry();
                    VoidWormSounds.play(owner,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get());
                }
                if(a==ROAR_EXPAND_START) {
                    Vec3 center=target.position();for(int n=0;n<ROAR_EXPAND_WAVES;n++) {
                        int warning=ROAR_EXPAND_START+n*ROAR_WAVE_INTERVAL;
                        wave(level,warning,warning+ROAR_EXPAND_WARNING,4,ring(center,n,ringAngle,owner.getRandom()));
                    }
                    syncGeometry();
                }
                if(a>=24&&a<84&&(a-24)%5==0)for(var p:level.players())
                    level.sendParticles(p,StarFantasyBossParticleRegistry.VOID_WORM_ROAR.get(),true,owner.getX(),owner.getY(),owner.getZ(),1,0,0,0,0);
                for(var w:waves) {
                    if(a==w.warning())for(var p:w.points())VoidWormCoreLaserEntity.sendWarning(level,this,p.subtract(0,.06,0),w.hit()-w.warning(),w.radius(),WarningColor.RED);
                    if(a==w.hit()){hitWave(level,w);VoidWormSounds.play(this,StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get());}
                }
            }else if(isCoreAttack()) {
                var core=owner.finalSkill().coreEntity();
                if(core!=null) {
                    if(a==0)core.warning(this);
                    int firingAge=a-VoidWormFinalCoreEntity.WARNING_TICKS;
                    if(firingAge>=0&&a<duration()) {
                        if(kind()==CORE_CROSS) {
                            int step=firingAge%VoidWormFinalCoreEntity.CROSS_ROUND_TICKS;
                            if(step<=10&&step%VoidWormFinalCoreEntity.SHOT_INTERVAL==0)core.fire(target);
                            if(step==VoidWormFinalCoreEntity.CROSS_RING_TICK)core.fireRing(target);
                        }else if(firingAge%VoidWormFinalCoreEntity.SHOT_INTERVAL==0)core.fire(target);
                    }
                }
            }else {
                if(a==openingTicks()) {
                    prepareSweep(level);Vec3 mouth=mouth(owner,0);
                    level.playSound(null,mouth.x,mouth.y,mouth.z,StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),net.minecraft.sounds.SoundSource.HOSTILE,10F,1F);
                }
                if(a==hitTick()) {
                    hitRectangle(level);
                    var core=owner.finalSkill().coreEntity();if(core!=null)core.starPursuit(target,round());
                }
                if(a>=hitTick()&&a<hitTick()+BLAST_COUNT) {
                    Vec3 at=lanes.get(CENTER_LANE).get(blastPoint(a-hitTick()));
                    level.playSound(null,at.x,at.y,at.z,SoundEvents.GENERIC_EXPLODE,net.minecraft.sounds.SoundSource.HOSTILE,5F,1F);
                }
            }
        }
        processed=now;
    }
    private boolean live(){return !canceled&&owner!=null&&owner.isAlive()&&!owner.isRemoved()&&!owner.isDying()&&owner.phase()==VoidWormEntity.Phase.FINAL_IDLE&&owner.finalSkill()!=null&&owner.finalSkill().owns(this);}
    public static DamageSource front(LivingEntity victim,DamageSource source) {
        double yaw=Math.toRadians(victim.getYRot());
        return new DamageSource(source.typeHolder(),source.getDirectEntity(),source.getEntity(),victim.position().add(-Math.sin(yaw)*2,victim.getBbHeight()*.5,Math.cos(yaw)*2));
    }
    private void damage(LivingEntity victim,float base,float fraction) {
        var source=new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC),this,owner);
        VoidWormDamage.hurt(victim,front(victim,source),base,fraction);
    }
    public static boolean hitsWave(Wave wave,AABB box) {
        for(var p:wave.points()) {
            double x=Mth.clamp(p.x,box.minX,box.maxX)-p.x,z=Mth.clamp(p.z,box.minZ,box.maxZ)-p.z;
            if(x*x+z*z<=wave.radius()*wave.radius()&&box.maxY>=p.y-.25&&box.minY<=p.y+40)return true;
        }
        return false;
    }
    private void hitWave(ServerLevel level,Wave wave) {
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,bounds(wave.points(),40),VoidWormCoreLaserEntity::eligible))
            if(hitsWave(wave,victim.getBoundingBox()))damage(victim,40,.2F);
    }
    public static boolean hitsLane(List<Vec3> lane,AABB box) {
        Vec3 start=lane.get(0),forward=lane.get(LENGTH).subtract(start).multiply(1,0,1).normalize(),side=new Vec3(forward.z,0,-forward.x);
        Vec3 delta=box.getCenter().subtract(start);double hx=box.getXsize()/2,hz=box.getZsize()/2;
        double along=delta.dot(forward),across=delta.dot(side);
        double longExtent=Math.abs(forward.x)*hx+Math.abs(forward.z)*hz,sideExtent=Math.abs(side.x)*hx+Math.abs(side.z)*hz;
        if(along+longExtent<0||along-longExtent>LENGTH||Math.abs(across)>WIDTH/2+sideExtent)return false;
        Vec3 center=start.add(forward.scale(LENGTH/2));
        if(Math.abs(box.getCenter().x-center.x)>hx+Math.abs(forward.x)*LENGTH/2+Math.abs(side.x)*WIDTH/2||
                Math.abs(box.getCenter().z-center.z)>hz+Math.abs(forward.z)*LENGTH/2+Math.abs(side.z)*WIDTH/2)return false;
        double y=lane.get(Mth.clamp((int)Math.round(along),0,LENGTH)).y;
        return box.maxY>=y-.5&&box.minY<=y+BLAST_RADIUS;
    }
    private void hitRectangle(ServerLevel level) {
        var all=lanes.stream().flatMap(Collection::stream).toList();
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,bounds(all,8),VoidWormCoreLaserEntity::eligible))
            if(lanes.stream().anyMatch(l->hitsLane(l,victim.getBoundingBox())))damage(victim,60,.3F);
    }
    private AABB bounds(List<Vec3> points,double height) {
        AABB box=new AABB(position(),position());for(var p:points)box=box.minmax(new AABB(p,p.add(0,height,0)));
        return box.inflate(10,1,10);
    }
    private static ListTag savePoints(List<Vec3> points) {
        var list=new ListTag();for(var p:points){var item=new CompoundTag();item.putDouble("x",p.x);item.putDouble("y",p.y);item.putDouble("z",p.z);list.add(item);}return list;
    }
    private static List<Vec3> readPoints(ListTag list) {
        var points=new ArrayList<Vec3>();for(var t:list){var p=(CompoundTag)t;points.add(new Vec3(p.getDouble("x"),p.getDouble("y"),p.getDouble("z")));}return List.copyOf(points);
    }
    private void syncGeometry() {
        var tag=new CompoundTag();var list=new ListTag();
        for(var w:waves){var t=new CompoundTag();t.putInt("warn",w.warning());t.putInt("hit",w.hit());t.putFloat("radius",w.radius());t.put("points",savePoints(w.points()));list.add(t);}
        tag.put("waves",list);list=new ListTag();for(var lane:lanes)list.add(savePoints(lane));tag.put("lanes",list);entityData.set(GEOMETRY,tag);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);if(!GEOMETRY.equals(key)||!level().isClientSide)return;
        var tag=entityData.get(GEOMETRY);waves.clear();lanes.clear();
        for(var t:tag.getList("waves",Tag.TAG_COMPOUND)){var w=(CompoundTag)t;waves.add(new Wave(w.getInt("warn"),w.getInt("hit"),w.getFloat("radius"),readPoints(w.getList("points",Tag.TAG_COMPOUND))));}
        for(var t:tag.getList("lanes",Tag.TAG_LIST))lanes.add(readPoints((ListTag)t));
    }
    public void cancel(){canceled=true;discard();}
    @Override public void remove(RemovalReason reason){
        if(!isRemoved()&&!level().isClientSide) {
            StarFantasyVfx.clearWarningsForOwner(this);
            if(isCoreAttack()&&owner!=null&&owner.finalSkill()!=null&&owner.finalSkill().coreEntity()!=null)
                owner.finalSkill().coreEntity().finishAttack(this);
        }
        super.remove(reason);
    }
    @Override public AABB getBoundingBoxForCulling(){var points=new ArrayList<Vec3>();for(var w:waves)points.addAll(w.points());for(var l:lanes)points.addAll(l);var h=head();if(h!=null)points.add(h.position());return bounds(points,40);}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public boolean isPickable(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
