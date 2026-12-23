package com.starfantasy.bosses.client.fleurdelys;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.library.vfx.client.ScreenPostEffect;
import com.starfantasy.library.vfx.client.WorldScreenEffectEvent;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class FleurdelysBladeDistortion {
    private static final ScreenPostEffect FILTER=new ScreenPostEffect(StarFantasyBossesMod.id("fleurdelys/blade_ripple"));
    private static float centerX,centerY,radius,strength,time;
    private static boolean active;
    static void submit(Matrix4f pose,double t,double front) {
        float power=(float)(.012*FleurdelysBladeRenderer.smooth(3.64,3.8,t)*(1-FleurdelysBladeRenderer.smooth(4.65,5.25,t)));
        if(power<=strength)return;
        Vector4f clip=new Vector4f(0,(float)FleurdelysBladeRenderer.ARM,(float)Math.min(front,75),1)
            .mul(pose).mul(RenderSystem.getModelViewMatrix()).mul(RenderSystem.getProjectionMatrix());
        if(clip.w<=0||!clip.isFinite())return;
        float x=.5f+.5f*clip.x/clip.w,y=.5f+.5f*clip.y/clip.w;
        if(x<-.3||x>1.3||y<-.3||y>1.3)return;
        centerX=x;centerY=y;strength=power;time=(float)t;radius=(float)(.03+FleurdelysBladeRenderer.smooth(3.64,5.1,t)*.6);
    }
    @SubscribeEvent public static void render(WorldScreenEffectEvent event) {
        if(strength<=.00001f){if(active){FILTER.close();active=false;}return;}
        var target=Minecraft.getInstance().getMainRenderTarget();
        active=FILTER.render(event.partialTick(),s->{
            s.safeGetUniform("Center").set(centerX,centerY);s.safeGetUniform("Radius").set(radius);
            s.safeGetUniform("Strength").set(strength);s.safeGetUniform("Time").set(time);
            s.safeGetUniform("Aspect").set(target.width/(float)Math.max(1,target.height));
        });
        strength=0;
    }
}
