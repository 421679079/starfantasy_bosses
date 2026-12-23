package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.VoidWormSupportMessage.Actor;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormSupportControl {
    private static final Map<UUID,Lock> LOCKS=new HashMap<>();
    private static final class Lock {
        final UUID session,head;final ResourceKey<Level> dimension;final long start;
        final Actor actor;final Vec3 clock,outward,landing;final boolean gravity,physics,gliding;final Timing timing;
        long expires;
        Lock(ServerPlayer p,VoidWormEntity boss,UUID session,long start,Actor actor,Vec3 clock,Vec3 outward,Vec3 landing) {
            timing=timing(boss.deniaSupportActive());
            this.session=session;head=boss.getUUID();dimension=p.level().dimension();this.start=start;
            this.actor=actor;this.clock=clock;this.outward=outward;this.landing=landing;
            gravity=p.isNoGravity();physics=p.noPhysics;gliding=p.isFallFlying();
        }
    }
    static void hold(ServerPlayer p,VoidWormEntity boss,UUID session,long start,Actor actor,Vec3 clock,Vec3 outward,Vec3 landing) {
        var lock=LOCKS.get(p.getUUID());
        if(lock==null||!lock.session.equals(session)) {
            remove(p);lock=new Lock(p,boss,session,start,actor,clock,outward,landing);LOCKS.put(p.getUUID(),lock);
            p.stopRiding();p.stopUsingItem();p.closeContainer();
        }
        lock.expires=p.level().getGameTime()+40;
    }
    private static boolean valid(ServerPlayer p,Lock lock) {
        long now=p.level().getGameTime();
        return p.isAlive()&&!p.isSpectator()&&p.level().dimension().equals(lock.dimension)&&now<lock.expires
                &&now-lock.start<lock.timing.CAMERA_END&&VoidWormSupportSessions.contains(p.serverLevel(),lock.session);
    }
    public static boolean locked(ServerPlayer p){var lock=LOCKS.get(p.getUUID());return lock!=null&&valid(p,lock);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        var lock=LOCKS.get(p.getUUID());if(lock==null)return;
        if(!valid(p,lock)){remove(p);return;}
        double age=p.level().getGameTime()-lock.start;
        Vec3 at=lock.timing.flight(lock.actor.home(),lock.landing,lock.clock,lock.outward,age),next=lock.timing.flight(lock.actor.home(),lock.landing,lock.clock,lock.outward,age+.2);
        Vec3 aim=next.subtract(at);float yaw=lock.actor.yaw(),pitch=lock.actor.pitch();
        boolean flying=lock.timing.flying(age);
        if(flying&&aim.lengthSqr()>1e-8){yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));pitch=(float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));}
        if(age>=lock.timing.RETURN){float turn=(float)smooth((age-lock.timing.RETURN)/(lock.timing.FLIGHT_END-lock.timing.RETURN));
            yaw+=net.minecraft.util.Mth.wrapDegrees(landingYaw(lock.outward)-yaw)*turn;
            pitch=net.minecraft.util.Mth.lerp(turn,pitch,0);}
        if(age>=lock.timing.FLIGHT_END)pitch=landingPitch(lock.landing,lock.clock)*(float)lock.timing.cameraReturn(age);
        p.setNoGravity(true);p.noPhysics=true;p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.setSprinting(false);
        p.connection.teleport(at.x,at.y,at.z,yaw,pitch);
        if(flying)p.startFallFlying();else p.stopFallFlying();
    }
    private static void restore(ServerPlayer p,Lock lock) {
        p.setNoGravity(lock.gravity);p.noPhysics=lock.physics;p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
        if(lock.gliding)p.startFallFlying();else p.stopFallFlying();
        if(p.isAlive()&&p.level().dimension().equals(lock.dimension)) {
            boolean landed=p.level().getGameTime()-lock.start>=lock.timing.FLIGHT_END;
            Vec3 at=landed?lock.landing:lock.actor.home();
            p.connection.teleport(at.x,at.y,at.z,landed?landingYaw(lock.outward):lock.actor.yaw(),landed?landingPitch(lock.landing,lock.clock):lock.actor.pitch());
        }
    }
    private static void remove(ServerPlayer p){var lock=LOCKS.remove(p.getUUID());if(lock!=null)restore(p,lock);}
    static void clear(net.minecraft.server.MinecraftServer server,UUID session) {
        var it=LOCKS.entrySet().iterator();
        while(it.hasNext()){var entry=it.next();if(!entry.getValue().session.equals(session))continue;
            var p=server.getPlayerList().getPlayer(entry.getKey());if(p!=null)restore(p,entry.getValue());it.remove();}
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)remove(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)remove(p);}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){LOCKS.clear();}
    private VoidWormSupportControl(){}
}
