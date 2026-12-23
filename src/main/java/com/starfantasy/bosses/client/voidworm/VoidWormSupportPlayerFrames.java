package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormSupportPlayerFrames {
    private record Frame(Player player,Vec3 position,Vec3 previous,Vec3 old,Vec3 velocity,
                         float yaw,float yawOld,float pitch,float pitchOld,float body,float bodyOld,float head,float headOld) {
        Frame(Player p){this(p,p.position(),new Vec3(p.xo,p.yo,p.zo),new Vec3(p.xOld,p.yOld,p.zOld),p.getDeltaMovement(),
                p.getYRot(),p.yRotO,p.getXRot(),p.xRotO,p.yBodyRot,p.yBodyRotO,p.yHeadRot,p.yHeadRotO);}
        void restore(){
            player.setPos(position);player.xo=previous.x;player.yo=previous.y;player.zo=previous.z;
            player.setDeltaMovement(velocity);
            player.xOld=old.x;player.yOld=old.y;player.zOld=old.z;
            player.setYRot(yaw);player.yRotO=yawOld;player.setXRot(pitch);player.xRotO=pitchOld;
            player.yBodyRot=body;player.yBodyRotO=bodyOld;player.yHeadRot=head;player.yHeadRotO=headOld;
        }
    }
    private static final List<Frame> FRAMES=new ArrayList<>();
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void begin(TickEvent.RenderTickEvent event){if(event.phase==TickEvent.Phase.START)beginFrame(event.renderTickTime);}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void end(TickEvent.RenderTickEvent event){if(event.phase==TickEvent.Phase.END)endFrame();}
    public static void beginFrame(float partial) {
        endFrame();
        var mc=Minecraft.getInstance();var scene=VoidWormSupportClient.scene();
        if(scene==null||mc.level==null)return;
        double age=VoidWormSupportClient.age(mc.isPaused()?mc.getFrameTime():partial);
        if(age<scene.timing().POSITION||age>=scene.timing().CAMERA_END)return;
        for(var actor:scene.actors()) {
            var p=mc.level.getPlayerByUUID(actor.player());
            if(p==null||!p.isAlive()||p.isSpectator())continue;
            FRAMES.add(new Frame(p));
            Vec3 at=scene.timing().flight(actor.home(),scene.landing(),scene.clock(),scene.outward(),age);
            Vec3 direction=scene.timing().flight(actor.home(),scene.landing(),scene.clock(),scene.outward(),age+.1)
                    .subtract(scene.timing().flight(actor.home(),scene.landing(),scene.clock(),scene.outward(),age-.1));
            float yaw=p.getYRot(),pitch=p.getXRot();
            if(direction.lengthSqr()>1e-8){yaw=(float)Math.toDegrees(Math.atan2(-direction.x,direction.z));pitch=(float)-Math.toDegrees(Math.atan2(direction.y,direction.horizontalDistance()));}
            float turn=(float)smooth((age-scene.timing().RETURN)/(scene.timing().FLIGHT_END-scene.timing().RETURN));
            yaw+=Mth.wrapDegrees(landingYaw(scene.outward())-yaw)*turn;
            pitch=Mth.lerp(turn,pitch,0);
            if(age>=scene.timing().FLIGHT_END)pitch=landingPitch(scene.landing(),scene.clock())*(float)scene.timing().cameraReturn(age);
            p.setPos(at);p.xo=p.xOld=at.x;p.yo=p.yOld=at.y;p.zo=p.zOld=at.z;
            p.setDeltaMovement(direction.scale(5));
            p.setYRot(yaw);p.yRotO=yaw;p.setXRot(pitch);p.xRotO=pitch;
            p.yBodyRot=p.yBodyRotO=p.yHeadRot=p.yHeadRotO=yaw;
        }
    }
    public static void endFrame(){for(var frame:FRAMES)frame.restore();FRAMES.clear();}
    private VoidWormSupportPlayerFrames(){}
}
