package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormHopeTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormHopeSceneClient {
    private static VoidWormHopeSceneMessage scene;
    private static long lease;
    private static boolean released;
    public record View(Vec3 position,float yaw,float pitch){}
    public static void accept(VoidWormHopeSceneMessage message) {
        var mc=Minecraft.getInstance();
        if(mc.level==null||!message.dimension().equals(mc.level.dimension().location())||!VoidWormHopeCinematic.owns(message.id()))return;
        scene=message;lease=mc.level.getGameTime()+40;
    }
    public static VoidWormHopeSceneMessage scene() {
        var mc=Minecraft.getInstance();
        return scene!=null&&mc.level!=null&&mc.level.getGameTime()<lease&&VoidWormHopeCinematic.owns(scene.id())?scene:null;
    }
    public static float burstAge(float partial){return VoidWormHopeCinematic.age(partial)-VoidWormHopeCinematic.movieEnd()-SHIELD_HOLD;}
    public static float cameraReturnAge(float partial){return burstAge(partial)-CAMERA_DELAY;}
    public static boolean locked() {
        if(VoidWormSupportClient.locked())return true;
        var mc=Minecraft.getInstance();
        return VoidWormHopeCinematic.active()&&mc.player!=null&&mc.player.isAlive()&&!mc.player.isSpectator()
                &&cameraReturnAge(0)<CAMERA_RETURN;
    }
    public static void tick() {
        if (!BossClientConnection.isPlaying(Minecraft.getInstance())) return;
        if(locked()) {
            KeyMapping.releaseAll();
            var player=Minecraft.getInstance().player;
            player.setSprinting(false);player.setDeltaMovement(Vec3.ZERO);
        } else if(scene()!=null&&(!released||(int)VoidWormHopeCinematic.age(0)%20==0)) {
            BossClientConnection.send(new VoidWormHopeReleaseMessage(scene.id()));released=true;
        }
    }
    public static void clear(){scene=null;released=false;lease=0;KeyMapping.releaseAll();}
    public static View camera(Vec3 normal,float yaw,float pitch,float partial) {
        if(VoidWormSupportClient.locked())return VoidWormSupportClient.camera(normal,yaw,pitch,partial);
        var s=scene();if(s==null||!locked())return null;
        Vec3 outward=s.shield().subtract(s.core()).multiply(1,0,1).normalize();
        if(outward.lengthSqr()<.1)outward=new Vec3(0,0,1);
        Vec3 position=s.shield().add(outward.scale(52)).add(0,29,0);
        Vec3 focus=s.shield().add(0,8,0);
        Vec3 aim=focus.subtract(position);
        float targetYaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
        float targetPitch=(float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
        float t=Mth.clamp(cameraReturnAge(partial)/CAMERA_RETURN,0,1);t=t*t*(3-2*t);
        return new View(position.lerp(normal,t),targetYaw+Mth.wrapDegrees(yaw-targetYaw)*t,Mth.lerp(t,targetPitch,pitch));
    }
    @SubscribeEvent public static void movement(MovementInputUpdateEvent event) {
        if(!locked())return;
        var input=event.getInput();input.leftImpulse=0;input.forwardImpulse=0;
        input.up=false;input.down=false;input.left=false;input.right=false;input.jumping=false;input.shiftKeyDown=false;
    }
    @SubscribeEvent public static void interact(InputEvent.InteractionKeyMappingTriggered event){if(locked()){event.setCanceled(true);event.setSwingHand(false);}}
    @SubscribeEvent public static void scroll(InputEvent.MouseScrollingEvent event){if(locked())event.setCanceled(true);}
    @SubscribeEvent public static void hand(RenderHandEvent event){if(locked())event.setCanceled(true);}
    @SubscribeEvent public static void hud(RenderGuiOverlayEvent.Pre event) {
        if(locked()&&event.getOverlay().id().getNamespace().equals("minecraft"))event.setCanceled(true);
    }
    private VoidWormHopeSceneClient(){}
}
