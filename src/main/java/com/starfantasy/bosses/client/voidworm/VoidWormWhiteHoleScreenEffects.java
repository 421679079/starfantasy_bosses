package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity;
import com.starfantasy.bosses.util.WorldScreenProjection;
import com.starfantasy.mirrorboss.client.MirrorBossPostEffectChain;
import java.io.IOException;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import static com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleSkill.*;

public final class VoidWormWhiteHoleScreenEffects {
    private static MirrorBossPostEffectChain chain;
    private static boolean failed;
    private static org.joml.Matrix4f frameView,frameProjection;
    private record Pulse(net.minecraft.world.phys.Vec3 origin,float age){}
    public static void onRenderLevel(RenderLevelStageEvent event){
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES){
            frameView=new org.joml.Matrix4f(event.getPoseStack().last().pose());
            frameProjection=new org.joml.Matrix4f(event.getProjectionMatrix());
            return;
        }
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var view=frameView;var projection=frameProjection;frameView=null;frameProjection=null;
        if(view==null||projection==null)return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        float partial=event.getPartialTick();
        var camera=event.getCamera().getPosition();
        var holes=mc.level.getEntitiesOfClass(VoidWormWhiteHoleEntity.class,mc.player.getBoundingBox().inflate(512),
                e->!e.isRemoved()&&e.age(partial)>=RIPPLE_START&&e.age(partial)<RIPPLE_START+RIPPLE_TICKS);
        var pulses=new java.util.ArrayList<Pulse>();
        for(var hole:holes)pulses.add(new Pulse(hole.position(),hole.age(partial)-RIPPLE_START));
        for(var core:mc.level.getEntitiesOfClass(VoidWormFinalCoreEntity.class,mc.player.getBoundingBox().inflate(512),e->!e.isRemoved())) {
            if(core.patrol()!=null&&core.age(partial)<RIPPLE_TICKS)pulses.add(new Pulse(core.patrol().position(0),core.age(partial)));
            float warning=core.warningRippleAge(partial);
            if(warning>=0&&warning<RIPPLE_TICKS)pulses.add(new Pulse(core.warningRipplePosition(),warning));
        }
        pulses.sort(Comparator.comparingDouble(e->e.origin().distanceToSqr(camera)));
        int rendered=0;
        for(var pulse:pulses){
            var center=WorldScreenProjection.project(pulse.origin(),camera,view,projection);
            if(center==null)continue;
            if(!ensureChain())return;
            var shader=chain.getMainShader();if(shader==null)return;
            float age=pulse.age(),progress=age/RIPPLE_TICKS;
            float t=Mth.clamp((progress-.68F)/.32F,0,1),fade=1-t*t*(3-2*t);
            shader.safeGetUniform("iResolution").set((float)mc.getWindow().getWidth(),(float)mc.getWindow().getHeight());
            shader.safeGetUniform("Center").set(center.x(),center.y());
            shader.safeGetUniform("Time").set(age/20F);
            shader.safeGetUniform("ShockScale").set(.7F);
            shader.safeGetUniform("PulseStrength").set(0F);
            shader.safeGetUniform("RingRadius").set(1.7F*.7F*progress);
            shader.safeGetUniform("RingWidth").set(.055F+.03F*.7F);
            shader.safeGetUniform("RingStrength").set(2.65F*fade);
            shader.safeGetUniform("RedRadius").set(0F);
            shader.safeGetUniform("RedFeather").set(.1F);
            shader.safeGetUniform("RedStrength").set(0F);
            chain.processAndRestore(0F);
            if(++rendered>=4)break;
        }
    }
    private static boolean ensureChain(){
        if(failed)return false;if(chain!=null)return true;
        try{chain=new MirrorBossPostEffectChain(StarFantasyBossesMod.id("shaders/post/red_shockwave.json"));return true;}
        catch(IOException|RuntimeException ex){failed=true;StarFantasyBossesMod.LOGGER.error("Failed to load white-hole ripple",ex);return false;}
    }
    public static void clear(){if(chain!=null)chain.close();chain=null;failed=false;frameView=null;frameProjection=null;}
    private VoidWormWhiteHoleScreenEffects(){}
}
