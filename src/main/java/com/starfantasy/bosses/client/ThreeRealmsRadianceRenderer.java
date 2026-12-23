package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class ThreeRealmsRadianceRenderer {
    private static final ResourceLocation RAYS=StarFantasyBossesMod.id("textures/effect/three_realms_rays.png");
    private static final ResourceLocation GLOW=StarFantasyBossesMod.id("textures/effect/orbital_soft_glow.png");
    public static final float RADIUS=3;
    private static boolean blessed(Player player) {
        return player!=null&&player.isAlive()&&!player.isSpectator()&&!player.isInvisible()
                &&player.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get());
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        float partial=mc.isPaused()?mc.getFrameTime():event.getPartialTick();
        var camera=event.getCamera().getPosition();
        for(var player:mc.level.players()) {
            if(!blessed(player))continue;
            var center=player.getPosition(partial).add(0,player.getBbHeight()*.5,0);
            double distance=center.distanceToSqr(camera);
            if(distance>160*160||distance<1.5||!event.getFrustum().isVisible(player.getBoundingBox().inflate(RADIUS)))continue;
            center=center.add(center.subtract(camera).normalize().scale(.4));
            float age=player.tickCount+partial,angle=age*.025F+(player.getUUID().hashCode()&255);
            var rotation=new Quaternionf(event.getCamera().rotation()).rotateZ(angle);
            var right=new Vector3f(RADIUS,0,0).rotate(rotation);var up=new Vector3f(0,RADIUS,0).rotate(rotation);
            draw(event,center.subtract(camera),right,up,RAYS,0xFFFFFF,.88F+.08F*Mth.sin(age*.08F));
            draw(event,center.subtract(camera),right,up,GLOW,0xFFD04D,.45F+.05F*Mth.sin(age*.08F));
        }
    }
    private static void draw(RenderLevelStageEvent event,Vec3 offset,Vector3f right,Vector3f up,ResourceLocation texture,int color,float alpha) {
        var pose=event.getPoseStack();pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
        StarFantasyTranslucentWorldRenderer.defer(pose,(restored,buffers)->{
            var type=StarFantasyBossEffectRenderTypes.radiance(texture);var out=buffers.getBuffer(type);
            vertex(out,restored,-right.x-up.x,-right.y-up.y,-right.z-up.z,0,1,color,alpha);
            vertex(out,restored,right.x-up.x,right.y-up.y,right.z-up.z,1,1,color,alpha);
            vertex(out,restored,right.x+up.x,right.y+up.y,right.z+up.z,1,0,color,alpha);
            vertex(out,restored,-right.x+up.x,-right.y+up.y,-right.z+up.z,0,0,color,alpha);
            buffers.endBatch(type);
        });pose.popPose();
    }
    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int color,float alpha) {
        out.vertex(pose.last().pose(),x,y,z).uv(u,v).color((color>>16)&255,(color>>8)&255,color&255,(int)(alpha*255)).endVertex();
    }
    private ThreeRealmsRadianceRenderer(){}
}
