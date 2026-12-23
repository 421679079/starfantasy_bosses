package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.*;
import com.starfantasy.library.api.StarFantasySkyApi;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class CreationRealmConsole {
    public static final int SKY=0,COLOR=1,CLOSE=2,LEAVE=3,GROUND=4;
    private record Session(int id,BlockPos pos){}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private static final Set<UUID> LEAVING=new HashSet<>();
    private static final Set<UUID> SYNC_NEEDED=new HashSet<>();
    private static int sequence;
    public static boolean allowed(ServerPlayer p,BlockPos pos){
        if(!p.isAlive()||p.isSpectator()||!CreationRealm.isRealm(p.level())||!CreationHaloControl.equipped(p))return false;
        Integer x=CreationRealmData.get(p.server).find(p.getUUID());
        return x!=null&&pos.equals(new BlockPos(x,65,0))&&p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64
                &&p.level().getBlockEntity(pos) instanceof DimensionManagerBlockEntity be&&be.dimension().equals(CreationRealm.KEY.location());
    }
    public static void open(ServerPlayer p,BlockPos pos){
        if(!allowed(p,pos)){
            if(!CreationHaloControl.equipped(p))p.displayClientMessage(Component.translatable("message.starfantasy_bosses.realm.ring_required").withStyle(net.minecraft.ChatFormatting.RED),true);
            return;
        }
        var session=new Session(++sequence,pos.immutable());SESSIONS.put(p.getUUID(),session);
        send(p,1,session.id());
    }
    public static void syncPersonal(ServerPlayer p){
        var s=CreationRealmData.get(p.server).settings(p.getUUID());
        StarFantasySkyApi.setSkyMode(p,CreationRealmData.librarySky(s.sky()));send(p,0,0);
    }
    private static void send(ServerPlayer p,int action,int session){
        var s=CreationRealmData.get(p.server).settings(p.getUUID());
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),new CreationConsoleStateMessage(action,session,s.sky(),s.ground(),s.beam()));
    }
    public static void request(ServerPlayer p,int sessionId,int action,int value){
        var session=SESSIONS.get(p.getUUID());if(session==null||session.id()!=sessionId)return;
        if(action==CLOSE){SESSIONS.remove(p.getUUID());LEAVING.remove(p.getUUID());return;}
        if(!allowed(p,session.pos())){close(p);return;}
        var data=CreationRealmData.get(p.server);var old=data.settings(p.getUUID());
        if(action==SKY&&value>=0&&value<CreationRealmData.SKIES.size()){
            data.settings(p.getUUID(),new CreationRealmData.Settings(value,old.ground(),old.beam()));
            StarFantasySkyApi.setSkyMode(p,CreationRealmData.librarySky(value));
            send(p,0,sessionId);
        }else if(action==GROUND&&value>=0&&value<CreationRealmData.GROUNDS.size()){
            data.settings(p.getUUID(),new CreationRealmData.Settings(old.sky(),value,old.beam()));
            send(p,0,sessionId);
        }else if(action==COLOR&&value>=0&&value<=0xFFFFFF){
            data.settings(p.getUUID(),new CreationRealmData.Settings(old.sky(),old.ground(),value));
        }else if(action==LEAVE)LEAVING.add(p.getUUID());
    }
    public static void close(ServerPlayer p){
        var session=SESSIONS.remove(p.getUUID());LEAVING.remove(p.getUUID());
        if(session!=null)send(p,2,session.id());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        for(UUID id:List.copyOf(SYNC_NEEDED)){
            SYNC_NEEDED.remove(id);var player=e.getServer().getPlayerList().getPlayer(id);
            if(player!=null&&CreationRealm.isRealm(player.level()))syncPersonal(player);
        }
        for(var entry:List.copyOf(SESSIONS.entrySet())){
            var p=e.getServer().getPlayerList().getPlayer(entry.getKey());
            if(p==null){SESSIONS.remove(entry.getKey());LEAVING.remove(entry.getKey());continue;}
            if(!allowed(p,entry.getValue().pos())){close(p);continue;}
            if(LEAVING.remove(p.getUUID())){close(p);CreationRealm.leave(p);}
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){SYNC_NEEDED.add(e.getEntity().getUUID());}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){SYNC_NEEDED.add(e.getEntity().getUUID());}
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e){SYNC_NEEDED.add(e.getEntity().getUUID());}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){SESSIONS.remove(e.getEntity().getUUID());LEAVING.remove(e.getEntity().getUUID());SYNC_NEEDED.remove(e.getEntity().getUUID());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){SESSIONS.clear();LEAVING.clear();SYNC_NEEDED.clear();sequence=0;}
    private CreationRealmConsole(){}
}
