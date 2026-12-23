package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.*;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class CreationTransferEffects {
    private record Arrival(CreationTransferMessage message,int tick){}
    private static final Map<UUID,Arrival> ARRIVALS=new HashMap<>();
    private static long sequence;
    public static void depart(ServerPlayer p){
        if(p==null||p.isSpectator())return;
        p.serverLevel().playSound(p,p.getX(),p.getY(),p.getZ(),
                com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.CREATION_TRANSFER.get(),
                net.minecraft.sounds.SoundSource.PLAYERS,1F,1F);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(()->p),message(p,++sequence,false,0));
    }
    public static void arrive(ServerPlayer p){
        if(p==null||p.isSpectator())return;
        p.serverLevel().playSound(null,p.getX(),p.getY(),p.getZ(),
                com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.CREATION_TRANSFER.get(),
                net.minecraft.sounds.SoundSource.PLAYERS,1F,1F);
        var m=message(p,++sequence,true,0);ARRIVALS.put(p.getUUID(),new Arrival(m,p.server.getTickCount()));
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),m);
    }
    private static CreationTransferMessage message(ServerPlayer p,long token,boolean arrival,int elapsed){return new CreationTransferMessage(p.getUUID(),token,p.level().dimension().location(),p.position(),elapsed,arrival);}
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking e){
        if(!(e.getEntity() instanceof ServerPlayer viewer)||!(e.getTarget() instanceof ServerPlayer p))return;
        var a=ARRIVALS.get(p.getUUID());if(a==null)return;int elapsed=p.server.getTickCount()-a.tick;
        if(elapsed>=0&&elapsed<60&&p.level().dimension().location().equals(a.message.dimension()))
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->viewer),message(p,a.message.token(),true,elapsed));
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){if(e.phase==TickEvent.Phase.END)ARRIVALS.values().removeIf(a->e.getServer().getTickCount()-a.tick>=60);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){ARRIVALS.remove(e.getEntity().getUUID());}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){ARRIVALS.clear();sequence=0;}
    private CreationTransferEffects(){}
}
