package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class DimensionMonitor {
    public static final int REFRESH=0,TRACK=1,START=2,CLOSE=3,RETURN=4,DESCEND=5,RELEASE=6;
    public static final int OPEN=0,LIST=1,COORDS=2,FAILED=3,CLOSED=4,ACTIVE=5,ENDED=6,PROGRESS=7;
    public static final String SAVED="StarFantasyDimensionMonitor";
    private static int sequence;
    private static final Map<UUID,Console> CONSOLES=new HashMap<>();
    private static final Map<UUID,Watch> WATCHES=new HashMap<>();
    private static final Map<UUID,Integer> REFRESH_AT=new HashMap<>();
    private static final class Console {
        final int id;final BlockPos pos;final ResourceLocation dimension;
        final Set<UUID> listed=new HashSet<>();UUID target;Vec3 start;
        Console(int id,BlockPos pos,ResourceLocation dimension){this.id=id;this.pos=pos.immutable();this.dimension=dimension;}
    }
    private static final class Watch {
        final int id;final GameType mode;Console console;int action=-1;
        Watch(Console console,GameType mode){this.id=console.id;this.console=console;this.mode=mode;}
    }
    public static boolean active(ServerPlayer p){return WATCHES.containsKey(p.getUUID())||p.getPersistentData().contains(SAVED);}
    public static boolean allowed(ServerPlayer p,BlockPos pos,ResourceLocation dimension){
        if(!p.isAlive()||p.isSpectator()||!CreationRealm.isRealm(p.level())||!CreationHaloControl.equipped(p)||dimension.equals(CreationRealm.KEY.location()))return false;
        Integer x=CreationRealmData.get(p.server).find(p.getUUID());
        return x!=null&&CreationRealm.wallSlots(x).containsKey(pos)&&p.distanceToSqr(Vec3.atCenterOf(pos))<=64
            &&p.level().getBlockEntity(pos) instanceof DimensionManagerBlockEntity be&&be.dimension().equals(dimension)&&level(p,dimension)!=null;
    }
    private static ServerLevel level(ServerPlayer p,ResourceLocation dim){return p.server.getLevel(ResourceKey.create(Registries.DIMENSION,dim));}
    public static void open(ServerPlayer p,BlockPos pos){
        if(!(p.level().getBlockEntity(pos) instanceof DimensionManagerBlockEntity be)||!allowed(p,pos,be.dimension()))return;
        CreationRealmConsole.close(p);
        var c=new Console(++sequence,pos,be.dimension());CONSOLES.put(p.getUUID(),c);
        send(p,c.id,OPEN,c.dimension,new Vec3(0,80,0),cooldown(p),playerList(p,c));
    }
    public static int cooldown(ServerPlayer p){return Math.max(0,REFRESH_AT.getOrDefault(p.getUUID(),Integer.MIN_VALUE/2)-p.server.getTickCount());}
    public static Vec3 clamp(double x,double y,double z){return new Vec3(Mth.clamp(x,-30000,30000),Mth.clamp(y,-64,320),Mth.clamp(z,-30000,30000));}
    private static void send(ServerPlayer p,int session,int action,ResourceLocation dim,Vec3 pos,int value,List<DimensionMonitorStateMessage.Entry> players){StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),new DimensionMonitorStateMessage(session,action,dim,pos.x,pos.y,pos.z,value,players));}
    private static void state(ServerPlayer p,Watch w,int action,int value){send(p,w.id,action,p.level().dimension().location(),p.position(),value,List.of());}
    private static ServerPlayer target(ServerPlayer p,Console c){var t=c.target==null?null:p.server.getPlayerList().getPlayer(c.target);return t!=null&&!t.getUUID().equals(p.getUUID())&&t.isAlive()&&t.level().dimension().location().equals(c.dimension)?t:null;}
    private static List<DimensionMonitorStateMessage.Entry> playerList(ServerPlayer p,Console c){
        var entries=p.server.getPlayerList().getPlayers().stream().filter(t->!t.getUUID().equals(p.getUUID())&&t.isAlive()&&t.level().dimension().location().equals(c.dimension)).sorted(Comparator.comparing(t->t.getGameProfile().getName(),String.CASE_INSENSITIVE_ORDER)).limit(1024).map(t->new DimensionMonitorStateMessage.Entry(t.getUUID(),t.getGameProfile().getName())).toList();
        c.listed.clear();entries.forEach(t->c.listed.add(t.id()));return entries;
    }
    private static void failed(ServerPlayer p,Console c){c.target=null;send(p,c.id,FAILED,c.dimension,Vec3.ZERO,0,List.of());}
    public static void close(ServerPlayer p){var c=CONSOLES.remove(p.getUUID());if(c!=null)send(p,c.id,CLOSED,c.dimension,Vec3.ZERO,0,List.of());}
    public static void request(ServerPlayer p,DimensionMonitorActionMessage m){
        var w=WATCHES.get(p.getUUID());
        if(w!=null){
            if(w.id!=m.session()||!p.isAlive()||!p.isSpectator()||w.action!=-1)return;
            if(m.action()==RETURN||m.action()==DESCEND){w.action=m.action();return;}
            if(m.action()==CLOSE||m.action()==RELEASE)return;
            if(!p.level().dimension().location().equals(w.console.dimension))return;
            consoleRequest(p,w.console,m);return;
        }
        var c=CONSOLES.get(p.getUUID());if(c==null||c.id!=m.session())return;
        if(m.action()==CLOSE){CONSOLES.remove(p.getUUID());return;}
        if(!allowed(p,c.pos,c.dimension)){close(p);return;}
        consoleRequest(p,c,m);
    }
    private static void consoleRequest(ServerPlayer p,Console c,DimensionMonitorActionMessage m){
        if(m.action()==REFRESH){
            if(cooldown(p)>0)return;
            REFRESH_AT.put(p.getUUID(),p.server.getTickCount()+60);
            send(p,c.id,LIST,c.dimension,Vec3.ZERO,60,playerList(p,c));
            if(c.target!=null&&target(p,c)==null)failed(p,c);
        }else if(m.action()==TRACK){
            if(m.target()==null){c.target=null;return;}
            if(!c.listed.contains(m.target())){failed(p,c);return;}
            c.target=m.target();var t=target(p,c);if(t==null)failed(p,c);else send(p,c.id,COORDS,c.dimension,t.position(),0,List.of());
        }else if(m.action()==START){
            if(Double.isFinite(m.x())&&Double.isFinite(m.y())&&Double.isFinite(m.z()))c.start=clamp(m.x(),m.y(),m.z());
            else {c.start=null;failed(p,c);}
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        for(var p:List.copyOf(e.getServer().getPlayerList().getPlayers()))tickPlayer(p);
    }
    public static void tickPlayer(ServerPlayer p){
        UUID id=p.getUUID();var w=WATCHES.get(id);
        if(w==null&&p.getPersistentData().contains(SAVED)){
            var mode=GameType.byId(p.getPersistentData().getCompound(SAVED).getInt("Mode"));
            w=new Watch(new Console(++sequence,BlockPos.ZERO,p.level().dimension().location()),mode==GameType.SPECTATOR?GameType.SURVIVAL:mode);WATCHES.put(id,w);
            if(p.isSpectator())state(p,w,ACTIVE,0);
        }
        if(w!=null){
            if(!p.isAlive()||!p.isSpectator()){end(p,w);return;}
            if(w.action!=-1){finish(p,w);return;}
            var c=w.console;
            if(!p.level().dimension().location().equals(c.dimension)){
                w.console=new Console(w.id,BlockPos.ZERO,p.level().dimension().location());
                state(p,w,ACTIVE,0);return;
            }
            if(c.target!=null&&p.server.getTickCount()%20==0){var t=target(p,c);if(t==null)failed(p,c);else send(p,c.id,COORDS,c.dimension,t.position(),0,List.of());}
            if(c.start!=null){
                Vec3 point=c.start;c.start=null;
                p.setCamera(p);p.teleportTo(p.serverLevel(),point.x,point.y,point.z,p.getYRot(),p.getXRot());p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
                state(p,w,ACTIVE,0);
            }
            return;
        }
        var c=CONSOLES.get(id);if(c==null)return;
        if(!allowed(p,c.pos,c.dimension)){close(p);return;}
        if(c.target!=null&&p.server.getTickCount()%20==0){var t=target(p,c);if(t==null)failed(p,c);else send(p,c.id,COORDS,c.dimension,t.position(),0,List.of());}
        if(c.start!=null){
            var destination=level(p,c.dimension);if(destination==null){close(p);return;}
            Vec3 point=c.start;
            var watch=new Watch(c,p.gameMode.getGameModeForPlayer());c.start=null;
            p.stopRiding();p.stopUsingItem();p.setGameMode(GameType.SPECTATOR);
            if(!p.isSpectator()){close(p);return;}
            var tag=new CompoundTag();tag.putInt("Mode",watch.mode.getId());p.getPersistentData().put(SAVED,tag);WATCHES.put(id,watch);
            p.setCamera(p);p.teleportTo(destination,point.x,point.y,point.z,p.getYRot(),p.getXRot());
            if(p.serverLevel()!=destination){
                WATCHES.remove(id);p.getPersistentData().remove(SAVED);
                p.setGameMode(watch.mode);close(p);return;
            }
            CONSOLES.remove(id);p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
            state(p,watch,ACTIVE,0);
        }
    }
    private static void end(ServerPlayer p,Watch w){WATCHES.remove(p.getUUID());p.getPersistentData().remove(SAVED);if(!CreationRealm.isRealm(p.level()))p.getPersistentData().remove(CreationRealm.RETURN);state(p,w,ENDED,0);}
    private static void finish(ServerPlayer p,Watch w){
        boolean returning=w.action==RETURN;
        p.setCamera(p);
        if(returning&&!CreationRealm.returnFromMonitor(p)){
            w.action=-1;state(p,w,ACTIVE,0);return;
        }
        WATCHES.remove(p.getUUID());p.getPersistentData().remove(SAVED);
        if(!returning)p.getPersistentData().remove(CreationRealm.RETURN);
        p.setGameMode(w.mode);p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
        CreationTransferEffects.arrive(p);
        com.starfantasy.bosses.entity.voidworm.ThreeRealmsFlight.sync(p);state(p,w,ENDED,0);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){UUID id=e.getEntity().getUUID();CONSOLES.remove(id);WATCHES.remove(id);REFRESH_AT.remove(id);}
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){WATCHES.remove(e.getEntity().getUUID());CONSOLES.remove(e.getEntity().getUUID());if(!e.isWasDeath()&&e.getOriginal().getPersistentData().contains(SAVED))e.getEntity().getPersistentData().put(SAVED,e.getOriginal().getPersistentData().get(SAVED).copy());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){CONSOLES.clear();WATCHES.clear();REFRESH_AT.clear();sequence=0;}
    private DimensionMonitor(){}
}
