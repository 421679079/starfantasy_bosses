package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.network.CreationCastMessage;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class CreationCastEffect {
    public static final int LIFETIME=40;
    private static final ResourceLocation ATLAS=StarFantasyBossesMod.id("textures/effect/creation_cast/atlas.png");
    private static final RenderType TYPE=StarFantasyBossEffectRenderTypes.softGlow(ATLAS);
    private static final int[][] REGIONS={{0,0,256,256},{256,0,256,256},{0,256,256,256},{256,256,128,128},{392,256,16,64}};
    private static final Map<UUID,Fx> EFFECTS=new LinkedHashMap<>();
    private static ClientLevel level;
    private static long clock;
    private static int lastQuads,lastInstances;
    private static final class Fx {
        final UUID owner;final long token,started,deadline;final int initialAge,duration;
        Vec3 position;long cancelled=-1;boolean finished;
        Fx(CreationCastMessage m){owner=m.player();token=m.token();duration=m.duration();initialAge=Math.max(0,Math.min(duration,m.elapsed()));started=clock;deadline=clock+duration-initialAge;position=m.position();}
        float age(float partial){return initialAge+clock-started+partial;}
    }
    private static void ensureLevel(){var current=Minecraft.getInstance().level;if(level!=current){EFFECTS.clear();level=current;}}
    public static int activeCount(){return EFFECTS.size();}
    public static int lastRenderedQuads(){return lastQuads;}
    public static int lastRenderedInstances(){return lastInstances;}
    public static void receive(CreationCastMessage m){
        if(m==null||m.player()==null||m.dimension()==null||m.position()==null)return;
        CreationCastSounds.receive(m);
        com.starfantasy.bosses.halo.CreationCastMovement.receiveClient(Minecraft.getInstance().player,m);
        if(m.skill()==3)return;
        if(m.skill()==2){LifeRayEffect.cast(m);return;}
        CreationTransferEffect.cast(m);
        ensureLevel();if(level==null||!level.dimension().location().equals(m.dimension()))return;
        if(!Double.isFinite(m.position().x)||!Double.isFinite(m.position().y)||!Double.isFinite(m.position().z))return;
        var old=EFFECTS.get(m.player());
        if(m.action()==CreationCastMessage.START){
            if(m.elapsed()<0||m.duration()<1||m.elapsed()>=m.duration()||old!=null&&m.token()<=old.token)return;
            if(EFFECTS.size()>=128&&!EFFECTS.containsKey(m.player()))EFFECTS.remove(EFFECTS.keySet().iterator().next());
            EFFECTS.put(m.player(),new Fx(m));
        }else if(old!=null&&old.token==m.token()){
            if(m.action()==CreationCastMessage.CANCEL){if(old.cancelled<0)old.cancelled=clock;}
            else if(m.action()==CreationCastMessage.FINISH){old.finished=true;old.position=m.position();}
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;ensureLevel();if(Minecraft.getInstance().isPaused())return;clock++;
        EFFECTS.values().removeIf(f->{
            if(clock>=f.deadline||f.cancelled>=0&&clock-f.cancelled>=4)return true;
            var player=level==null?null:level.getPlayerByUUID(f.owner);
            if(!f.finished&&f.cancelled<0){
                if(player!=null&&player.isAlive())f.position=player.position();
                else if(clock-f.started>5)f.cancelled=clock;
            }
            return false;
        });
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){EFFECTS.clear();level=null;lastQuads=lastInstances=0;}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        ensureLevel();lastQuads=lastInstances=0;if(level==null||EFFECTS.isEmpty())return;
        var camera=e.getCamera().getPosition();float partial=e.getPartialTick();double yaw=Math.toRadians(e.getCamera().getYRot());
        var visible=new ArrayList<Fx>();
        for(var f:EFFECTS.values())if(clock<f.deadline&&f.position.distanceToSqr(camera)<96*96&&e.getFrustum().isVisible(new AABB(f.position.x-2.5,f.position.y,f.position.z-2.5,f.position.x+2.5,f.position.y+3.3,f.position.z+2.5)))visible.add(f);
        if(visible.isEmpty())return;
        var renderLevel=level;
        StarFantasyTranslucentWorldRenderer.defer(e.getPoseStack(),(pose,buffers)->{
            if(renderLevel==null||Minecraft.getInstance().level!=renderLevel)return;
            var v=buffers.getBuffer(TYPE);
            for(var f:visible){
                if(EFFECTS.get(f.owner)!=f||clock>=f.deadline)continue;
                var player=level==null?null:level.getPlayerByUUID(f.owner);
                Vec3 pos=!f.finished&&f.cancelled<0&&player!=null?player.getPosition(partial):f.position;
                float alpha=f.cancelled<0?1:1-ease((clock-f.cancelled+partial)/4F);
                double distance=pos.distanceToSqr(camera);int lod=distance>48*48?2:distance>24*24?1:0;
                pose.pushPose();pose.translate(pos.x-camera.x,pos.y-camera.y,pos.z-camera.z);
                draw(pose,v,f.age(partial)*2F/f.duration,alpha,lod,yaw);pose.popPose();lastInstances++;
            }
            buffers.endBatch(TYPE);
        });
    }
    private static float ease(float value){float x=Math.max(0,Math.min(1,value));return x*x*(3-2*x);}
    private static void draw(PoseStack p,VertexConsumer v,float t,float alpha,int lod,double yaw){
        float s=.06F+.94F*ease(t/1.15F),o=.02F+.98F*ease((t-.25F)/1.15F),inner=ease(t/.45F),outer=ease((t-.4F)/.7F);
        plane(p,v,.225F,2.25F*s,t*.13F,0,inner*alpha);
        plane(p,v,.125F,2.25F*s,-t*.18F,1,inner*alpha);
        plane(p,v,.025F,2.25F*o,t*.09F,2,outer*alpha);
        if(lod==2)return;
        for(int i=0;i<6;i+=lod==0?1:2){
            float age=t-(.25F+i*.29F),progress=age/1.24F;if(progress<=0||progress>=1)continue;
            float radius=(1.28F+.12F*(float)Math.sin(progress*Math.PI))*(.7F+.3F*ease(age/.18F));
            plane(p,v,.06F+2.5F*progress,radius*2.25F/1.96F,t*.25F+i*.15F,3,ease(age/.13F)*(1-ease((progress-.7F)/.3F))*alpha);
        }
        for(int i=0;i<18;i+=lod==0?1:2){
            double a=i*2.39996+.2;float r=1.05F+(i%5)*.12F,age=t-(.38F+(i%9)*.105F),life=1.15F+(i%4)*.12F;
            if(age<=0||age>=life)continue;
            float progress=age/life,head=.08F+progress*(2.6F+(i%3)*.2F),length=.35F+(i%6)*.16F,base=Math.max(0,head-length);
            float opacity=ease(age/.16F)*(1-ease((progress-.7F)/.3F))*.9F*alpha,half=.07F+(i%4==0?.025F:0);
            float x=r*(float)Math.cos(a),z=r*(float)Math.sin(a),dx=(float)Math.cos(yaw)*half,dz=(float)Math.sin(yaw)*half;
            vertex(p,v,x-dx,head,z-dz,4,0,0,opacity);vertex(p,v,x+dx,head,z+dz,4,1,0,opacity);
            vertex(p,v,x+dx,base,z+dz,4,1,1,opacity);vertex(p,v,x-dx,base,z-dz,4,0,1,opacity);lastQuads++;
        }
        float flash=(float)Math.exp(-Math.pow((t-1.93F)/.1F,2));plane(p,v,.055F,1.5F+Math.max(0,t-1.86F)*3,0,3,flash*alpha);
    }
    private static void plane(PoseStack p,VertexConsumer v,float y,float radius,float angle,int index,float alpha){
        if(alpha<.003F)return;p.pushPose();p.translate(0,y,0);p.mulPose(Axis.YP.rotation(-angle));
        vertex(p,v,-radius,0,-radius,index,0,0,alpha);vertex(p,v,radius,0,-radius,index,1,0,alpha);
        vertex(p,v,radius,0,radius,index,1,1,alpha);vertex(p,v,-radius,0,radius,index,0,1,alpha);p.popPose();lastQuads++;
    }
    private static void vertex(PoseStack p,VertexConsumer v,float x,float y,float z,int index,int u,int vv,float alpha){
        int[] r=REGIONS[index];float tu=(r[0]+.5F+u*(r[2]-1))/512F,tv=(r[1]+.5F+vv*(r[3]-1))/512F;
        v.vertex(p.last().pose(),x,y,z).uv(tu,tv).color(1F,1F,1F,Math.max(0,Math.min(1,alpha))).endVertex();
    }
    private CreationCastEffect(){}
}
