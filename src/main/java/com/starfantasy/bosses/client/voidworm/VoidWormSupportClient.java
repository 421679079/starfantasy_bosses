package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.VoidWormSupportMessage;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormSupportClient {
    private static VoidWormSupportMessage scene;
    private static ClientLevel owner;
    private static long lease;
    private static VoidWormHopeSceneClient.View initial;
    private static net.minecraft.client.resources.sounds.SoundInstance voice,rewindSound;
    private static boolean voicePlayed,rewindPlayed,slashPlayed,burstPlayed;
    public static void accept(VoidWormSupportMessage message) {
        var mc=Minecraft.getInstance();
        if(owner!=mc.level)clear();
        if(mc.level==null||!message.dimension().equals(mc.level.dimension().location()))return;
        if(message.remove()){if(scene!=null&&scene.id().equals(message.id()))clear();return;}
        if(message.start()>mc.level.getGameTime()+100||mc.level.getGameTime()-message.start()>=message.timing().END)return;
        if(scene==null||!scene.id().equals(message.id())) {
            clear();voicePlayed=mc.level.getGameTime()-message.start()>BIND+10;
            rewindPlayed=mc.level.getGameTime()-message.start()>OPEN+10;
            slashPlayed=mc.level.getGameTime()-message.start()>message.timing().CUT+10;
            burstPlayed=mc.level.getGameTime()-message.start()>message.timing().CLOCK_BURST+10;
        }
        scene=message;owner=mc.level;lease=owner.getGameTime()+40;
    }
    public static Timing timing(){return scene==null?SOLO:scene.timing();}
    public static VoidWormSupportMessage scene() {
        var mc=Minecraft.getInstance();
        if(scene==null||mc.level!=owner||owner==null||owner.getGameTime()>=lease||age(0)>=timing().END)return null;
        return scene;
    }
    public static float age(float partial){return owner==null||scene==null?-1:owner.getGameTime()-scene.start()+partial;}
    public static VoidWormSupportMessage.Actor actor(UUID player) {
        var s=scene();if(s==null)return null;
        for(var actor:s.actors())if(actor.player().equals(player))return actor;return null;
    }
    public static boolean locked() {
        var mc=Minecraft.getInstance();float age=age(0);
        return scene()!=null&&mc.player!=null&&mc.player.isAlive()&&!mc.player.isSpectator()
                &&actor(mc.player.getUUID())!=null&&age>=0&&age<timing().CAMERA_END;
    }
    public static boolean flying(Entity player) {
        return player.level().isClientSide&&player.isAlive()&&actor(player.getUUID())!=null&&timing().flying(age(0));
    }
    public static Vec3 position(UUID player,float partial) {
        var a=actor(player);var s=scene();return a==null?null:timing().flight(a.home(),s.landing(),s.clock(),s.outward(),age(partial));
    }
    public static VoidWormHopeSceneClient.View camera(Vec3 normal,float yaw,float pitch,float partial) {
        if(!locked())return null;
        var s=scene();var actor=actor(Minecraft.getInstance().player.getUUID());
        if(initial==null)initial=new VoidWormHopeSceneClient.View(normal,yaw,pitch);
        double age=age(partial);
        var shot=timing().shot(actor.home(),s.landing(),s.clock(),s.outward(),age);
        Vec3 position=shot.position(),aim=shot.focus().subtract(position);
        float targetYaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
        float targetPitch=(float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
        if(age<20) {
            float t=(float)smooth(age/20);
            return new VoidWormHopeSceneClient.View(initial.position().lerp(position,t),initial.yaw()+Mth.wrapDegrees(targetYaw-initial.yaw())*t,Mth.lerp(t,initial.pitch(),targetPitch));
        }
        float t=(float)timing().cameraReturn(age);
        position=position.lerp(normal,t);
        aim=shot.focus().subtract(position);
        targetYaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
        targetPitch=(float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
        return new VoidWormHopeSceneClient.View(position,targetYaw,targetPitch);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        if(scene!=null&&scene()==null){clear();return;}
        var mc=Minecraft.getInstance();if(mc.isPaused())return;
        if(scene()!=null&&!rewindPlayed&&age(0)>=OPEN) {
            rewindPlayed=true;
            rewindSound=new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry.TIME_STOP.getId(),
                    net.minecraft.sounds.SoundSource.HOSTILE,1,1,net.minecraft.util.RandomSource.create(),false,0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true);
            mc.getSoundManager().play(rewindSound);
        }
        if(scene()!=null&&scene.deniaSupport()&&!voicePlayed&&age(0)>=BIND) {
            voicePlayed=true;
            voice=new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.VOID_WORM_END_DENIA_VOICE_1.getId(),
                    net.minecraft.sounds.SoundSource.VOICE,.7F,1,net.minecraft.util.RandomSource.create(),false,0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true);
            mc.getSoundManager().play(voice);
        }
        if(scene()!=null&&!slashPlayed&&age(0)>=timing().CUT) {
            slashPlayed=true;
            mc.getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.VOID_WORM_END_SLASH.getId(),
                    net.minecraft.sounds.SoundSource.PLAYERS,1,1,net.minecraft.util.RandomSource.create(),false,0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true));
        }
        if(scene()!=null&&!burstPlayed&&age(0)>=timing().CLOCK_BURST) {
            burstPlayed=true;
            mc.getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry.IMAGE_SHATTER.getId(),
                    net.minecraft.sounds.SoundSource.PLAYERS,1,1,net.minecraft.util.RandomSource.create(),false,0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true));
        }
        if(locked()){KeyMapping.releaseAll();var p=Minecraft.getInstance().player;p.setDeltaMovement(Vec3.ZERO);p.setSprinting(false);}
    }
    private static void clear(){
        boolean held=scene!=null&&owner!=null&&owner.getGameTime()-scene.start()>=0&&owner.getGameTime()-scene.start()<timing().CAMERA_END;
        if(voice!=null)Minecraft.getInstance().getSoundManager().stop(voice);
        if(rewindSound!=null)Minecraft.getInstance().getSoundManager().stop(rewindSound);
        voice=null;rewindSound=null;
        voicePlayed=false;rewindPlayed=false;slashPlayed=false;burstPlayed=false;scene=null;owner=null;initial=null;lease=0;
        if(held)KeyMapping.releaseAll();
    }
    private VoidWormSupportClient(){}
}
