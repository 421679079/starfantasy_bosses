package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.bosses.network.VoidWormStarfallMessage;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import java.util.LinkedHashMap;
import java.util.Random;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormStarfallRenderer {
    private static final ResourceLocation TEXTURE=StarFantasyBossesMod.id("textures/effect/void_worm_starfall.png");
    private static final MultiBufferSource.BufferSource BUFFER=MultiBufferSource.immediate(new BufferBuilder(262144));
    private static final LinkedHashMap<UUID,VoidWormStarfallMessage> SCENES=new LinkedHashMap<>();
    private static final Star[] STARS=new Star[900];
    private static ClientLevel activeLevel;
    private static ShaderInstance shader,chargeShader;
    private static final double SCALE=.8;
    private static final float CHARGE_SCALE=2F;
    private static final double FIELD_MARGIN=256;
    private record Star(double vx,double vy,double vz,double delay,double size,double phase,double weight,double life,boolean glint) {}
    static {
        Random random=new Random(0x57A2FA11L);
        for(int i=0;i<STARS.length;i++) {
            double a=random.nextDouble()*Math.PI*2,z=random.nextDouble()*2-1,radial=Math.sqrt(1-z*z);
            double speed=75+Math.pow(random.nextDouble(),.42)*235;
            STARS[i]=new Star(Math.cos(a)*radial*speed,-Math.sin(a)*radial*speed*.75+12,z*speed*.65,
                    random.nextDouble()*.16,.45+Math.pow(random.nextDouble(),3)*1.75,random.nextDouble()*Math.PI*2,
                    random.nextDouble(),7.8+random.nextDouble()*3,i%13==0);
        }
    }
    public static void accept(VoidWormStarfallMessage message) {
        var level=Minecraft.getInstance().level;
        if(level==null||!level.dimension().location().equals(message.dimension()))return;
        if(activeLevel!=level){SCENES.clear();activeLevel=level;}
        SCENES.put(message.id(),message);
        while(SCENES.size()>8)SCENES.remove(SCENES.keySet().iterator().next());
    }
    public static int activeCount(){return SCENES.size();}
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if(event.getLevel()==activeLevel){SCENES.clear();activeLevel=null;}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var mc=Minecraft.getInstance();var level=mc.level;
        if(level==null||level!=activeLevel){SCENES.clear();activeLevel=level;return;}
        double now=level.getGameTime()+event.getPartialTick();
        SCENES.values().removeIf(s->now-s.start()>=s.chargeTicks()+VoidWormTuning.STARFALL_TICKS);
        if(shader==null||chargeShader==null)return;
        var camera=event.getCamera();var right=new Vector3f(1,0,0).rotate(camera.rotation());
        var up=new Vector3f(0,1,0).rotate(camera.rotation());
        for(var scene:SCENES.values()) {
            double distance=scene.center().distanceTo(camera.getPosition());
            if(distance>VoidWormTuning.STARFALL_RENDER_DISTANCE+FIELD_MARGIN)continue;
            double age=Math.max(0,now-scene.start())/20;
            int stride=switch(mc.options.particles().get()){case ALL->1;case DECREASED->2;case MINIMAL->3;};
            if(distance>512)stride=Math.max(stride,2);
            int detail=stride;
            float fade=(float)(1-smooth((distance-VoidWormTuning.STARFALL_RENDER_DISTANCE)/FIELD_MARGIN));
            var offset=scene.center().subtract(camera.getPosition());var pose=event.getPoseStack();
            pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
            if(StarFantasyDeferredWorldRenderer.shouldDefer())
                StarFantasyDeferredWorldRenderer.defer(pose,(restored,unused)->draw(restored,age,scene.chargeTicks(),right,up,detail,fade));
            else draw(pose,age,scene.chargeTicks(),right,up,detail,fade);
            pose.popPose();
        }
    }
    public static void renderSkill(PoseStack pose,double age,int chargeTicks,Vector3f right,Vector3f up,float scale,int stride) {
        if(shader==null||chargeShader==null||age<0)return;
        pose.pushPose();pose.scale(scale,scale,scale);
        draw(pose,age,chargeTicks,right,up,Math.max(1,stride),1);
        pose.popPose();
    }
    public static double chargeRingScale(double progress){return 1-smooth(progress);}
    private static void draw(PoseStack pose,double age,int chargeTicks,Vector3f right,Vector3f up,int stride,float fade) {
        double charge=chargeTicks/20.0;
        RenderType type=age<charge?Types.CHARGE:Types.STARFALL;
        var out=BUFFER.getBuffer(type);var m=pose.last().pose();
        if(age<charge) {
            m=new Matrix4f(m).scale(CHARGE_SCALE);
            double p=age/charge,c=smooth(p),ringScale=chargeRingScale(p);
            double radius=16*ringScale;
            sprite(out,m,right,up,0,0,0,(24+20*p)/5,0,(float)(.12+.16*p)*fade,false);
            sprite(out,m,right,up,0,0,0,(7-2*c)/5,0,(float)(.25+.55*p)*fade,true);
            ring(out,m,right,up,radius,1,.13*3*ringScale,(float)(.65+.3*p)*fade);
            ring(out,m,right,up,radius,.48,.09*3*ringScale,.75F*fade);
            for(int i=0;i<80;i++) {
                Star s=STARS[i];double f=(p*1.6+s.weight)%1,r=1.25+20.75*Math.pow(1-f,1.7),a=s.phase+p*.9;
                sprite(out,m,right,up,Math.cos(a)*r,Math.sin(a)*r,Math.sin(s.phase*3)*r*.35,
                        (.18+s.size*.08)*5,0,(float)(Math.sin(f*Math.PI)*(.65+.3*p))*fade,i%9==0);
            }
        } else {
            double t=age-charge;
            if(t<2) {
                sprite(out,m,right,up,0,0,0,(30+75*(1-Math.exp(-t*7)))*SCALE,0,(float)(Math.exp(-t*4.4)*.9)*fade,false);
                sprite(out,m,right,up,0,0,0,(15+30*(1-Math.exp(-t*12)))*SCALE,0,(float)Math.exp(-t*7)*fade,true);
                for(int j=0;j<4;j++) {
                    double p=(t-j*.13)/(.9+j*.22);if(p<0||p>1)continue;
                    double r=(65+j*37)*(1-Math.pow(1-p,3))*SCALE;
                    ring(out,m,right,up,r,j==1?.46:j==3?.7:1,(.1+.2*(1-p))*(SCALE/.4),(float)((1-p)*.65)*fade);
                }
            }
            for(int i=0;i<STARS.length;i+=stride) {
                Star s=STARS[i];double u=t-s.delay;if(u<=0||u>=s.life)continue;
                double travel=(1-Math.exp(-u*1.85))/1.85,fall=Math.max(0,u-1.25);
                double drift=fall-(1-Math.exp(-fall*.8))/.8;
                double sway=(Math.sin(fall*.63+s.phase)-Math.sin(s.phase))*(3+s.weight*7)*smooth(fall);
                double x=(s.vx*travel+sway+drift*(s.weight-.5)*2.5)*SCALE;
                double y=(s.vy*travel-drift*(7+s.weight*10))*SCALE,z=s.vz*travel*SCALE;
                double alpha=smooth(u/.055)*Math.pow(1-smooth((u-s.life+2.6)/2.6),1.2);
                double twinkle=.52+.48*Math.pow(.5+.5*Math.sin(u*(2+s.weight*2)+s.phase),3);
                sprite(out,m,right,up,x,y,z,s.size*(s.glint?6:4)*SCALE,s.phase*.2,
                        (float)(alpha*(u<.8?.9:twinkle))*fade,s.glint);
            }
        }
        BUFFER.endBatch(type);
    }
    private static double smooth(double x){x=Mth.clamp(x,0,1);return x*x*(3-2*x);}
    private static void sprite(VertexConsumer out,Matrix4f m,Vector3f right,Vector3f up,double x,double y,double z,
                               double size,double angle,float alpha,boolean star) {
        if(alpha<.002F)return;
        double c=Math.cos(angle)*size,s=Math.sin(angle)*size;
        double rx=right.x*c+up.x*s,ry=right.y*c+up.y*s,rz=right.z*c+up.z*s;
        double ux=up.x*c-right.x*s,uy=up.y*c-right.y*s,uz=up.z*c-right.z*s;
        float u=star?.5F:0,v=u+.5F;
        vertex(out,m,x-rx-ux,y-ry-uy,z-rz-uz,u,1,alpha);
        vertex(out,m,x+rx-ux,y+ry-uy,z+rz-uz,v,1,alpha);
        vertex(out,m,x+rx+ux,y+ry+uy,z+rz+uz,v,0,alpha);
        vertex(out,m,x-rx+ux,y-ry+uy,z-rz+uz,u,0,alpha);
    }
    private static void ring(VertexConsumer out,Matrix4f m,Vector3f right,Vector3f up,double radius,double aspect,double width,float alpha) {
        for(int i=0;i<96;i++) {
            double a=i*Math.PI*2/96,b=(i+1)*Math.PI*2/96;
            ringPoint(out,m,right,up,a,radius-width,aspect,alpha,0);
            ringPoint(out,m,right,up,b,radius-width,aspect,alpha,0);
            ringPoint(out,m,right,up,b,radius+width,aspect,alpha,1);
            ringPoint(out,m,right,up,a,radius+width,aspect,alpha,1);
        }
    }
    private static void ringPoint(VertexConsumer out,Matrix4f m,Vector3f right,Vector3f up,double a,double radius,double aspect,float alpha,float v) {
        double x=Math.cos(a)*radius,y=Math.sin(a)*radius*aspect;
        vertex(out,m,right.x*x+up.x*y,right.y*x+up.y*y,right.z*x+up.z*y,.25F,v,alpha);
    }
    private static void vertex(VertexConsumer out,Matrix4f m,double x,double y,double z,float u,float v,float alpha) {
        out.vertex(m,(float)x,(float)y,(float)z).uv(u,v).color(1F,1F,1F,alpha).endVertex();
    }
    @Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Shaders {
        @SubscribeEvent public static void register(RegisterShadersEvent event)throws java.io.IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("void_worm_starfall"),
                    DefaultVertexFormat.POSITION_TEX_COLOR),loaded->shader=loaded);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("void_worm_charge"),
                    DefaultVertexFormat.POSITION_TEX_COLOR),loaded->chargeShader=loaded);
        }
    }
    private static final class Types extends RenderType {
        static final RenderType CHARGE=create("void_worm_charge",DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,262144,false,false,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->chargeShader)).setTextureState(new TextureStateShard(TEXTURE,true,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType STARFALL=create("void_worm_starfall",DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,262144,false,false,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->shader)).setTextureState(new TextureStateShard(TEXTURE,true,false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        private Types(String n,VertexFormat f,VertexFormat.Mode mode,int size,boolean c,boolean sort,Runnable setup,Runnable clear){super(n,f,mode,size,c,sort,setup,clear);}
    }
    private VoidWormStarfallRenderer(){}
}
