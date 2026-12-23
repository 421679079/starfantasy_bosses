package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.TimeStopOptions;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import static com.starfantasy.bosses.entity.voidworm.VoidWormEntity.Phase.*;

public final class VoidWormFinalSkill {
    public static final int FADE_IN=20, WAIT=40, REWIND=60, CLOSE=10;
    public static final int REWIND_START=FADE_IN+WAIT, REWIND_END=REWIND_START+REWIND, END=REWIND_END+CLOSE;
    public static final TimeStopOptions TIME_STOP_OPTIONS=new TimeStopOptions(30,REWIND-30,CLOSE,.3136F);
    public static final int CORE_SETTLE_TICKS=6, NECK_FOLD_TICKS=20;
    public static final double ANCHOR_OFFSET=60, ANCHOR_HEIGHT=40, ORBIT_RADIUS=50, CLOCK_RADIUS=40, COIL_RADIUS=30;
    public static double speed(){return VoidWormTuning.SPEED*4;}
    private final VoidWormEntity head;
    private final UUID filterId=UUID.randomUUID();
    private final Set<UUID> filterRecipients=new HashSet<>();
    private final Vec3 anchor,normal,right;
    private VoidWormFlightRoute route,orbit;
    private double travelled;
    private Vec3 ground,core,neckHeading;
    private VoidWormFlightRoute neck,lowerBody,foldedNeck;
    private Vec3 neckTarget;
    private int poseTicks,neckRebuilds;
    private final java.util.List<VoidWormFinalAttackEntity> attacks=new java.util.ArrayList<>();
    private VoidWormFinalAttackEntity attack;
    private VoidWormFinalCoreEntity coreEntity;
    private int nextAttack;
    private long nextAttackTime=-1;
    private int adjustingCast=-1;
    private Vec3 adjustFromTarget,adjustFromHeading;
    private Vec3 cinematicHeading;
    private boolean coreRewindStarted,coreReturnStarted;
    private VoidWormFinalExecution execution;
    private VoidWormFlightRoute executionRest,executionRaised;
    private Vec3 executionRestAim,executionRaisedAim;
    private double executionPose=-1;
    private final Set<UUID> blackoutRecipients=new HashSet<>();
    private long hopeStart=-1;
    private VoidWormHopeStage hopeStage;
    private boolean rewardHandoff;
    private final boolean hopeFinale;
    public VoidWormFinalExecution execution(){return execution;}

    public boolean owns(VoidWormFinalAttackEntity value){return attacks.contains(value);}
    public VoidWormFinalAttackEntity attack(){return attack;}
    public VoidWormFinalCoreEntity coreEntity(){return coreEntity;}
    void setCinematicForTesting(int stage,ServerPlayer target) {
        cancelExecution();
        Vec3 at=coreEntity!=null?coreEntity.position():head.finalCoreDeathPosition();
        int animation=head.finalAttackAnimation();
        stopAttacks();if(coreEntity!=null){coreEntity.cancel();coreEntity=null;}
        clearFilter();coreRewindStarted=false;coreReturnStarted=false;cinematicHeading=null;
        head.resetFinalCinematic(stage);
        if(stage!=3)VoidWormSkyLease.setHope((ServerLevel)head.level(),stage==4);
        if(animation!=0&&stage!=2)head.startFinalClose();
        if(stage==1) {
            coreEntity=new VoidWormFinalCoreEntity((ServerLevel)head.level(),head,core,target);
            if(at==null)at=coreEntity.position();
            head.beginFinalCinematic(at);coreEntity.breakApart(at,false);
            head.level().getChunk(coreEntity.blockPosition());head.level().addFreshEntity(coreEntity);
        }
    }
    public void breakCore() {
        if(head.finalCinematicStage()!=0)return;
        Vec3 at=coreEntity!=null?coreEntity.position():core!=null?core:head.position();
        int animation=head.finalAttackAnimation();
        if(animation==3&&attack!=null)head.continueFinalClose((int)attack.age(0)-(attack.kind()==VoidWormFinalAttackEntity.ROAR?84:attack.hitTick()));
        else if(animation!=0&&animation!=3)head.startFinalClose();
        stopAttacks();head.beginFinalCinematic(at);
        if(coreEntity!=null)coreEntity.breakApart(at,false);
    }
    private void stopAttacks() {
        for(var cast:attacks)cast.cancel();attacks.clear();attack=null;head.finalAttack(null);
        adjustingCast=-1;adjustFromTarget=null;adjustFromHeading=null;
    }
    private void cinematic(ServerPlayer target) {
        if(head.finalCinematicStage()==2){tickExecution();return;}
        if(head.finalCinematicStage()==3){aimNeck(target);tickBlackout();return;}
        if(head.finalCinematicStage()==4){beginReward();return;}
        if(head.finalCinematicAge(0)<0) {
            coreEntity=new VoidWormFinalCoreEntity((ServerLevel)head.level(),head,core,target);
            Vec3 at=head.finalCoreDeathPosition()!=null?head.finalCoreDeathPosition():coreEntity.position();
            head.beginFinalCinematic(at);coreEntity.breakApart(at,true);
            head.level().getChunk(coreEntity.blockPosition());head.level().addFreshEntity(coreEntity);
        }
        int age=(int)head.finalCinematicAge(0);
        aimNeck(target);
        if(age>=VoidWormCoreRewind.REWIND_START&&!coreRewindStarted) {
            coreRewindStarted=true;
            Vec3 clock=head.position().add(head.getDeltaMovement()).add(cinematicHeading.scale(7));
            Vec3 rewind=clock.add(cinematicHeading.scale(20));
            coreEntity.beginRewind(new Vec3(rewind.x,coreEntity.patrol().position(0).y,rewind.z));
            head.startCoreRewindClock(clock,cinematicHeading);
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_TIME_STOP_START.get(),10F);
            announce(true);
        }
        if(age>=VoidWormCoreRewind.REWIND_START&&age<VoidWormCoreRewind.REWIND_END) {
            head.restoreRewindHealth(VoidWormCoreRewind.REWIND_END-age);
            if(age>VoidWormCoreRewind.REWIND_START&&age%20==4)announce(false);
        }
        if(age>=VoidWormCoreRewind.REWIND_END&&head.coreRewindClock()) {
            head.restoreRewindHealth(1);head.clearRewindClock();clearFilter();head.startFinalClose();
        }
        if(age>=VoidWormCoreRewind.RETURN_START&&!coreReturnStarted) {
            coreReturnStarted=true;coreEntity.returnTo(core);head.startFinalCoreReturn();
        }
        if(age>=VoidWormCoreRewind.END) {
            coreEntity.cancel();coreEntity=null;head.finishFinalCinematic();tickExecution();
        }
    }
    private void tickExecution() {
        if(execution==null) {
            executionRest=neck;executionRestAim=head.flightDirection();
            Vec3 forward=VoidWormRoaming.horizontal(executionRestAim,head.getYRot());
            executionRaisedAim=forward.scale(Math.cos(Math.PI/6)).add(0,.5,0);
            Vec3 base=neck.at(neck.length());
            executionRaised=neckRoute(core,forward,base.add(executionRaisedAim.scale(2048)));
            execution=new VoidWormFinalExecution(head,base,forward,executionRaised.at(executionRaised.length()),executionRaisedAim);
        }
        float age=head.finalCinematicAge(0);
        double blend=VoidWormFinalExecution.pose(age);
        blend=blend*blend*(3-2*blend);
        if(blend!=executionPose) {
            var curve=new VoidWormFlightRoute(core);
            for(double d=.25;d<VoidWormCoreLayout.CENTER_DISTANCE;d+=.25)
                curve.add(executionRest.at(d).lerp(executionRaised.at(d),blend));
            curve.add(executionRest.at(executionRest.length()).lerp(executionRaised.at(executionRaised.length()),blend));
            neck=blend==0?executionRest:blend==1?executionRaised:normalizeNeck(curve,core,core);executionPose=blend;
        }
        Vec3 position=neck.at(neck.length());
        head.webMove(executionRestAim.lerp(executionRaisedAim,blend).normalize(),0);
        head.setDeltaMovement(position.subtract(head.position()));execution.tick();
        if(head.finalCinematicStage()==3)tickBlackout();
    }
    private void tickBlackout() {
        var level=(ServerLevel)head.level();
        VoidWormHopeBlessing.grant(level);
        if(hopeStart<0)hopeStart=level.getGameTime();
        long age=level.getGameTime()-hopeStart;
        if(age>=VoidWormHopeTimeline.CONTROL_RELEASE)for(var player:level.players())
            if(player.hasEffect(com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry.OPPRESSION.get()))
                com.starfantasy.bosses.effect.OppressionMobEffect.clearAfterCinematic(player);
        if(age>=VoidWormHopeTimeline.STAGE_END){beginReward();return;}
        for(var player:level.players())if(blackoutRecipients.add(player.getUUID())||level.getGameTime()%20==0)
            sendBlackout(player,VoidWormExecutionMessage.HOPE,hopeStart);
        VoidWormSkyLease.setHope(level,age>=VoidWormHopeTimeline.SHIELD_BURST);
        if(age>=5){if(hopeStage==null)hopeStage=new VoidWormHopeStage(head,filterId,hopeStart,core);hopeStage.tick();}
    }
    private void beginReward() {
        closeHopeScene();rewardHandoff=true;
        long start=hopeStart<0?head.level().getGameTime()-700:hopeStart;
        var recipients=Set.copyOf(blackoutRecipients);
        blackoutRecipients.clear();hopeStart=-1;
        head.beginHopeReward(filterId,start,recipients);
    }
    private void sendBlackout(ServerPlayer player,int kind,long start) {
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new VoidWormExecutionMessage(filterId,head.level().dimension().location(),kind,start));
    }
    private void closeHopeScene() {
        if(hopeStage!=null){hopeStage.close();hopeStage=null;}
        if(execution!=null){execution.cancel();execution=null;}
        executionRest=null;executionRaised=null;executionPose=-1;
    }
    private void cancelExecution() {
        closeHopeScene();
        for(var uuid:blackoutRecipients) {
            var player=((ServerLevel)head.level()).getServer().getPlayerList().getPlayer(uuid);
            if(player!=null)sendBlackout(player,VoidWormExecutionMessage.CLEAR,0);
        }
        blackoutRecipients.clear();
        hopeStart=-1;
    }
    private void combat(ServerPlayer target) {
        attacks.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        long now=head.level().getGameTime();
        if(head.finalIdleAge(0)<10)return;
        if(coreEntity==null||coreEntity.isRemoved()) {
            coreEntity=new VoidWormFinalCoreEntity((ServerLevel)head.level(),head,core,target);
            head.level().addFreshEntity(coreEntity);
        }
        if(!coreEntity.ready())return;
        if(nextAttackTime<0)nextAttackTime=now;
        if(attack!=null)attack.advance();
        if(attack!=null&&attack.age(0)>=attack.duration()) {
            if(attack.kind()==VoidWormFinalAttackEntity.SWEEP&&attack.round()==3)head.startFinalClose();
            attack=null;head.finalAttack(null);nextAttack=(nextAttack+1)%6;
            nextAttackTime=now;
        }
        if(attack==null&&now>=nextAttackTime) {
            int kind=switch(nextAttack) {
                case 0 -> VoidWormFinalAttackEntity.CORE;
                case 1 -> VoidWormFinalAttackEntity.ROAR;
                case 2 -> VoidWormFinalAttackEntity.CORE_CROSS;
                default -> VoidWormFinalAttackEntity.SWEEP;
            };
            attack=new VoidWormFinalAttackEntity((ServerLevel)head.level(),head,target,kind,Math.max(1,nextAttack-2));
            attacks.add(attack);head.level().addFreshEntity(attack);head.finalAttack(attack);
            attack.advance();
        }
        head.finalAttack(attack);
    }

    public VoidWormFinalSkill(VoidWormEntity head,ServerPlayer target,boolean rewind) {
        this.head=head;
        hopeFinale=rewind&&head.isHopeRewardStage();
        Vec3 away=VoidWormRoaming.horizontal(head.position().subtract(target.position()),target.getYRot());
        anchor=VoidWormPlacement.ground((ServerLevel)head.level(),target.position().add(away.scale(ANCHOR_OFFSET)))
                .add(0,hopeFinale?ORBIT_RADIUS+20:ANCHOR_HEIGHT,0);
        normal=away.scale(-1);right=new Vec3(normal.z,0,-normal.x);
        if(rewind) {
            orbit=new VoidWormFlightRoute(anchor.add(right.scale(ORBIT_RADIUS)));
            int orbitTicks=hopeFinale?REWIND_START+VoidWormSupportTimeline.DENIA.CUT:END;
            int samples=(int)Math.ceil((orbitTicks+2)*speed()*2);
            for(int i=1;i<=samples;i++) {
                double a=i*.5/ORBIT_RADIUS;
                orbit.add(anchor.add(right.scale(ORBIT_RADIUS*Math.cos(a))).add(0,ORBIT_RADIUS*Math.sin(a),0));
            }
            approach(head.position(),orbit.at(0),orbit.forward(0));head.webPhase(REWIND_ENTRY);
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_TIME_STOP_START.get(),10F);
        }else prepareDescent(head.position());
    }
    public Vec3 anchor(){return anchor;}
    public Vec3 ground(){return ground;}
    public static float progress(float age){return Mth.clamp((age-REWIND_START)/REWIND,0,1);}
    public static float clockAlpha(float age){return Mth.clamp(age/FADE_IN,0,1)*clockScale(age);}
    public static float clockScale(float age){return 1-Mth.clamp((age-REWIND_END)/CLOSE,0,1);}
    public static float energyScale(float age){return age<REWIND_END?1-clockAlpha(age):1-clockScale(age);}
    public static float hourDegrees(float age){return 30*(1-progress(age));}
    public static float minuteDegrees(float age){return -360*progress(age);}
    private void approach(Vec3 start,Vec3 end,Vec3 tangent) {
        double handle=Math.min(48,Math.max(12,start.distanceTo(end)*.35));
        route=new VoidWormFlightRoute(start).curve(start.add(head.flightDirection().scale(handle)),end.subtract(tangent.scale(handle)),end);
        travelled=0;
    }
    private boolean fly() {
        double previous=travelled;travelled=Math.min(route.length(),travelled+speed());
        head.followWebRoute(route,previous,travelled);return travelled>=route.length()-1e-6;
    }
    private void prepareDescent(Vec3 start) {
        var level=(ServerLevel)head.level();ground=VoidWormPlacement.ground(level,anchor);
        Vec3 ringCenter=ground.subtract(normal.scale(COIL_RADIUS));
        double minimum=ground.y;
        for(int i=0;i<72;i++)minimum=Math.min(minimum,VoidWormPlacement.ground(level,ringCenter.add(Math.cos(i*Math.PI/36)*COIL_RADIUS,0,Math.sin(i*Math.PI/36)*COIL_RADIUS)).y);
        double underground=minimum-VoidWormTuning.TAIL_CLEARANCE-12;
        double startAngle=Math.PI/3;
        Vec3 radial=normal.scale(Math.cos(startAngle)).add(right.scale(Math.sin(startAngle)));
        Vec3 tangent=normal.scale(-Math.sin(startAngle)).add(right.scale(Math.cos(startAngle)));
        Vec3 entry=ringCenter.add(radial.scale(COIL_RADIUS));entry=new Vec3(entry.x,underground,entry.z);
        Vec3 tail=entry.subtract(tangent.scale(180)).add(radial.scale(30));
        orbit=new VoidWormFlightRoute(tail).curve(tail.add(tangent.scale(110)),entry.subtract(tangent.scale(35)),entry);
        int samples=(int)Math.ceil((Math.PI*2-startAngle)*COIL_RADIUS*2);
        for(int i=1;i<=samples;i++) {
            double a=startAngle+(Math.PI*2-startAngle)*i/samples;
            Vec3 point=ringCenter.add(normal.scale(Math.cos(a)*COIL_RADIUS)).add(right.scale(Math.sin(a)*COIL_RADIUS));
            orbit.add(new Vec3(point.x,underground,point.z));
        }
        approach(start,tail,orbit.forward(0));head.webPhase(FINAL_DESCEND);
    }
    private void prepareRise(Vec3 start,ServerPlayer target) {
        Vec3 tangent=route.forward(route.length());
        core=ground.add(0,VoidWormCoreLayout.VISUAL_RADIUS,0);
        neckHeading=VoidWormRoaming.horizontal(target.position().subtract(core),head.getYRot());
        neckTarget=target.getEyePosition();foldedNeck=neckRoute(core,neckHeading,neckTarget);neckRebuilds++;
        neck=new VoidWormFlightRoute(core).add(core.add(0,VoidWormCoreLayout.CENTER_DISTANCE,0));
        route=new VoidWormFlightRoute(start).curve(start.add(tangent.scale(16)),core.add(0,-16,0),core);
        for(double d=.25;d<neck.length();d+=.25)route.add(neck.at(d));
        route.add(neck.at(neck.length()));
        travelled=0;head.webPhase(FINAL_RISE);
    }
    public static VoidWormFlightRoute neckRoute(Vec3 root,Vec3 heading,Vec3 target) {
        Vec3 endpoint=root.add(heading.scale(25)).add(0,18,0);
        VoidWormFlightRoute normalized=null;
        for(int pass=0;pass<4;pass++) {
            Vec3 aim=target.subtract(endpoint).normalize();
            Vec3 tip=heading.scale(40).add(0,28,0),back=heading.scale(-18).add(0,32,0);
            var curve=new VoidWormFlightRoute(Vec3.ZERO)
                    .curve(new Vec3(0,15,0),heading.scale(-24).add(0,18,0),back)
                    .curve(heading.scale(-18).add(0,60,0),tip.subtract(aim.scale(24)),tip);
            normalized=normalizeNeck(curve,Vec3.ZERO,root);endpoint=normalized.at(normalized.length());
        }
        return normalized;
    }
    private static VoidWormFlightRoute normalizeNeck(VoidWormFlightRoute curve,Vec3 from,Vec3 root) {
        double scale=VoidWormCoreLayout.CENTER_DISTANCE/curve.length();
        var normalized=new VoidWormFlightRoute(root);
        for(double d=.25;d<curve.length();d+=.25)normalized.add(root.add(curve.at(d).subtract(from).scale(scale)));
        return normalized.add(root.add(curve.at(curve.length()).subtract(from).scale(scale)));
    }
    public int neckRebuilds(){return neckRebuilds;}
    public Vec3 corePosition(){return core;}
    private void freezeLowerBody() {
        lowerBody=new VoidWormFlightRoute(head.finalHistorySample(VoidWormTuning.TAIL_DISTANCE).position());
        for(double d=VoidWormTuning.TAIL_DISTANCE-.25;d>VoidWormCoreLayout.CENTER_DISTANCE;d-=.25)
            lowerBody.add(head.finalHistorySample(d).position());
        lowerBody.add(core);
    }
    public boolean holdsPose(){return lowerBody!=null&&(head.phase()==FINAL_RISE||head.phase()==FINAL_IDLE);}
    public VoidWormPath.Sample poseSample(double behindHead) {
        var curve=behindHead<=VoidWormCoreLayout.CENTER_DISTANCE?neck:lowerBody;
        double behind=behindHead<=VoidWormCoreLayout.CENTER_DISTANCE?behindHead:behindHead-VoidWormCoreLayout.CENTER_DISTANCE;
        double at=curve.length()-behind;
        return new VoidWormPath.Sample(curve.at(at),curve.forward(at));
    }
    private void aimNeck(ServerPlayer target) {
        boolean horizontal=head.finalCinematicStage()==1&&head.finalCinematicAge(0)>=VoidWormCoreRewind.WAIT_TICKS;
        if(horizontal&&cinematicHeading==null)cinematicHeading=VoidWormRoaming.horizontal(head.flightDirection(),head.getYRot());
        boolean sweeping=attack!=null&&attack.aiming();
        boolean adjusting=attack!=null&&attack.adjusting();
        Vec3 aimAt=sweeping?attack.aimPoint():target.getEyePosition();
        Vec3 wanted=sweeping?neckHeading:VoidWormRoaming.horizontal(target.position().subtract(core),head.getYRot());
        if(horizontal){wanted=cinematicHeading;aimAt=neck.at(neck.length()).add(cinematicHeading.scale(2048));}
        if(adjusting) {
            if(adjustingCast!=attack.getId()){adjustingCast=attack.getId();adjustFromTarget=neckTarget;adjustFromHeading=neckHeading;}
            double t=Mth.clamp((attack.age(0)-attack.hitTick()+1)/VoidWormFinalAttackEntity.SWEEP_ADJUST,0,1);t=t*t*(3-2*t);
            aimAt=adjustFromTarget.lerp(VoidWormPlacement.ground((ServerLevel)head.level(),core).add(0,.06,0),t);
            double from=Math.atan2(adjustFromHeading.z,adjustFromHeading.x);
            double turn=Mth.wrapDegrees(Math.toDegrees(Math.atan2(wanted.z,wanted.x)-from));
            double adjusted=from+Math.toRadians(turn*t);wanted=new Vec3(Math.cos(adjusted),0,Math.sin(adjusted));
        }else adjustingCast=-1;
        double angle=Math.atan2(neckHeading.z,neckHeading.x);
        double turn=Mth.wrapDegrees(Math.toDegrees(Math.atan2(wanted.z,wanted.x)-angle));
        angle+=Math.toRadians(adjusting?turn:Mth.clamp(turn,-6,6));Vec3 heading=new Vec3(Math.cos(angle),0,Math.sin(angle));
        if(heading.distanceToSqr(neckHeading)>1e-8||aimAt.distanceToSqr(neckTarget)>.0625) {
            neckHeading=heading;neckTarget=aimAt;neck=neckRoute(core,neckHeading,neckTarget);neckRebuilds++;
        }
        Vec3 position=neck.at(neck.length()),aim=horizontal?cinematicHeading:aimAt.subtract(position).normalize();
        head.webMove(aim,0);head.setDeltaMovement(position.subtract(head.position()));
    }
    private void foldNeck(ServerPlayer target) {
        ++poseTicks;
        double t=Mth.clamp((poseTicks-CORE_SETTLE_TICKS)/(double)NECK_FOLD_TICKS,0,1);t=t*t*(3-2*t);
        if(t>0) {
            var curve=new VoidWormFlightRoute(core);
            for(double d=.25;d<VoidWormCoreLayout.CENTER_DISTANCE;d+=.25)
                curve.add(core.add(0,d,0).lerp(foldedNeck.at(d),t));
            curve.add(core.add(0,VoidWormCoreLayout.CENTER_DISTANCE,0).lerp(foldedNeck.at(foldedNeck.length()),t));
            neck=normalizeNeck(curve,core,core);
        }
        if(t>=1)neck=foldedNeck;
        Vec3 at=neck.at(neck.length());head.webMove(neck.forward(neck.length()),0);head.setDeltaMovement(at.subtract(head.position()));
        if(poseTicks>=CORE_SETTLE_TICKS+NECK_FOLD_TICKS){head.webPhase(FINAL_IDLE);aimNeck(target);}
    }
    private void announce(boolean chat) {
        Vec3 center=head.coreRewindClock()?head.rewindCenter():anchor;
        Component message=Component.translatableWithFallback("message.starfantasy_bosses.void_worm.rewind","%s正在回溯时间！",head.getDisplayName())
                .withStyle(style->style.withColor(0xAADDFF));
        for(var player:((ServerLevel)head.level()).players())if(player.distanceToSqr(center)<=333*333) {
            if(chat) {
                player.sendSystemMessage(message);
                player.playNotifySound(StarFantasyLibrarySoundRegistry.TIME_STOP.get(),SoundSource.HOSTILE,1F,1F);
                long start=head.level().getGameTime()-(long)head.rewindAge(0)+REWIND_START;
                StarFantasyScreenEffects.timeStop(player,filterId,center,start,TIME_STOP_OPTIONS);
                filterRecipients.add(player.getUUID());
            }
            player.displayClientMessage(message,true);
        }
    }
    public void tick(ServerPlayer target) {
        switch(head.phase()) {
            case REWIND_ENTRY -> {
                if(fly()) {
                    route=orbit;travelled=0;head.startRewindClock(hopeFinale?anchor.add(normal.scale(14)):anchor,normal);head.webPhase(REWIND_ORBIT);
                }
            }
            case REWIND_ORBIT,REWIND_CLOSE -> {
                int age=(int)head.rewindAge(0);
                if(hopeFinale&&age>=REWIND_START){head.beginHopeFinaleSupport(anchor,normal,orbit,travelled);return;}
                fly();
                if(age>=REWIND_START&&age<REWIND_END) {
                    if(age==REWIND_START||age%20==0)announce(age==REWIND_START);
                    head.restoreRewindHealth(REWIND_END-age);
                }
                if(age>=REWIND_END&&head.phase()==REWIND_ORBIT) {
                    head.restoreRewindHealth(1);head.webPhase(REWIND_CLOSE);
                }
                if(age>=END) {
                    clearFilter();
                    head.completeRewind();prepareDescent(head.position().add(head.getDeltaMovement()));
                }
            }
            case FINAL_DESCEND -> {if(fly()){route=orbit;travelled=0;head.webPhase(FINAL_COIL);}}
            case FINAL_COIL -> {if(fly())prepareRise(head.position().add(head.getDeltaMovement()),target);}
            case FINAL_RISE -> {
                if(holdsPose())foldNeck(target);
                else if(fly()){freezeLowerBody();poseTicks=0;}
            }
            case FINAL_IDLE -> {if(head.finalCinematicStage()>0)cinematic(target);else{combat(target);aimNeck(target);}}
            default -> {}
        }
    }
    public void cancel(){
        cancelExecution();
        if(!rewardHandoff&&!hopeFinale)VoidWormSkyLease.setHope((ServerLevel)head.level(),false);
        stopAttacks();
        if(coreEntity!=null){coreEntity.cancel();coreEntity=null;}
        clearFilter();
        if(holdsPose()) {
            var history=new VoidWormFlightRoute(poseSample(VoidWormTuning.TAIL_DISTANCE).position());
            for(double d=VoidWormTuning.TAIL_DISTANCE-.25;d>0;d-=.25)history.add(poseSample(d).position());
            history.add(head.position());head.installFinalHistory(history);
        }
        head.clearRewindClock();
    }

    private void clearFilter() {
        if(head.level() instanceof ServerLevel level)for(var id:filterRecipients) {
            var player=level.getServer().getPlayerList().getPlayer(id);
            if(player!=null)StarFantasyScreenEffects.clear(player,filterId);
        }
        filterRecipients.clear();
    }
}
