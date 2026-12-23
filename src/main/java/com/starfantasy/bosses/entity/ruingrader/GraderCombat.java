package com.starfantasy.bosses.entity.ruingrader;

import com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.posture.BlueClashWindow;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossFallingBlockEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.starfantasy.bosses.entity.ruingrader.GraderDamage.Hit;
import static com.starfantasy.bosses.entity.ruingrader.GraderMotion.*;
import static com.starfantasy.bosses.entity.ruingrader.GraderMove.*;
import static com.starfantasy.bosses.entity.ruingrader.GraderPose.*;

final class GraderCombat {
    static final int MAX_POSTURE = 8;
    static final double LASER_REACH = 64;
    private static final float RING_SIZE = 10.0F;
    private static final int SHAKE_TICKS = 10;
    private static final int ARM_BLAST_RADIUS = 4;
    private static final double SHAKE_RADIUS = 24;
    private final RuinGraderEntity boss;
    final GraderEnergy energy;
    boolean second, transitioning;
    private final GraderMove.Deck deck = new GraderMove.Deck();
    private final BlueClashWindow clash = new BlueClashWindow();
    private final Map<UUID,Integer> nextHit = new HashMap<>();
    private final Set<UUID> waveHits = new HashSet<>();
    private Vec3 targetPos, aim, center, velocity = Vec3.ZERO;
    private Vec3[] burstSites;
    private net.minecraft.world.entity.Entity sector;
    private static final int[] CHASE_STEPS={41,64,86,109,131,154,176};
    private static final double CHASE_SPEED = .288;
    private static final int STEP_WARNING = 15;
    private static final int[] COMBO_HITS={59,95,113,151};
    private static final int SWEEP_WARNING = 16;
    private int sweepIndex;
    private float sweepYaw;
    private GraderMotion plan;
    private int blueEnd, wait, guarded = -1, strafeSide=1;
    private float startYaw, lastTilt;
    int posture=MAX_POSTURE, age, serial;
    float yaw;
    GraderMove move=IDLE;

    GraderCombat(RuinGraderEntity boss) {
        this.boss = boss;
        energy = new GraderEnergy(boss);
    }
    int maxPosture() { return MAX_POSTURE; }

    void transition() {
        second=true;
        transitioning=true;
        deck.clear();
        posture=maxPosture();
        begin(HIT);
        boss.syncPosture();
    }

    void checkRecovery() {
        if (!second || boss.getTarget()!=null || boss.getHealth()<=boss.getMaxHealth()*.5F) return;
        second=false;
        transitioning=false;
        sleep();
    }

    void untrack() {
        if (transitioning) clearWarnings();
        else stop();
        energy.untrack();
    }
    private ServerLevel level() { return (ServerLevel)boss.level(); }
    private boolean active(int id) { return serial==id && boss.isAlive() && !boss.isRemoved(); }

    private void clearWarnings() {
        blueEnd=0;
        clash.clear();
        if (sector!=null) {
            var old=sector;
            sector=null;
            var server=level().getServer();
            server.tell(new net.minecraft.server.TickTask(server.getTickCount(),old::discard));
        }
        if (boss.isAddedToWorld()) StarFantasyVfx.clearWarningsForOwner(boss);
    }
    void stop() {
        if (move==IDLE) return;
        ++serial;
        clearWarnings();
        move=IDLE;
        age=0;
        plan=null;
        burstSites=null;
        if (!boss.burstVisuals().isEmpty()) boss.burstVisuals(new CompoundTag());
        aim=center=null;
        velocity=Vec3.ZERO;
        nextHit.clear();
        waveHits.clear();
        boss.syncMove(IDLE,0);
    }
    void disengage() {
        transitioning=false;
        stop();
        energy.clear();
        if (posture==0) restorePosture();
    }
    void sleep() {
        stop();
        deck.clear();
        wait=0;
        restorePosture();
    }
    private void restorePosture() {
        posture=maxPosture();
        boss.syncPosture();
    }
    void save(CompoundTag tag) {
        tag.putInt("GraderPosture",posture);
        tag.putBoolean("GraderSecond",second);
        energy.save(tag);
        if (transitioning) {
            tag.putInt("GraderTransition",age+(move==ENERGY?HIT.duration:0));
            return;
        }
        if (move==BROKEN || move==HIT) {
            tag.putBoolean("GraderBroken",move==BROKEN);
            tag.putInt("GraderRecovery",move.duration-age);
        }
    }
    void load(CompoundTag tag) {
        stop();
        wait=0;
        deck.clear();
        second=tag.getBoolean("GraderSecond");
        transitioning=second && tag.contains("GraderTransition") && boss.state()==RuinGraderEntity.State.ACTIVE;
        energy.load(tag);
        posture=tag.contains("GraderPosture") ? Mth.clamp(tag.getInt("GraderPosture"),0,maxPosture()) : maxPosture();
        if (transitioning) {
            int elapsed=Mth.clamp(tag.getInt("GraderTransition"),0,HIT.duration+ENERGY.duration-1);
            posture=maxPosture();
            startMove(elapsed<HIT.duration?HIT:ENERGY);
            age=elapsed-(move==ENERGY?HIT.duration:0);
            boss.syncMove(move,age);
        }
        else if (boss.state()==RuinGraderEntity.State.SLEEP) posture=maxPosture();
        else if (tag.getInt("GraderRecovery")>0 && boss.state()==RuinGraderEntity.State.ACTIVE) {
            move=tag.getBoolean("GraderBroken")?BROKEN:HIT;
            age=Math.max(0,move.duration-tag.getInt("GraderRecovery"));
            yaw=boss.getYRot();
            boss.syncMove(move,age);
        }
        if (move!=BROKEN && posture==0) posture=maxPosture();
    }
    private void blue(int length, boolean full) {
        blueEnd=age+length;
        int window=full ? length : Math.min(10,(length+1)/2);
        clash.begin(boss,length,window,!full,RING_SIZE,boss.getBbHeight()*.55);
    }
    boolean interrupt(DamageSource source) {
        if (blueEnd<=age || !boss.isAlive() || !clash.tryClashWithFeedback(source,blueEnd-age)) return false;
        losePosture(true);
        return true;
    }
    void guarded(int id) {
        if (!active(id) || guarded==age) return;
        boolean yellow = switch (move) {
            case ARM -> plan!=null && plan.tick()==age && punchColor(plan.index())==WarningColor.YELLOW;
            case STOMP,SWIPE -> age==27;
            case DESTROY_DASH -> age==51;
            case DESTROY_MOVEATK -> age==59 || age==113;
            case DESTROY_ENHANCE -> age==119;
            default -> false;
        };
        if (!yellow) return;
        guarded=age;
        losePosture(false);
    }
    private void losePosture(boolean interrupt) {
        posture=Math.max(0,posture-1);
        boss.syncPosture();
        if (posture==0 || interrupt) begin(posture==0 ? BROKEN : HIT);
    }

    private void freeze() {
        boss.getNavigation().stop();
        boss.setZza(0);
        boss.setXxa(0);
        boss.setDeltaMovement(0,boss.getDeltaMovement().y,0);
    }
    void begin(GraderMove next) {
        startMove(next);
        if (next==HIT) boss.playAt(boss.position(),StarFantasyBossSoundRegistry.GRADER_BROKEN_START.get(),
                RuinGraderEntity.SOUND_VOLUME);
    }
    private void startMove(GraderMove next) {
        stop();
        serial++;
        move=next;
        age=wait=0;
        guarded=-1;
        lastTilt=0;
        freeze();
        LivingEntity target=boss.getTarget();
        targetPos=target==null ? boss.position().add(forward(boss.getYRot())) : target.position();
        yaw=startYaw=next==HIT || next==BROKEN ? boss.getYRot()
                : GraderPose.yaw(toward(boss.position(),targetPos,boss.getYRot()));
        boss.syncMove(move,0);
        boss.face(yaw);
        switch (move) {
            case PUNISH -> StarFantasyVfx.purpleWarningRing(boss,59,RING_SIZE,boss.getBbHeight()*.55);
            case ARM -> warn(punch(boss,targetPos,0,yaw),punchColor(0));
            case LEG -> StarFantasyVfx.redWarningRing(boss,FIRST_KICK_LOCK+KICK_WARNING,RING_SIZE,boss.getBbHeight()*.55);
            case SPIN -> StarFantasyVfx.redWarningRing(boss,45,RING_SIZE,boss.getBbHeight()*.55);
            case DESTROY_MOVE -> {
                warnStep(0);
                StarFantasyVfx.redWarningRing(boss,CHASE_STEPS[0],RING_SIZE,boss.getBbHeight()*.55);
            }
            case DESTROY_MOVEATK -> lockSweep(0);
            default -> { }
        }
    }

    void tick() {
        LivingEntity target=boss.getTarget();
        if (move!=IDLE) {
            freeze();
            if (target!=null) targetPos=target.position();
            ++age;
            if (age==blueEnd) {
                clash.clear();
                blueEnd=0;
            }
            int duration=move.dash() ? boss.dashStop()+(move==DASH?68:100) : move.duration;
            if (age<duration) {
                int id=serial;
                switch (move) {
                    case LASER, PUNISH, DESTROY_LASER -> laser(target);
                    case ENERGY -> {
                        if (age==40) energy.launch(eye(ENERGY,40).place(boss.position(),yaw).origin().add(0,.22,0),targetPos);
                    }
                    case DASH -> dash();
                    case DESTROY_DASH -> destroyDash();
                    case DESTROY_MOVE -> chase();
                    case DESTROY_MOVEATK -> sweepCombo();
                    case DESTROY_ENHANCE -> enhance();
                    case ARM -> arm();
                    case STOMP, SWIPE -> standingStrike();
                    case LEG -> leg();
                    case SPIN -> spin();
                    default -> { }
                }
                if (active(id)) wave();
                if (active(id)) boss.face(yaw);
                return;
            }
            GraderMove finished=move;
            stop();
            if (transitioning && finished==HIT) {
                begin(ENERGY);
                return;
            }
            if (finished==ENERGY) transitioning=false;
            if (finished==BROKEN) restorePosture();
            wait=finished==HIT ? 0 : second ? 20+boss.getRandom().nextInt(11) : 40+boss.getRandom().nextInt(21);
            if (target==null) return;
        } else if (wait>0) wait--;
        if (target==null) return;
        if (wait==0) {
            GraderMove card=deck.draw(boss.distanceTo(target),boss.getRandom());
            begin(second?card.enhanced():card);
        } else approach(target);
    }

    private void approach(LivingEntity target) {
        var navigation=boss.getNavigation();
        double distance=boss.distanceTo(target);
        if (distance>6) {
            if (navigation.isDone() || wait%6==0) navigation.moveTo(target,1.0);
            if (navigation.isDone()) boss.getMoveControl().setWantedPosition(target.getX(),target.getY(),target.getZ(),1);
            return;
        }
        navigation.stop();
        Vec3 forward=toward(boss.position(),target.position(),boss.getYRot());
        Vec3 lateral=new Vec3(forward.z,0,-forward.x).scale(strafeSide);
        if (clearance(boss,lateral,1)<.8) strafeSide=-strafeSide;
        boss.getMoveControl().strafe((float)Mth.clamp((distance-3.5)*.45,-.6,.8),.8F*strafeSide);
    }

    static WarningColor punchColor(int index) {
        return index==0 || index==2 ? WarningColor.YELLOW : WarningColor.RED;
    }

    private void shake(Vec3 at,boolean continuous) {
        if (continuous) StarFantasyVfx.areaShake(boss,at,SHAKE_RADIUS,0,SHAKE_TICKS,0,.45F);
        else StarFantasyVfx.areaShake(boss,at,SHAKE_RADIUS,SHAKE_TICKS,1F);
    }

    private void warn(GraderMotion motion, WarningColor color) {
        plan=motion;
        StarFantasyVfx.groundWarningCircleOwnedStatic(boss,motion.point(),motion.tick()-age,motion.radius(),color);
    }
    boolean eligible(LivingEntity target) {
        return target!=boss && target.isAlive() && boss.insideArena(target) && !target.isSpectator() && !boss.isAlliedTo(target)
                && !(target instanceof Player p && p.isCreative()) && boss.canAttack(target);
    }

    private void hit(AABB volume, Predicate<AABB> intersects, Hit type) {
        int id=serial;
        for (var target:level().getEntitiesOfClass(LivingEntity.class,volume,this::eligible)) {
            if (!active(id)) return;
            UUID key=target.getUUID();
            if (target.level()!=level() || !eligible(target) || !intersects.test(target.getBoundingBox())) continue;
            boolean cooldown=type==Hit.LASER || type.charge();
            if (cooldown && nextHit.getOrDefault(key,0)>age) continue;
            if (type==Hit.WAVE && waveHits.contains(key)) continue;
            boolean accepted=new GraderDamage(boss,target,type).apply();
            if (!accepted || !active(id) || target.level()!=level()) continue;
            if (type==Hit.WAVE) waveHits.add(key);
            if (cooldown) nextHit.put(key,age+(type.charge()?10:5));
            if (type.charge() && target.isAlive()) {
                Vec3 push=forward(yaw).scale(1.35);
                target.setDeltaMovement(push.x,Math.max(.38,target.getDeltaMovement().y),push.z);
                target.hasImpulse=target.hurtMarked=true;
            }
        }
    }
    static boolean inCylinder(Vec3 center,AABB b,double radius,double height) {
        if (b.maxY<=center.y || b.minY>=center.y+height) return false;
        double dx=Mth.clamp(center.x,b.minX,b.maxX)-center.x, dz=Mth.clamp(center.z,b.minZ,b.maxZ)-center.z;
        return dx*dx+dz*dz<=radius*radius;
    }
    private void cylinder(Vec3 p,double r,double h,Hit type) {
        hit(new AABB(p.x-r,p.y,p.z-r,p.x+r,p.y+h,p.z+r),b->inCylinder(p,b,r,h),type);
    }
    private void slam(Hit type) {
        Vec3 p=plan.point();
        int r=plan.radius();
        if (type==Hit.DASH_FINISH || type==Hit.CRASH_FINISH)
            boss.playAt(p,StarFantasyBossSoundRegistry.GRADER_DESTROY_STOMP.get(),RuinGraderEntity.SOUND_VOLUME);
        StarFantasyVfx.dirtWave(level(),p,r,6);
        shake(p,false);
        if (type==Hit.SMASH || type==Hit.CRASH) blocks(p,r);
        cylinder(p.add(0,-.55,0),r,4.55,type);
    }
    private void blocks(Vec3 p,int r) {
        var random=boss.getRandom();
        for (int i=0;i<49;i++) {
            double a=i*2.399963, radius=r*(i<17?.375:.7375);
            double x=Math.cos(a),z=Math.sin(a);
            Vec3 sample=p.add(x*radius,0,z*radius);
            var surface=level().clip(new ClipContext(sample.add(0,1.001,0),sample.add(0,-4.001,0),
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,boss));
            if (surface.getType()!=HitResult.Type.BLOCK || surface.isInside() || surface.getDirection()!=net.minecraft.core.Direction.UP) continue;
            Vec3 at=surface.getLocation();
            var state=level().getBlockState(surface.getBlockPos());
            if (state.isAir() || state.hasBlockEntity() || state.getRenderShape()!=net.minecraft.world.level.block.RenderShape.MODEL) continue;
            level().addFreshEntity(new MirrorBossFallingBlockEntity(level(),state,at.x,at.y-.42,at.z,
                    14+random.nextInt(7),2+random.nextFloat()*2,random.nextFloat()*180-90,
                    random.nextFloat()*150,random.nextFloat()*130-65,(float)x*1.4F,(float)z*1.4F));
        }
    }

    private void arm() {
        if (age<=96) {
            yaw=plan.advance(boss,age,false);
            if (age==plan.tick()) {
                int id=serial, index=plan.index();
                if (second && punchColor(index)==WarningColor.RED) startWave(plan);
                slam(index==3?Hit.SMASH:Hit.PUNCH);
                if (active(id) && index<3) warn(punch(boss,targetPos,index+1,yaw),punchColor(index+1));
            }
        }
        if (age==120) {
            var fire=eye(ARM,140).place(boss.position(),yaw);
            center=ground(boss,fire.floor(boss.getY()));
            boss.fxCenter(center);
            StarFantasyVfx.groundWarningCircleOwnedStatic(boss,center,20,ARM_BLAST_RADIUS,WarningColor.PURPLE);
        }
        if (age==140) {
            startWave(center,ARM_BLAST_RADIUS);
            hit(new AABB(center,center).inflate(ARM_BLAST_RADIUS),
                    b->b.distanceToSqr(center)<=ARM_BLAST_RADIUS*ARM_BLAST_RADIUS,Hit.BLAST);
        }
    }

    private void standingStrike() {
        if (age==12) warn(standing(boss,move,0,yaw),WarningColor.YELLOW);
        if (age==27) {
            int id=serial;
            if (move==STOMP) {
                slam(Hit.STOMP);
                if (!active(id)) return;
                warn(standing(boss,move,1,yaw),WarningColor.BLUE);
                blue(43,false);
            } else {
                shake(plan.point(),false);
                cylinder(plan.point(),4,8,Hit.CLAP);
                if (!active(id)) return;
                blue(27,false);
            }
        }
        if (move==STOMP && age==70) slam(Hit.STOMP_TWO);
        if (move!=SWIPE) return;
        if (age>=54 && age<85) {
            var pose=eye(SWIPE,age).place(boss.position(),yaw);
            Vec3 end=pose.floor(boss.getY());
            if (age==69) startWave(end,0);
            ray(pose.origin(),end);
        }
    }

    private void wave() {
        GraderWave wave=boss.wave();
        if (wave==null) return;
        int step=age-wave.startTick();
        if (step<1 || step>GraderWave.DURATION) return;
        boss.fxCenter(center);
        double inner=Math.max(wave.startRadius(),wave.radiusAt(step-1)-.5);
        double outer=Math.min(wave.radiusAt(GraderWave.DURATION),wave.radiusAt(step)+.5);
        hit(new AABB(center,center).inflate(outer,.21,outer),
                b->VoidWormDiveWaveEntity.intersectsBand(center,b,inner,outer),Hit.WAVE);
    }

    private void startWave(GraderMotion impact) {
        startWave(impact.point(),impact.radius());
    }

    private void startWave(Vec3 p,int radius) {
        center=p;
        waveHits.clear();
        boss.fxCenter(center);
        boss.syncWave(age,radius);
    }

    private void ray(Vec3 start, Vec3 end) {
        hit(new AABB(start,end).inflate(.42),b->{
            var box=b.inflate(.38);
            return box.contains(start) || box.clip(start,end).isPresent();
        },Hit.LASER);
    }

    private void laser(LivingEntity target) {
        if (move!=PUNISH && age==30) blue(29,false);
        if (age<39) return;
        if (age>=159) {
            boss.tilt((float)(lastTilt*(1-ease((age-159)/16.0))));
            return;
        }
        Vec3 destination=targetPos.add(0,target==null ? 1 : target.getBbHeight()*.58,0);
        if (aim==null) aim=destination;
        Vec3 step=destination.subtract(aim);
        aim=step.lengthSqr()<=.09 ? destination : aim.add(step.normalize().scale(.3));
        var local=eye(move,Math.max(59,age));
        var angles=aim(local,aim.subtract(boss.position()));
        float blend=(float)ease((age-39)/20.0);
        float desired=Mth.rotLerp(blend,startYaw,angles.yaw());
        yaw=Mth.approachDegrees(yaw,desired,6);
        boss.tilt(lastTilt=blend*angles.tilt());
        if (age<59) return;
        var pose=local.tilt(lastTilt).place(boss.position(),yaw);
        Vec3 start=pose.origin(), end=start.add(pose.direction().scale(LASER_REACH));
        var block=level().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,boss));
        boolean contact=block.getType()!=HitResult.Type.MISS;
        if (contact) end=block.getLocation();
        boss.beam(end,contact ? block.getDirection() : null);
        if (move==DESTROY_LASER && (age-59)%30==0) {
            Vec3 floor=com.starfantasy.library.vfx.GroundSurfaceLocator.find(level(),boss,end.x,end.z,
                    Math.min(end.y,boss.getY())-32,end.y+1);
            startWave(floor==null?new Vec3(end.x,boss.getY(),end.z):floor,0);
        }
        ray(start,end);
    }

    private void dash() {
        int start=move.dashStart();
        if (move==DASH && age==15) blue(start-age,false);
        if (age<start || age>boss.dashStop()) return;
        if (age<boss.dashStop() && (age-start)%SHAKE_TICKS==0) shake(boss.position(),true);
        if (age<boss.dashStop() && (age-start)%5==0)
            StarFantasyVfx.whiteRing(level(),boss.position().add(0,3.4,0),forward(yaw),4.65);
        if (age==start) return;
        float turnRate=move==DESTROY_DASH?4F:2F;
        float next=Mth.approachDegrees(yaw,GraderPose.yaw(toward(boss.position(),targetPos,yaw)),turnRate);
        Vec3 dir=forward(next);
        if (clearance(boss,dir,5.25)<5.25) {
            boss.finishDash(age);
            StarFantasyVfx.whiteRing(level(),boss.position().add(dir.scale(3)).add(0,.1,0),new Vec3(0,1,0),3.35);
            return;
        }
        yaw=next;
        Vec3 step=dir.scale(.62);
        AABB path=boss.getBoundingBox().expandTowards(step).inflate(.16,0,.16);
        boss.move(MoverType.SELF,step);
        boss.hasImpulse=true;
        hit(path,box->true,move==DESTROY_DASH?Hit.RUSH:Hit.DASH);
    }

    private Vec3 fists(int frame) {
        Vec3 point=palm(move,frame,true).lerp(palm(move,frame,false),.5);
        return ground(boss,boss.position().add(world(flat(point),yaw)));
    }
    private void fixed(Vec3 at,int radius,int time,WarningColor color) {
        Vec3 feet=boss.position();
        warn(new GraderMotion(feet,feet,at,yaw,yaw,age,time,time,time,radius,0),color);
    }
    private void destroyDash() {
        if (age==31) fixed(fists(51),6,51,WarningColor.YELLOW);
        if (age==51) slam(Hit.DASH_START);
        int id=serial;
        dash();
        if (!active(id)) return;
        if (age==boss.dashStop()) fixed(fists(164),9,age+20,WarningColor.PURPLE);
        if (age==boss.dashStop()+20) {
            startWave(plan);
            slam(Hit.DASH_FINISH);
        }
    }

    private void trackStep(Vec3 delta,double speed) {
        velocity=velocity.lerp(delta.normalize().scale(Mth.clamp((delta.length()-1.7)*.12,0,speed)),.3);
        boss.move(MoverType.SELF,velocity);
        boss.hasImpulse=true;
    }
    private void chase() {
        if (age>CHASE_STEPS[CHASE_STEPS.length-1]) return;
        if (plan==null) {
            yaw=Mth.approachDegrees(yaw,GraderPose.yaw(toward(boss.position(),targetPos,yaw)),4);
            trackStep(flat(targetPos.subtract(boss.position())),CHASE_SPEED);
        }
        for (int i=1;i<CHASE_STEPS.length;i++) {
            if (age==CHASE_STEPS[i]-STEP_WARNING) warnStep(i);
        }
        if (plan==null) return;
        yaw=plan.advance(boss,age,false);
        if (age==plan.tick()) {
            var impact=plan;
            plan=null;
            if (age==176) blue(40,true);
            slamStep(impact);
        }
    }
    private void warnStep(int i) {
        int strike=CHASE_STEPS[i];
        Vec3 from=boss.position(),dir=toward(from,targetPos,yaw);
        double distance=flat(targetPos.subtract(from)).length();
        double travel=i==0?0:clearance(boss,dir,Mth.clamp(distance-1.7,0,CHASE_SPEED*STEP_WARNING));
        Vec3 to=from.add(dir.scale(travel));
        float heading=i==0?yaw:Mth.approachDegrees(yaw,GraderPose.yaw(dir),60);
        Vec3 foot=i==6?new Vec3(.74417,0,-1.41389):i%2==0?
                new Vec3(.74408,0,-1.46758):new Vec3(-.66809,0,-1.76508);
        Vec3 point=ground(boss,to.add(world(foot,heading)));
        warn(new GraderMotion(from,to,point,yaw,heading,age,age,strike,strike,4,i),WarningColor.RED);
    }
    private void slamStep(GraderMotion impact) {
        Vec3 point=impact.point();
        startWave(impact);
        if (move==DESTROY_MOVE)
            boss.playAt(point,StarFantasyBossSoundRegistry.GRADER_STEP.get(),RuinGraderEntity.SOUND_VOLUME,boss.nextStepPitch());
        StarFantasyVfx.dirtWave(level(),point,impact.radius(),6);
        shake(point,false);
        cylinder(point.add(0,-.55,0),impact.radius(),4.55,Hit.HEAVY_STEP);
    }
    private void lockSweep(int index) {
        sweepIndex=index;
        aim=targetPos;
        startYaw=yaw;
        sweepYaw=GraderPose.yaw(toward(boss.position(),aim,yaw));
    }

    private void sweepCombo() {
        if (age>=179) return;
        Vec3 delta=flat(aim.subtract(boss.position()));
        if (plan==null && age>=33 && delta.length()>4.1) trackStep(delta,.048);
        if (sweepIndex==COMBO_HITS.length) return;
        int strike=COMBO_HITS[sweepIndex], lock=sweepIndex==0?0:COMBO_HITS[sweepIndex-1];
        yaw=Mth.rotLerp((float)ease((age-lock-2.0)/(strike-lock-4)),startYaw,sweepYaw);
        boolean sweep=sweepIndex%2==0;
        if (age==strike-SWEEP_WARNING) {
            if (sweep) {
                Vec3 p=ground(boss,boss.position());
                plan=new GraderMotion(p,p,p,sweepYaw,sweepYaw,age,age,age,strike,7,sweepIndex);
                sector=StarFantasyVfx.groundSectorWarning(boss,p,SWEEP_WARNING,7,180,-plan.endYaw(),0xffcf25);
            } else {
                Vec3 local=sweepIndex==1?new Vec3(-.78613,0,-.90717):new Vec3(1.49890,0,-2.15865);
                fixed(ground(boss,boss.position().add(world(local,sweepYaw))),6,strike,WarningColor.RED);
            }
        }
        if (plan==null || age!=plan.tick()) return;
        var impact=plan;
        plan=null;
        int id=serial;
        if (sweep) {
            Vec3 point=impact.point();
            sector=null;
            Vec3 dir=forward(impact.endYaw());
            hit(new AABB(point,point).inflate(7,5,7),b->inCylinder(point.add(0,-.5,0),b,7,5.5)
                    && flat(b.getCenter().subtract(point)).dot(dir)>=0,Hit.SWEEP);
        } else {
            slamStep(impact);
        }
        if (active(id) && ++sweepIndex<COMBO_HITS.length) lockSweep(sweepIndex);
    }
    private void enhance() {
        if (age==67 || age==87 || age==107) {
            int id=serial;
            CompoundTag effects=new CompoundTag();
            effects.putLong("Start",level().getGameTime());
            for (int i=0;i<burstSites.length;i++) GraderEnergy.put(effects,"P"+i,burstSites[i]);
            boss.burstVisuals(effects);
            for (Vec3 point:burstSites) {
                boss.playAt(point,SoundEvents.GENERIC_EXPLODE,1.0F,0.9F+level().getRandom().nextFloat()*0.2F);
                GraderEnergy.explode(boss,point,GraderEnergy.BURST_RADIUS,Hit.BURST);
                if (!active(id)) return;
            }
            burstSites=null;
        }
        if (age==77 || age==97 || age==117) boss.burstVisuals(new CompoundTag());
        if (age==47 || age==67 || age==87) {
            var random=boss.getRandom();
            burstSites=new Vec3[11];
            burstSites[0]=com.starfantasy.library.vfx.GroundSurfaceLocator.below(boss,targetPos);
            for (int i=1;i<burstSites.length;i++) {
                Vec3 point;
                boolean crowded;
                int tries=0;
                do {
                    point=boss.position().add(forward(random.nextFloat()*360).scale(7+23*random.nextDouble()));
                    crowded=false;
                    for (int j=0;j<i;j++) if (flat(burstSites[j].subtract(point)).lengthSqr()<4.6*4.6) crowded=true;
                } while (crowded && ++tries<30);
                burstSites[i]=com.starfantasy.library.vfx.GroundSurfaceLocator.below(boss,point);
            }
            for (Vec3 point:burstSites)
                StarFantasyVfx.groundWarningCircleOwnedStatic(boss,point,20,GraderEnergy.BURST_RADIUS,WarningColor.RED);
        }
        if (age==89) fixed(fists(119),15,119,WarningColor.YELLOW);
        if (age==119) {
            int id=serial;
            slam(Hit.CRASH);
            if (active(id)) fixed(plan.point(),9,147,WarningColor.PURPLE);
        }
        if (age==147) {
            startWave(plan);
            slam(Hit.CRASH_FINISH);
        }
    }

    private void leg() {
        if (age==100) StarFantasyVfx.redWarningRing(boss,SECOND_KICK_LOCK+KICK_WARNING-age,RING_SIZE,boss.getBbHeight()*.55);
        if (age<FIRST_KICK_LOCK || age>=100 && age<SECOND_KICK_LOCK) {
            float goal=GraderPose.yaw(toward(boss.position(),targetPos,yaw));
            yaw=age<FIRST_KICK_LOCK?goal:Mth.approachDegrees(yaw,goal,14);
        }
        if (age==FIRST_KICK_LOCK || age==SECOND_KICK_LOCK)
            warn(kick(boss,targetPos,age==FIRST_KICK_LOCK?0:1,yaw),WarningColor.RED);
        if (plan!=null && age>=plan.lock() && age<=plan.tick()) {
            yaw=plan.advance(boss,age,true);
            if (age==plan.tick()) {
                if (second) startWave(plan);
                slam(Hit.LEG);
            }
        }
    }

    private void spin() {
        if (age==146) blue(64,true);
        if (age>=146) return;
        Vec3 delta=flat(targetPos.subtract(boss.position()));
        yaw=Mth.approachDegrees(yaw,GraderPose.yaw(toward(boss.position(),targetPos,yaw)),4);
        if (age<45) return;
        if ((age-45)%SHAKE_TICKS==0 && age<145) shake(boss.position(),true);
        trackStep(delta,CHASE_SPEED);
        if (age>=50 && age%5==0) cylinder(boss.position().add(0,-.5,0),6,boss.getBbHeight()+.5,Hit.SPIN);
    }
}
