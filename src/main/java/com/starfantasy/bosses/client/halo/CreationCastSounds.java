package com.starfantasy.bosses.client.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.CreationCastMessage;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class CreationCastSounds {
    private static final Map<UUID,CastSound> ACTIVE=new LinkedHashMap<>();
    private static ClientLevel level;
    private static long clock;
    private static void ensureLevel(){var current=Minecraft.getInstance().level;if(current!=level){clear();level=current;}}
    public static int activeCount(){return ACTIVE.size();}
    public static void receive(CreationCastMessage message){
        ensureLevel();
        if(level==null||!level.dimension().location().equals(message.dimension())||message.skill()<1||message.skill()>3)return;
        var previous=ACTIVE.get(message.player());
        if(message.action()==CreationCastMessage.START){
            if(message.elapsed()!=0||message.duration()<0||message.duration()==0&&message.skill()!=3||!Double.isFinite(message.position().lengthSqr())
                    ||previous!=null&&previous.token>=message.token())return;
            stop(message.player());
            if(ACTIVE.size()>=128)stop(ACTIVE.keySet().iterator().next());
            var sound=new CastSound(message);ACTIVE.put(message.player(),sound);Minecraft.getInstance().getSoundManager().play(sound);
        }else if(previous!=null&&previous.token==message.token())stop(message.player());
    }
    private static void stop(UUID owner){var sound=ACTIVE.remove(owner);if(sound!=null){sound.finish();Minecraft.getInstance().getSoundManager().stop(sound);}}
    public static void cancelLocal(){var player=Minecraft.getInstance().player;if(player!=null)stop(player.getUUID());}
    private static void clear(){for(var id:List.copyOf(ACTIVE.keySet()))stop(id);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;ensureLevel();if(Minecraft.getInstance().isPaused())return;clock++;
        for(var sound:List.copyOf(ACTIVE.values()))if(sound.expired())stop(sound.owner);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){clear();level=null;}
    private static final class CastSound extends AbstractTickableSoundInstance {
        final UUID owner;final long token,deadline,started;final ClientLevel world;
        CastSound(CreationCastMessage message){
            super(message.skill()==3?StarFantasyBossSoundRegistry.SHIELD_OPEN.get():message.skill()==2?StarFantasyBossSoundRegistry.LIFE_RAY_CAST.get():StarFantasyBossSoundRegistry.CREATION_REALM_CAST.get(),SoundSource.PLAYERS,RandomSource.create());
            owner=message.player();token=message.token();started=clock;deadline=clock+(message.duration()==0?Integer.MAX_VALUE:message.duration());world=level;
            volume=1F;pitch=1F;looping=false;relative=false;attenuation=Attenuation.LINEAR;
            x=message.position().x;y=message.position().y;z=message.position().z;
        }
        boolean expired(){
            if(isStopped()||Minecraft.getInstance().level!=world||clock>=deadline)return true;
            var player=world.getPlayerByUUID(owner);
            return player==null?clock-started>5:!player.isAlive()||player.isRemoved()||player.isSpectator();
        }
        @Override public void tick(){
            if(expired()){stop();return;}
            var player=world.getPlayerByUUID(owner);if(player!=null){x=player.getX();y=player.getY();z=player.getZ();}
        }
        void finish(){stop();}
    }
    private CreationCastSounds(){}
}
