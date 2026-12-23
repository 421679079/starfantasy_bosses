package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.CreationCastMovement;
import com.starfantasy.bosses.network.SeraphShieldMessage;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class SeraphShieldEffect {
    private static final Map<UUID,Fx> EFFECTS=new LinkedHashMap<>();
    private static final int[] COLORS={0x5FC2FF,0xFF7051,0xFFDA68,0xDDE5F0};
    private static ClientLevel level;
    private static int lastQuads,lastInstances,lastRearInstances,lastClearViewInstances;
    private static double now(){return CreationAnimationClock.seconds()*20;}
    private static final class Fx {
        final UUID owner;final long token;final int layers,duration;final double started;final double[] blocks;
        final double[] waves=new double[16];int remaining;double end=-1,endAge;Vec3 position;float yaw;
        Fx(SeraphShieldMessage m,double now){owner=m.player();token=m.token();layers=m.layers();duration=m.duration();
            started=now-m.age();remaining=m.remaining();position=m.position();yaw=m.yaw();blocks=new double[layers];
            Arrays.fill(blocks,Double.NaN);Arrays.fill(waves,-100000);for(int i=remaining;i<layers;i++)blocks[i]=-100000;}
        void end(double now){if(end<0){end=now;endAge=Math.min(10,Math.max(0,now-started));}}
        float deploy(double now){return (float)Math.max(0,Math.min(1,(end<0?now-started:endAge-(now-end))/10));}
        boolean expired(double now){return end>=0&&now-end>=Math.max(endAge,5.6);}
    }
    private static void ensureLevel(){var l=Minecraft.getInstance().level;if(l!=level){EFFECTS.clear();level=l;}}
    public static int activeCount(){return EFFECTS.size();}
    public static int lastRenderedQuads(){return lastQuads;}
    public static int lastRenderedInstances(){return lastInstances;}
    public static int lastRenderedRearInstances(){return lastRearInstances;}
    public static int lastClearViewInstances(){return lastClearViewInstances;}
    public static int palette(net.minecraft.world.entity.LivingEntity p){return p.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get())?2:CreationHaloClient.color(p.level().dimension());}
    public static void releaseLocal(){
        var p=Minecraft.getInstance().player;if(p==null)return;var f=EFFECTS.get(p.getUUID());if(f!=null)f.end(now());CreationCastMovement.clearClient(p);
    }
    public static void receive(SeraphShieldMessage m){
        if(m==null)return;ensureLevel();if(level==null||!level.dimension().location().equals(m.dimension())||m.layers()<1||m.layers()>64
                ||m.remaining()<0||m.remaining()>m.layers()||m.age()<0||m.duration()<0||!Double.isFinite(m.position().lengthSqr())||!Float.isFinite(m.yaw()))return;
        double now=now();var f=EFFECTS.get(m.player());
        if(m.action()==SeraphShieldMessage.START){
            if(m.duration()>0&&m.age()>=m.duration()||f!=null&&m.token()<=f.token)return;
            if(EFFECTS.size()>=128&&!EFFECTS.containsKey(m.player()))EFFECTS.remove(EFFECTS.keySet().iterator().next());
            EFFECTS.put(m.player(),new Fx(m,now));
        }else if(f!=null&&f.token==m.token()){
            if(m.action()==SeraphShieldMessage.BLOCK&&m.remaining()<f.remaining){
                for(int i=m.remaining();i<f.remaining;i++)f.blocks[i]=now;f.remaining=m.remaining();
                System.arraycopy(f.waves,1,f.waves,0,f.waves.length-1);f.waves[f.waves.length-1]=now;
                if(f.remaining==0)f.end(now);
            }else if(m.action()==SeraphShieldMessage.END)f.end(now);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;ensureLevel();double now=now();
        EFFECTS.values().removeIf(f->{
            var p=level==null?null:level.getPlayerByUUID(f.owner);
            if(f.duration>0&&now-f.started>=f.duration||p==null&&now-f.started>5||p!=null&&(!p.isAlive()||p.isSpectator()))f.end(now);
            if(p!=null){f.position=p.position();f.yaw=p.getYRot();}return f.expired(now);
        });
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){EFFECTS.clear();level=null;lastQuads=lastInstances=lastRearInstances=lastClearViewInstances=0;}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        ensureLevel();lastInstances=lastQuads=lastRearInstances=lastClearViewInstances=0;if(level==null||EFFECTS.isEmpty())return;
        double now=now();var camera=e.getCamera().getPosition();float partial=e.getPartialTick();var world=level;
        for(var f:EFFECTS.values()){
            var player=level.getPlayerByUUID(f.owner);Vec3 pos=player==null?f.position:player.getPosition(partial);
            double distance=pos.distanceToSqr(camera);if(distance>128*128||!e.getFrustum().isVisible(new AABB(pos,pos).inflate(5.5)))continue;
            float yaw=player==null?f.yaw:Mth.rotLerp(partial,player.yRotO,player.getYRot());
            boolean front=camera.subtract(pos).dot(Vec3.directionFromRotation(0,yaw))>=1.4;
            boolean clearView=player!=null&&e.getCamera().getEntity()==player&&Minecraft.getInstance().options.getCameraType().isFirstPerson();
            float lightAlpha=clearView?.22F:front?1F:.5F,faceAlpha=clearView?0F:front?.5F:.2F;
            int color=COLORS[player==null?CreationHaloClient.color(level.dimension()):palette(player)];
            int lod=distance>64*64?2:distance>24*24?1:0;float height=player==null?1.6F:player.getEyeHeight();
            var pose=e.getPoseStack();pose.pushPose();pose.translate(pos.x-camera.x,pos.y-camera.y+height,pos.z-camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));pose.translate(0,0,1.4);pose.scale(.5F,.5F,.5F);
            StarFantasyTranslucentWorldRenderer.defer(pose,(p,buffers)->{
                if(Minecraft.getInstance().level!=world||EFFECTS.get(f.owner)!=f||f.expired(now))return;
                if(!front){drawRings(p,buffers.getBuffer(SeraphShieldMaterials.LIGHT),f,now,color,lod,lightAlpha,faceAlpha);buffers.endBatch(SeraphShieldMaterials.LIGHT);lastRearInstances++;}
                if(clearView)lastClearViewInstances++;
                SeraphShieldMaterials.fabricTime((float)(now/20),ease(f.deploy(now)/.06),clearView?.14F:front?.55F:.30F,clearView);
                drawPetals(p,buffers.getBuffer(SeraphShieldMaterials.FABRIC),f,now,color,lod);buffers.endBatch(SeraphShieldMaterials.FABRIC);
                if(front){drawRings(p,buffers.getBuffer(SeraphShieldMaterials.LIGHT),f,now,color,lod,lightAlpha,faceAlpha);buffers.endBatch(SeraphShieldMaterials.LIGHT);}lastInstances++;
            });pose.popPose();
        }
    }
    static float ease(double t){t=Math.max(0,Math.min(1,t));return (float)(t*t*(3-2*t));}
    private static void vertex(PoseStack p,VertexConsumer v,double x,double y,double z,int color,float alpha){
        v.vertex(p.last().pose(),(float)x,(float)y,(float)z).color((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,Mth.clamp(alpha,0,1)).endVertex();
    }
    private static int white(int color,float amount){return Mth.lerpInt(amount,color>>16&255,255)<<16|Mth.lerpInt(amount,color>>8&255,255)<<8|Mth.lerpInt(amount,color&255,255);}
    private static final double[][] POINTS=new double[25*7][4],RIBBON_CENTERS=new double[25][3];
    private static void drawPetals(PoseStack p,VertexConsumer v,Fx f,double now,int color,int lod){
        float deploy=f.deploy(now),scale=ease(deploy);if(scale<=0)return;
        int rows=lod==0?24:12,cols=lod==0?6:4;double wave=now/20*5;
        for(int layer=lod==0?1:0;layer>=0;layer--)for(int petal=0;petal<7;petal++){
            double a=(petal+layer*.5)*Math.PI*2/7+Math.PI/2,phase=petal*1.73+layer*2,size=layer==0?1:.73;
            for(int row=0;row<=rows;row++){
                double u=(double)row/rows,breadth=Math.pow(Math.max(0,Math.sin(Math.PI*u)),.72)*(1.46+.22*u);
                double r=3.95*u*(1+.025*Math.sin(petal*2.4)),flutter=Math.sin(u*7-wave*2.7+phase)*u*u;
                double angle=a+.19*u*u+.075*Math.sin(u*4-wave*1.8+phase)*u*u;
                for(int col=0;col<=cols;col++){
                    double vv=((double)col/cols-.5)*2,across=vv*breadth*(.96+.04*Math.sin(wave*1.6+u*6+phase));
                    var point=POINTS[row*(cols+1)+col];
                    point[0]=(Math.cos(angle)*r-Math.sin(angle)*across)*scale*size;
                    point[1]=(Math.sin(angle)*r+Math.cos(angle)*across)*scale*size;
                    point[2]=(-.10-1.05*u*u+.21*flutter+.16*Math.sin(vv*2.7+u*5-wave*2+phase)*u
                            +.20*vv*vv*Math.sin(u*4-wave*1.4+phase)-layer*.22)*scale*size;
                    point[3]=guardFlash(point,f,now);
                }
            }
            fabricGrid(p,v,rows,cols,petal+7*layer,color);
        }
        drawRibbons(p,v,f,now,color,lod,scale);
    }
    private static double guardFlash(double[] point,Fx f,double now){
        double radius=Math.hypot(point[0],point[1]),flash=0;
        for(double start:f.waves){double age=(now-start)/20;if(age<0||age>=.52)continue;double d=radius-age*8.4;
            flash=Math.max(flash,(Math.exp(-Math.pow(d/.19,2))+.22*Math.exp(-Math.pow(d/.46,2)))*(1-ease((age-.40)/.12)));}
        return Math.min(1,flash);
    }
    private static void fabricGrid(PoseStack p,VertexConsumer v,int rows,int cols,int id,int color){
        for(int row=0;row<rows;row++)for(int col=0;col<cols;col++){
            fabricVertex(p,v,row,col,rows,cols,id,color);fabricVertex(p,v,row,col+1,rows,cols,id,color);
            fabricVertex(p,v,row+1,col+1,rows,cols,id,color);fabricVertex(p,v,row+1,col,rows,cols,id,color);lastQuads++;
        }
    }
    private static void fabricVertex(PoseStack p,VertexConsumer v,int row,int col,int rows,int cols,int id,int color){
        var point=POINTS[row*(cols+1)+col];
        v.vertex(p.last().pose(),(float)point[0],(float)point[1],(float)point[2])
                .color((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,(float)point[3])
                .uv((float)col/cols,id*2F+(float)row/rows).endVertex();
    }
    private static void drawRibbons(PoseStack p,VertexConsumer v,Fx f,double now,int color,int lod,float scale){
        int rows=lod==0?24:12,cols=lod==0?4:2;double wave=now/20*5;
        for(int id=0;id<(lod==0?21:14);id+=lod==2?2:1){
            boolean veil=id>=14;double phase=id*2.39996,extent=4.3+.85*(.5+.5*Math.sin(phase*1.3));
            for(int row=0;row<=rows;row++){
                double u=(double)row/rows,a=veil?(id-14+.5)*Math.PI*2/7:(id+.38)*Math.PI*2/14;
                a+=(.30+.18*Math.sin(phase))*Math.sin(u*4.4+phase)*u+.27*Math.sin(u*6.2-wave*1.6+phase)*u*u
                        +.38*u*u*Math.sin(phase+u*2);
                double r=.30+extent*u;var center=RIBBON_CENTERS[row];
                center[0]=Math.cos(a)*r;center[1]=Math.sin(a)*r;
                center[2]=-.20-1.35*u*u+.44*Math.sin(u*5.5-wave*1.3+phase)*u*u-(veil?.25:0);
            }
            for(int row=0;row<=rows;row++){
                double u=(double)row/rows;var prev=RIBBON_CENTERS[Math.max(0,row-1)];var next=RIBBON_CENTERS[Math.min(rows,row+1)];
                double tx=next[0]-prev[0],ty=next[1]-prev[1],tz=next[2]-prev[2],length=Math.sqrt(tx*tx+ty*ty+tz*tz);
                if(length<1E-8){tx=1;ty=tz=0;length=1;}tx/=length;ty/=length;tz/=length;
                double xy=Math.max(1E-8,Math.hypot(tx,ty)),twist=.70*Math.sin(u*7-now/20*6+phase)*u,cs=Math.cos(twist),sn=Math.sin(twist);
                double sx=ty/xy*cs-tx*tz/xy*sn,sy=-tx/xy*cs-ty*tz/xy*sn,sz=xy*sn;
                double width=(veil?.68:.22+.15*(.5+.5*Math.sin(phase)))*Math.pow(Math.max(0,Math.sin(Math.PI*u)),.65)*(1-.66*u);
                var center=RIBBON_CENTERS[row];
                for(int col=0;col<=cols;col++){
                    double across=((double)col/cols*2-1)*width;var point=POINTS[row*(cols+1)+col];
                    point[0]=(center[0]+sx*across)*scale;point[1]=(center[1]+sy*across)*scale;point[2]=(center[2]+sz*across)*scale;
                    point[3]=guardFlash(point,f,now);
                }
            }
            fabricGrid(p,v,rows,cols,14+id,color);
        }
    }
    private static final double[] COS=new double[97],SIN=new double[97];
    static {for(int i=0;i<=96;i++){COS[i]=Math.cos(i*Math.PI*2/96);SIN[i]=Math.sin(i*Math.PI*2/96);}}
    private static void drawRings(PoseStack p,VertexConsumer v,Fx f,double now,int color,int lod,float lightAlpha,float faceAlpha){
        int step=Math.max(lod==0?1:lod==1?2:4,f.layers>28?4:f.layers>14?2:1);float deploy=f.deploy(now);double speed=(.12+1.55*Math.sqrt(.96))/.65;
        for(int i=0;i<f.layers;i++){
            boolean spent=!Double.isNaN(f.blocks[i]);double block=spent?(now-f.blocks[i])/5.6:0;if(spent&&block>=1)continue;
            double ratio=1-.8*(f.layers==1?0:(double)i/(f.layers-1)),target=3.1*ratio,z=.12+1.55*Math.sqrt(Math.max(0,1-ratio*ratio));
            double t=spent?1:deploy,arrival=z/speed,grow=ease((t-arrival)/(1-arrival));
            double base=target*grow,radius=spent?base+(7-base)*(1-Math.pow(1-Math.max(0,block),3)):base;if(radius<.0001)continue;
            float opacity=(spent?1-ease(block):1)*lightAlpha;z=Math.min(z,t*speed);
            float face=opacity*faceAlpha*(float)Math.min(1,7D/f.layers);
            for(int j=0;j<96;j+=step){int k=j+step;
                vertex(p,v,0,0,z,color,.065F*face);vertex(p,v,COS[j]*radius,SIN[j]*radius,z,color,.12F*face);
                vertex(p,v,COS[k]*radius,SIN[k]*radius,z,color,.12F*face);vertex(p,v,0,0,z,color,.065F*face);lastQuads++;
            }
            double tube=Math.max(.016,target*.0125)*radius/target;
            torus(p,v,radius,z,tube*3.5,color,.10F*opacity,step);
            torus(p,v,radius,z,tube,white(color,.78F),.88F*opacity,step);
        }
        float strength=ease(deploy/.12)*lightAlpha*(faceAlpha==0?.15F:1F);if(strength>0){
            for(int band=0;band<8;band++){
                double inner=band*.055,outer=(band+1)*.055;float a=(float)Math.exp(-Math.pow((inner+outer)*2.1,2))*strength*.65F;
                for(int j=0;j<96;j+=step*2){int k=j+step*2;vertex(p,v,COS[j]*inner,SIN[j]*inner,.08,white(color,.85F),a);
                    vertex(p,v,COS[j]*outer,SIN[j]*outer,.08,white(color,.85F),a);vertex(p,v,COS[k]*outer,SIN[k]*outer,.08,white(color,.85F),a);
                    vertex(p,v,COS[k]*inner,SIN[k]*inner,.08,white(color,.85F),a);lastQuads++;}
            }
        }
    }
    private static void torus(PoseStack p,VertexConsumer v,double radius,double z,double tube,int color,float alpha,int step){
        for(int side=0;side<6;side++){
            double b=side*Math.PI/3,c=(side+1)*Math.PI/3,r1=radius+Math.cos(b)*tube,r2=radius+Math.cos(c)*tube;
            double z1=z+Math.sin(b)*tube,z2=z+Math.sin(c)*tube;
            for(int j=0;j<96;j+=step){int k=j+step;
                vertex(p,v,COS[j]*r1,SIN[j]*r1,z1,color,alpha);vertex(p,v,COS[k]*r1,SIN[k]*r1,z1,color,alpha);
                vertex(p,v,COS[k]*r2,SIN[k]*r2,z2,color,alpha);vertex(p,v,COS[j]*r2,SIN[j]*r2,z2,color,alpha);lastQuads++;
            }
        }
    }
    private SeraphShieldEffect(){}
}
