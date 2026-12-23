package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormWebArenaMessage;
import java.util.*;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormWebArena {
    private static final Map<Level,Map<UUID,Arena>> ARENAS=new java.util.concurrent.ConcurrentHashMap<>();
    private static final class Arena {
        final UUID id; final Vec3 center; final VoidWormEntity owner;
        final Set<UUID> admitted=new HashSet<>();
        Arena(UUID id,Vec3 center,VoidWormEntity owner){this.id=id;this.center=center;this.owner=owner;}
        boolean active(){return owner==null||owner.holdsWebArena()&&owner.isAlive();}
    }
    public static void open(VoidWormEntity owner,UUID id,Vec3 center) {
        var arena=new Arena(id,center,owner);
        ARENAS.computeIfAbsent(owner.level(),unused->new LinkedHashMap<>()).put(id,arena);
        for(var p:owner.level().players())if(eligible(p)&&inside(p.position(),center,VoidWormWebBoundaryEntity.RADIUS))arena.admitted.add(p.getUUID());
        broadcast(owner.level(),id,center,true);
    }
    public static void close(Level level,UUID id) {
        var arenas=ARENAS.get(level);if(arenas==null)return;
        var arena=arenas.remove(id);if(arena==null)return;
        if(arenas.isEmpty())ARENAS.remove(level);
        broadcast(level,id,arena.center,false);
    }
    public static void accept(Level level,UUID id,Vec3 center,boolean active) {
        if(!level.isClientSide)return;
        if(active)ARENAS.computeIfAbsent(level,unused->new LinkedHashMap<>()).computeIfAbsent(id,unused->new Arena(id,center,null));
        else {var arenas=ARENAS.get(level);if(arenas!=null){arenas.remove(id);if(arenas.isEmpty())ARENAS.remove(level);}}
    }
    private static void broadcast(Level level,UUID id,Vec3 center,boolean active) {
        if(!level.isClientSide)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.DIMENSION.with(level::dimension),
                new VoidWormWebArenaMessage(id,level.dimension().location(),center,active));
    }
    private static boolean eligible(Player player) {
        return player.getAbilities()!=null&&player.isAlive()&&!player.isCreative()&&!player.isSpectator()
                &&(player.level().isClientSide?player.isLocalPlayer():player instanceof ServerPlayer sp&&sp.connection!=null);
    }
    public static double playerRadius(Player player) {
        var box=player.getBoundingBox();
        return Math.max(0,VoidWormWebBoundaryEntity.RADIUS-Math.hypot(box.getXsize(),box.getZsize())*.5-.02);
    }
    private static boolean inside(Vec3 p,Vec3 center,double radius) {
        double x=p.x-center.x,z=p.z-center.z;return x*x+z*z<=radius*radius;
    }
    public static Vec3 project(Vec3 point,Vec3 center,double radius) {
        double x=point.x-center.x,z=point.z-center.z,length=Math.hypot(x,z);
        if(length<=radius+1e-7)return point;
        return new Vec3(center.x+x/length*radius,point.y,center.z+z/length*radius);
    }
    public static Vec3 constrain(Entity entity,Vec3 destination) {
        if(!(entity instanceof Player player))return destination;
        var arenas=ARENAS.get(entity.level());if(arenas==null)return destination;
        if(!eligible(player)){for(var arena:arenas.values())arena.admitted.remove(player.getUUID());return destination;}
        if(!Double.isFinite(destination.x)||!Double.isFinite(destination.y)||!Double.isFinite(destination.z))return destination;
        Vec3 result=destination;
        for(int pass=0;pass<4;pass++)for(var arena:arenas.values()) {
            if(!arena.active())continue;
            if(inside(player.position(),arena.center,VoidWormWebBoundaryEntity.RADIUS)||inside(destination,arena.center,playerRadius(player)))
                arena.admitted.add(player.getUUID());
            if(arena.admitted.contains(player.getUUID()))result=project(result,arena.center,playerRadius(player));
        }
        return result;
    }
    public static Vec3 movement(Entity entity,Vec3 movement) {
        Vec3 start=entity.position(),target=start.add(movement),end=constrain(entity,target);
        if(end.equals(target))return movement;
        trimVelocity(entity,end);
        return end.subtract(start);
    }
    public static void trimVelocity(Entity entity,Vec3 at) {
        if(!(entity instanceof Player player)||!eligible(player))return;
        var arenas=ARENAS.get(entity.level());if(arenas==null)return;
        Vec3 velocity=entity.getDeltaMovement();
        for(var arena:arenas.values())if(arena.active()&&arena.admitted.contains(player.getUUID())) {
            Vec3 normal=at.subtract(arena.center).multiply(1,0,1);
            if(normal.horizontalDistance()<playerRadius(player)-.05)continue;
            normal=normal.normalize();double outward=velocity.dot(normal);
            if(outward>0)velocity=velocity.subtract(normal.scale(outward));
        }
        if(!velocity.equals(entity.getDeltaMovement())){entity.setDeltaMovement(velocity);entity.hasImpulse=true;entity.hurtMarked=true;}
    }
    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var player=event.player;Vec3 old=player.position(),safe=constrain(player,old);
        if(!old.equals(safe)) {
            if(player instanceof ServerPlayer sp)sp.connection.teleport(safe.x,safe.y,safe.z,sp.getYRot(),sp.getXRot());
            else player.setPos(safe);
        }
        Vec3 before=player.getDeltaMovement();trimVelocity(player,player.position());
        if(player instanceof ServerPlayer sp&&!before.equals(player.getDeltaMovement()))sp.connection.send(new ClientboundSetEntityMotionPacket(player));
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event){if(event.getLevel() instanceof Level level)ARENAS.remove(level);}
    private static void forget(Player player) {for(var entry:ARENAS.entrySet())if(!entry.getKey().isClientSide)
        for(var arena:entry.getValue().values())arena.admitted.remove(player.getUUID());}
    private static void sync(ServerPlayer player) {
        var arenas=ARENAS.get(player.level());if(arenas==null)return;
        for(var arena:arenas.values())if(arena.active())StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new VoidWormWebArenaMessage(arena.id,player.level().dimension().location(),arena.center,true));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){if(event.getEntity() instanceof ServerPlayer p)sync(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event){forget(event.getEntity());if(event.getEntity() instanceof ServerPlayer p)sync(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){forget(event.getEntity());}
    private VoidWormWebArena(){}
}
