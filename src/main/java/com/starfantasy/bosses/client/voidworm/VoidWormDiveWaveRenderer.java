package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity;
import com.starfantasy.bosses.network.VoidWormDiveWaveMessage;
import com.starfantasy.bosses.util.VoidWormDiveWaveVisuals;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VoidWormDiveWaveRenderer {
    private static final ResourceLocation TEXTURE=StarFantasyBossesMod.id("textures/entity/void_worm/dive_shockwave.png");
    private static final float RED=.2F,GREEN=.62F,BLUE=1F;
    private static final double TEXTURE_RIM_RADIUS=.41;
    private static final VoidWormDiveWaveVisuals VISUALS=new VoidWormDiveWaveVisuals();
    private static final MultiBufferSource.BufferSource BUFFER=MultiBufferSource.immediate(new BufferBuilder(131072));
    private static ShaderInstance shader;
    private static ClientLevel activeLevel;
    private static long clientTicks;
    private static double frameClock;
    private VoidWormDiveWaveRenderer(){}

    @SubscribeEvent public static void registerShaders(RegisterShadersEvent event) {
        shader=null;
        try{event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("void_worm_dive_wave"),DefaultVertexFormat.POSITION_COLOR_TEX),loaded->shader=loaded);}
        catch(IOException|RuntimeException ex){StarFantasyBossesMod.LOGGER.error("Dive wave shader unavailable; using vanilla textured rendering",ex);}
    }
    public static void accept(VoidWormDiveWaveMessage message) {
        var level=Minecraft.getInstance().level;if(level==null)return;
        if(activeLevel!=level){clear();activeLevel=level;}
        VISUALS.accept(message,level.dimension().location(),frameTime(Minecraft.getInstance().getFrameTime()));
    }
    public static void clear(){VISUALS.clear();activeLevel=null;clientTicks=0;frameClock=0;}
    public static void clientTick() {
        var minecraft=Minecraft.getInstance();
        if(minecraft.level!=null&&!minecraft.isPaused())clientTicks++;
    }
    private static double frameTime(float partial) {
        frameClock=Math.max(frameClock,clientTicks+(double)partial);
        return frameClock;
    }
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var level=Minecraft.getInstance().level;
        if(level==null||activeLevel!=level){clear();return;}
        double now=frameTime(event.getPartialTick());
        var camera=event.getCamera().getPosition();
        for(var wave:VISUALS.active(level.dimension().location(),now)) {
            float age=wave.age(now);
            var offset=wave.center().subtract(camera);var pose=event.getPoseStack();
            pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
            if(StarFantasyDeferredWorldRenderer.shouldDefer())StarFantasyDeferredWorldRenderer.defer(pose,(restored,unused)->draw(age,restored));
            else draw(age,pose);
            pose.popPose();
        }
    }
    private static void draw(float age,PoseStack pose) {
        float alpha=.95F*VoidWormDiveWaveEntity.opacityAt(age);
        if(alpha<=0)return;
        RenderType type=shader==null?VoidWormRenderTypes.ALEPH.apply(TEXTURE):Types.WAVE;
        var vertices=BUFFER.getBuffer(type);var matrix=pose.last().pose();double radius=VoidWormDiveWaveEntity.radiusAt(age);
        float halfSize=(float)(radius/(2*TEXTURE_RIM_RADIUS));
        point(vertices,matrix,-halfSize,-halfSize,0,0,alpha);
        point(vertices,matrix,halfSize,-halfSize,1,0,alpha);
        point(vertices,matrix,halfSize,halfSize,1,1,alpha);
        point(vertices,matrix,-halfSize,halfSize,0,1,alpha);
        BUFFER.endBatch(type);
    }
    private static void point(VertexConsumer v,Matrix4f m,float x,float z,float u,float w,float alpha) {
        v.vertex(m,x,.06F,z).color(RED,GREEN,BLUE,alpha).uv(u,w).endVertex();
    }
    private static final class Types extends RenderType {
        private static final RenderType WAVE=create("void_worm_dive_wave",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,131072,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                        .setTextureState(new TextureStateShard(TEXTURE,true,false)).setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        private Types(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,boolean sort,Runnable setup,Runnable clear){super(name,format,mode,size,crumbling,sort,setup,clear);}
    }
}
