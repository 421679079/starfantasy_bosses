package com.starfantasy.bosses.client.ruingrader;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.GraderPullMessage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class GraderPullClient {
    private record Step(LocalPlayer player,Vec3 from,Vec3 to,long started) {
        Vec3 at(long now) { return from.lerp(to,Mth.clamp((now-started)/50.0,0,1)); }
    }
    private record Frame(LocalPlayer player,Vec3 pos,double xo,double zo,double oldX,double oldZ) {}
    private static Step step;
    private static Frame frame;

    public static void accept(GraderPullMessage message) {
        var p=Minecraft.getInstance().player;
        if (p==null) return;
        long now=Util.getMillis();
        Vec3 from=new Vec3(message.fromX(),0,message.fromZ()),to=new Vec3(message.toX(),0,message.toZ());
        if (step!=null && step.player==p && step.to.distanceToSqr(from)<1) from=step.at(now);
        step=new Step(p,from,to,now);
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void begin(TickEvent.RenderTickEvent e) {
        if (e.phase!=TickEvent.Phase.START || step==null) return;
        long now=Util.getMillis();
        var p=Minecraft.getInstance().player;
        if (p!=step.player || !p.isAlive() || p.isRemoved() || now-step.started>=50
                || p.position().subtract(step.to).horizontalDistanceSqr()>1) {
            step=null;
            return;
        }
        Vec3 offset=step.at(now).subtract(step.to);
        frame=new Frame(p,p.position(),p.xo,p.zo,p.xOld,p.zOld);
        p.setPos(frame.pos.add(offset));
        p.xo+=offset.x;
        p.zo+=offset.z;
        p.xOld+=offset.x;
        p.zOld+=offset.z;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void end(TickEvent.RenderTickEvent e) {
        if (e.phase!=TickEvent.Phase.END || frame==null) return;
        var p=frame.player;
        p.setPos(frame.pos);
        p.xo=frame.xo;
        p.zo=frame.zo;
        p.xOld=frame.oldX;
        p.zOld=frame.oldZ;
        frame=null;
    }
}
