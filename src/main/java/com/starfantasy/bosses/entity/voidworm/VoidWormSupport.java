package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.*;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.ImpactAlgorithm;
import com.starfantasy.library.network.ScreenEffectMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import static com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.*;

final class VoidWormSupport {
    private final VoidWormEntity head;
    private final ServerLevel level;
    private final UUID id=UUID.randomUUID();
    private final long start;
    private final Vec3 clock,outward,center,landing;
    private final boolean deniaSupport;
    private final Timing timing;
    private final VoidWormFlightRoute orbit;
    private double travelled;
    private final List<VoidWormSupportMessage.Actor> actors=new ArrayList<>();
    private final Set<UUID> audience=new HashSet<>();
    private final VoidWormHopeReward reward;
    private int lastAge=-1;
    private boolean closed,finishing;
    VoidWormSupport(VoidWormEntity head,Vec3 center,Vec3 outward,VoidWormFlightRoute orbit,double travelled) {
        this.head=head;level=(ServerLevel)head.level();start=level.getGameTime();
        this.center=center;this.deniaSupport=head.deniaSupportActive();timing=timing(deniaSupport);
        this.outward=outward;this.orbit=orbit;this.travelled=travelled;
        clock=center.add(outward.scale(14));
        landing=VoidWormPlacement.ground(level,clock).add(outward.scale(30));
        reward=head.takeHopeReward();
        VoidWormSupportSessions.add(this);
        tick();
    }
    UUID id(){return id;}
    ServerLevel level(){return level;}
    int age(){return (int)(level.getGameTime()-start);}
    boolean finished(){return age()>=timing.END;}
    boolean finishing(){return finishing;}
    boolean bound(){return deniaSupport&&age()>=BIND;}
    VoidWormPath.Sample pose(double distance) {
        return deniaSupport&&age()>=BIND?boundPose(center,outward,distance,age()):head.finalHistorySample(distance);
    }
    void tick() {
        int age=age();
        if(closed||age==lastAge)return;
        lastAge=age;
        if(age>=timing.END||!finishing&&(head.isRemoved()||head.phase()!=VoidWormEntity.Phase.HOPE_SUPPORT)){close();return;}
        if(reward!=null) {
            reward.tick(false);
        }
        for(var p:level.players()) {
            boolean fresh=audience.add(p.getUUID());
            if(age>=0&&age<timing.POSITION&&p.isAlive()&&!p.isSpectator()&&actors.stream().noneMatch(a->a.player().equals(p.getUUID())))
                actors.add(new VoidWormSupportMessage.Actor(p.getUUID(),p.position(),p.getYRot(),p.getXRot()));
            if(age>=OPEN&&age<timing.FILTER_END&&(fresh||age==OPEN))StarFantasyScreenEffects.timeStop(p,id,clock,start+OPEN,timing.REWIND_OPTIONS);
        }
        if(age<timing.CAMERA_END&&age>=0)for(var actor:actors) {
            var p=level.getServer().getPlayerList().getPlayer(actor.player());
            if(p!=null&&p.level()==level&&p.isAlive()&&!p.isSpectator())VoidWormSupportControl.hold(p,head,id,start,actor,clock,outward,landing);
        }
        if(age==OPEN) {
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_TIME_STOP_START.get(),10);
        }
        if(deniaSupport&&age==BIND) {
            subtitle(head,id,Component.translatable("entity.starfantasy_bosses.denia"),"denia_surprise",0xFF77CE,20);
            var at=pose(0).position();
            level.playSound(null,at.x,at.y,at.z,StarFantasyBossSoundRegistry.VOID_WORM_DASH_START.get(),SoundSource.HOSTILE,15,1);
            level.playSound(null,at.x,at.y,at.z,net.minecraft.sounds.SoundEvents.END_PORTAL_SPAWN,SoundSource.HOSTILE,15,1);
            impact(at,age);
        }
        if(age==timing.FILTER_END)for(var p:level.players())StarFantasyScreenEffects.clear(p,id);
        if(age==timing.POSITION)for(var actor:actors) {
            var p=level.getServer().getPlayerList().getPlayer(actor.player());
            if(p==null||p.level()!=level||!p.isAlive()||p.isSpectator())continue;
            var at=actor.home();
            level.playSound(null,at.x,at.y,at.z,StarFantasyBossSoundRegistry.SWORD_SHOT.get(),SoundSource.PLAYERS,15,1);
        }
        if(age==timing.CLOCK_BURST) {
            impact(clock,age);
            finishing=true;head.finishHopeFinale();
            finishing=head.isHopeDying();
        }
        if(age==timing.CAMERA_END)VoidWormSupportControl.clear(level.getServer(),id);
        if(age%10==0||age==OPEN||age==timing.CUT||age==timing.CAMERA_PULL||age==timing.FLIGHT||age==timing.CLOCK_BURST||age==timing.CAMERA_END)send(false);
    }
    private void impact(Vec3 at,int age) {
        for(var p:level.players())StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),
                new ScreenEffectMessage(level.dimension().location(),id,StarFantasyScreenEffects.IMPACT,start+age,10,1,ImpactAlgorithm.HIGHLIGHT));
        StarFantasyVfx.areaImpactShake(head,at,256,0,0,20,1);
    }
    void move() {
        if(head.isDying()||closed)return;
        int age=age();
        if(age<(deniaSupport?BIND:timing.CUT)) {
            double previous=travelled;travelled=Math.min(orbit.length(),travelled+(deniaSupport?orbitStep(age):VoidWormFinalSkill.speed()));
            head.followWebRoute(orbit,previous,travelled);
        }else if(deniaSupport) {
            var sample=pose(0);head.webMove(sample.forward(),0);head.setDeltaMovement(sample.position().subtract(head.position()));
        }else {
            head.setDeltaMovement(Vec3.ZERO);
        }
    }
    static void subtitle(VoidWormEntity head,UUID id,Component speaker,String line,int color,int ticks) {
        var level=(ServerLevel)head.level();
        var text=Component.translatable("subtitle.starfantasy_bosses.void_worm.support."+line).withStyle(style->style.withColor(color));
        for(var p:level.players())StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),
                new BossSubtitleMessage(id,level.dimension().location(),speaker,text,level.getGameTime(),ticks));
    }
    private void send(boolean remove) {
        var packet=new VoidWormSupportMessage(id,level.dimension().location(),head.getId(),start,clock,outward,landing,deniaSupport,List.copyOf(actors),remove);
        for(var uuid:audience){var p=level.getServer().getPlayerList().getPlayer(uuid);if(p!=null)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),packet);}
    }
    void close() {
        if(closed)return;closed=true;
        VoidWormSupportSessions.remove(this);
        VoidWormSupportControl.clear(level.getServer(),id);send(true);
        if(reward!=null)reward.close(finishing);
        for(var uuid:audience) {var p=level.getServer().getPlayerList().getPlayer(uuid);if(p!=null){StarFantasyScreenEffects.clear(p,id);
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),new BossSubtitleMessage(id,level.dimension().location(),Component.empty(),Component.empty(),0,0));}}
    }
}
