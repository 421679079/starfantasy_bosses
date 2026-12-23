package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.network.*;
import com.starfantasy.library.vfx.client.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class CreationTransferEffect {
    private static final RenderType ATLAS=StarFantasyBossEffectRenderTypes.softGlow(StarFantasyBossesMod.id("textures/effect/creation_cast/atlas.png"));
    private static final RenderType BITS=StarFantasyBossEffectRenderTypes.additivePositionColor();
    private static final int[][] REGIONS={{0,0,256,256},{256,0,256,256},{0,256,256,256},{256,256,128,128},{392,256,16,64}};
    private static final float[][] CORNERS={{-1,1},{1,1},{1,-1},{-1,-1}};
    private static final Map<UUID,Capture> CAPTURES=new LinkedHashMap<>();
    private static final Map<UUID,Fx> ARRIVALS=new LinkedHashMap<>();
    private static final List<Fx> GHOSTS=new ArrayList<>();
    private static final Map<UUID,Pending> PENDING=new LinkedHashMap<>();
    private static final Map<UUID,Seen> SEEN=new HashMap<>();
    private static ClientLevel level;private static long clock;
    private static int renderedGhosts,renderedArrivals,renderedBits,clippedVertices;
    private static boolean capturingFallback;
    private record Seen(long token,long expires){}
    private record Pending(CreationTransferMessage message,long expires){}
    private static final class Capture {final TransferPlayerMesh mesh=new TransferPlayerMesh();long expires,frame;Capture(){expires=clock+100;}}
    private static final class Fx {
        final UUID owner;final long started;final int initialAge;final boolean arrival;final TransferPlayerMesh mesh;
        Vec3 position;float bottom,top=1.9F;
        Fx(CreationTransferMessage m,TransferPlayerMesh mesh){owner=m.player();started=clock;initialAge=m.elapsed();arrival=m.arrival();position=m.position();this.mesh=mesh;bounds();}
        float age(float partial){return initialAge+clock-started+partial;}
        void bounds(){if(mesh.usable()){bottom=mesh.bottom();top=mesh.top();}}
    }
    private static void ensureLevel(){var now=Minecraft.getInstance().level;if(level!=now){level=now;CAPTURES.clear();ARRIVALS.clear();GHOSTS.clear();CreationTransferMaterials.clear();}}
    public static int arrivals(){return ARRIVALS.size();}
    public static int ghosts(){return GHOSTS.size();}
    public static int lastGhosts(){return renderedGhosts;}
    public static int lastArrivals(){return renderedArrivals;}
    public static int lastBits(){return renderedBits;}
    public static int lastClippedVertices(){return clippedVertices;}
    public static boolean hideAttachments(Entity entity){var fx=entity==null?null:ARRIVALS.get(entity.getUUID());return capturingFallback||fx!=null&&fx.age(Minecraft.getInstance().getFrameTime())<41;}
    private static boolean worldProjection(){return Math.abs(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m33())<.5F;}
    public static int capturedVertices(UUID owner){var c=CAPTURES.get(owner);return c==null?0:c.mesh.vertices();}
    public static void cast(CreationCastMessage m){
        ensureLevel();var mc=Minecraft.getInstance();
        if(level==null||mc.player==null||m.player().equals(mc.player.getUUID())||!level.dimension().location().equals(m.dimension()))return;
        if(m.action()==CreationCastMessage.START){if(CAPTURES.size()>=8&&!CAPTURES.containsKey(m.player()))CAPTURES.remove(CAPTURES.keySet().iterator().next());CAPTURES.computeIfAbsent(m.player(),id->new Capture()).expires=clock+Math.max(100L,(long)m.duration()-m.elapsed()+60);}
        else if(m.action()==CreationCastMessage.CANCEL)CAPTURES.remove(m.player());
    }
    public static void receive(CreationTransferMessage m){
        if(m==null||m.player()==null||m.dimension()==null||m.position()==null||m.elapsed()<0||m.elapsed()>=60||!Double.isFinite(m.position().lengthSqr()))return;
        ensureLevel();var mc=Minecraft.getInstance();
        if(!m.arrival()&&mc.player!=null&&m.player().equals(mc.player.getUUID()))return;
        var seen=SEEN.get(m.player());if(seen!=null&&m.token()<=seen.token)return;SEEN.put(m.player(),new Seen(m.token(),clock+200));
        if(m.arrival()){
            if(PENDING.size()>=32)PENDING.remove(PENDING.keySet().iterator().next());
            PENDING.put(m.player(),new Pending(m,clock+100));activatePending();
        }else if(level!=null&&level.dimension().location().equals(m.dimension())){
            Capture captured=CAPTURES.remove(m.player());TransferPlayerMesh mesh=captured!=null&&clock-captured.frame<10?captured.mesh:null;
            if(mesh==null||!mesh.usable())mesh=captureNow(m.player());
            if(mesh==null||!mesh.usable())return;
            if(GHOSTS.size()>=8)GHOSTS.remove(0);GHOSTS.add(new Fx(m,mesh));
        }
    }
    private static TransferPlayerMesh captureNow(UUID id){
        var mc=Minecraft.getInstance();var player=level==null?null:level.getPlayerByUUID(id);
        if(player==null||player==mc.player||player.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition())>96*96)return null;
        var mesh=new TransferPlayerMesh();var pose=new PoseStack();var renderer=mc.getEntityRenderDispatcher().getRenderer(player);
        capturingFallback=true;
        try {renderer.render(player,player.getYRot(),mc.getFrameTime(),pose,mesh.capture(pose,mc.renderBuffers().bufferSource(),false),LightTexture.FULL_BRIGHT);}
        finally {capturingFallback=false;}
        return mesh;
    }
    private static void activatePending(){
        var mc=Minecraft.getInstance();if(level==null||mc.screen instanceof ReceivingLevelScreen)return;
        var it=PENDING.values().iterator();while(it.hasNext()){
            var p=it.next();var m=p.message;if(clock>=p.expires){it.remove();continue;}
            if(!level.dimension().location().equals(m.dimension())||level.getPlayerByUUID(m.player())==null)continue;
            if(ARRIVALS.size()>=16&&!ARRIVALS.containsKey(m.player()))ARRIVALS.remove(ARRIVALS.keySet().iterator().next());
            ARRIVALS.put(m.player(),new Fx(m,new TransferPlayerMesh()));it.remove();
        }
    }
    public static void renderPlayer(EntityRenderer<Entity> renderer,Entity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        if(!(entity instanceof Player)||capturingFallback){renderer.render(entity,yaw,partial,pose,buffers,light);return;}
        ensureLevel();var fx=ARRIVALS.get(entity.getUUID());var capture=CAPTURES.get(entity.getUUID());
        if(fx!=null&&fx.age(partial)<41){
            renderer.render(entity,yaw,partial,pose,fx.mesh.capture(pose,buffers,false),light);fx.bounds();
            float progress=clamp((fx.age(partial)/20F-.4F)/1.65F),cut=fx.top+.12F-(fx.top-fx.bottom+.2F)*progress;
            if(fx.mesh.usable())fx.mesh.render(pose,buffers,cut,true,1);
            clippedVertices=fx.mesh.vertices();return;
        }
        if(capture!=null&&worldProjection()&&!StarFantasyShaderCompat.isRenderingShaderShadowPass()){
            renderer.render(entity,yaw,partial,pose,capture.mesh.capture(pose,buffers,true),light);capture.frame=clock;return;
        }
        renderer.render(entity,yaw,partial,pose,buffers,light);
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){var mc=Minecraft.getInstance();if(mc.player==null)return;var fx=ARRIVALS.get(mc.player.getUUID());if(fx!=null&&fx.age(e.getPartialTick())<41)e.setCanceled(true);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;ensureLevel();if(Minecraft.getInstance().isPaused())return;clock++;activatePending();
        CAPTURES.values().removeIf(c->clock>=c.expires);SEEN.values().removeIf(s->clock>=s.expires);
        ARRIVALS.values().removeIf(f->{var p=level==null?null:level.getPlayerByUUID(f.owner);if(p!=null)f.position=p.position();return f.age(0)>=60||p==null||!p.isAlive()||p.isSpectator();});
        GHOSTS.removeIf(f->f.age(0)>=58);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){CAPTURES.clear();ARRIVALS.clear();GHOSTS.clear();PENDING.clear();SEEN.clear();CreationTransferMaterials.clear();level=null;}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        ensureLevel();renderedGhosts=renderedArrivals=renderedBits=0;if(level==null)return;
        var camera=e.getCamera().getPosition();float partial=e.getPartialTick();double yaw=Math.toRadians(e.getCamera().getYRot());var world=level;
        var effects=new ArrayList<Fx>(GHOSTS);effects.addAll(ARRIVALS.values());
        for(var f:effects){
            var player=level.getPlayerByUUID(f.owner);Vec3 pos=f.arrival&&player!=null?player.getPosition(partial):f.position;
            if(pos.distanceToSqr(camera)>96*96||!e.getFrustum().isVisible(new AABB(pos.x-3,pos.y+f.bottom-.5,pos.z-3,pos.x+3,pos.y+Math.max(3.3,f.top+1),pos.z+3)))continue;
            StarFantasyTranslucentWorldRenderer.defer(e.getPoseStack(),(float)(pos.x-camera.x),(float)(pos.y-camera.y),(float)(pos.z-camera.z),(pose,buffers)->{
                if(Minecraft.getInstance().level!=world||f.age(0)>=(f.arrival?60:58))return;
                pose.pushPose();try{
                    pose.translate(pos.x-camera.x,pos.y-camera.y,pos.z-camera.z);float t=f.age(partial)/20F;
                    if(f.arrival){drawArrival(pose,buffers.getBuffer(ATLAS),t,yaw,pos.distanceToSqr(camera)>24*24);buffers.endBatch(ATLAS);renderedArrivals++;}
                    else {
                        float cut=f.bottom+(f.top-f.bottom)*clamp((t-.3F)/1.6F),fade=1-ease((t-1.75F)/.15F);
                        if(t<1.9F){
                            f.mesh.render(pose,type->buffers.getBuffer(CreationTransferMaterials.ghost(type)),cut,true,.5F*fade);buffers.endBatch();
                        }
                        renderedGhosts++;
                    }
                    drawBits(pose,buffers.getBuffer(BITS),f.arrival,f.bottom,f.top,t,yaw,pos.distanceToSqr(camera)>24*24);buffers.endBatch(BITS);
                }finally{pose.popPose();}
            });
        }
    }
    private static float clamp(float x){return Math.max(0,Math.min(1,x));}
    private static float ease(float x){x=clamp(x);return x*x*(3-2*x);}
    private static void drawArrival(PoseStack p,VertexConsumer v,float t,double yaw,boolean low){
        float life=1-ease((t-2.3F)/.6F),s=.06F+.94F*ease(t/.9F),o=.02F+.98F*ease((t-.1F)/1.05F);
        plane(p,v,.225F,2.25F*s,t*.13F,0,ease(t/.3F)*life);plane(p,v,.125F,2.25F*s,-t*.18F,1,ease(t/.3F)*life);plane(p,v,.025F,2.25F*o,t*.09F,2,ease((t-.15F)/.6F)*life);
        for(int i=0;i<6;i+=low?2:1){float age=t-(.27F+i*.22F),q=age/1.3F;if(q<=0||q>=1)continue;plane(p,v,.06F+2.65F*(1-q),(1.28F+.12F*(float)Math.sin(q*Math.PI))*2.25F/1.96F,t*.25F+i*.15F,3,ease(age/.12F)*(1-ease((q-.82F)/.18F))*.85F);}
        for(int i=0;i<18;i+=low?2:1){float age=t-(.3F+(i%9)*.09F),duration=1.25F+(i%4)*.1F;if(age<=0||age>=duration)continue;float q=age/duration,head=.06F+(1-q)*(2.6F+(i%3)*.2F),tail=Math.min(3.25F,head+.35F+(i%6)*.16F),a=ease(age/.13F)*(1-ease((q-.8F)/.2F))*.9F,r=1.05F+(i%5)*.12F,half=.07F+(i%4==0?.025F:0),x=r*(float)Math.cos(i*2.39996+.2),z=r*(float)Math.sin(i*2.39996+.2),dx=(float)Math.cos(yaw)*half,dz=(float)Math.sin(yaw)*half;
            vertex(p,v,x-dx,head,z-dz,4,0,0,a);vertex(p,v,x+dx,head,z+dz,4,1,0,a);vertex(p,v,x+dx,tail,z+dz,4,1,1,a);vertex(p,v,x-dx,tail,z-dz,4,0,1,a);}
    }
    private static void plane(PoseStack p,VertexConsumer v,float y,float half,float rotation,int region,float alpha){
        if(alpha<.003F)return;float c=(float)Math.cos(rotation),s=(float)Math.sin(rotation);
        vertex(p,v,(-c+s)*half,y,(-s-c)*half,region,0,0,alpha);vertex(p,v,(c+s)*half,y,(s-c)*half,region,1,0,alpha);vertex(p,v,(c-s)*half,y,(s+c)*half,region,1,1,alpha);vertex(p,v,(-c-s)*half,y,(-s+c)*half,region,0,1,alpha);
    }
    private static void vertex(PoseStack p,VertexConsumer v,float x,float y,float z,int region,int u,int vv,float alpha){int[] r=REGIONS[region];v.vertex(p.last().pose(),x,y,z).uv((r[0]+.5F+u*(r[2]-1))/512F,(r[1]+.5F+vv*(r[3]-1))/512F).color(1F,1F,1F,clamp(alpha)).endVertex();}
    public static void renderAssembly(PoseStack pose, MultiBufferSource buffers, float progress,
                                      float bottom, float height, float scale, boolean distant) {
        double yaw = Math.toRadians(Minecraft.getInstance().gameRenderer.getMainCamera().getYRot());
        pose.pushPose();
        try {
            pose.translate(0, bottom, 0);
            pose.scale(scale, height / 2.65F, scale);
            drawArrival(pose, buffers.getBuffer(ATLAS), progress * 2.9F, yaw, distant);
            drawBits(pose, buffers.getBuffer(BITS), true, 0, 2.65F, progress * 2.05F, yaw, distant);
        } finally {
            pose.popPose();
        }
    }

    private static void drawBits(PoseStack p,VertexConsumer v,boolean arrival,float bottom,float top,float t,double yaw,boolean low){
        for(int i=0;i<192;i+=low?3:1){float fraction=i/191F,y=bottom+(top-bottom)*fraction,rnd=((i*73)%101)/101F,life=.38F+rnd*.22F,land=.4F+(1-fraction)*1.65F,progress=arrival?(t-(land-life))/life:(t-(.3F+fraction*1.6F))/(.65F+rnd*.4F);
            if(progress<=0||progress>=1)continue;float spread=arrival?1-ease(progress):ease(progress),angle=i*2.399963F+spread*.2F,r=(fraction>.75F?.26F:fraction>.4F?.45F:.23F)+(.55F+rnd*.85F)*spread,x=(float)Math.cos(angle)*r,z=(float)Math.sin(angle)*r;
            y+=spread*(.22F+.18F*(float)Math.pow(Math.sin(angle),2));float size=(.028F+rnd*.037F)*(arrival?1-.45F*ease((progress-.82F)/.18F):1),a=ease(progress/.16F)*(1-ease((progress-.85F)/.15F))*.85F;
            float dx=(float)Math.cos(yaw)*size,dz=(float)Math.sin(yaw)*size;
            if(i%5==0){for(int side=0;side<3;side++)for(int sign=-1;sign<=1;sign+=2)for(var q:CORNERS){float fixed=sign*size,u=q[0]*size,w=q[1]*size;bit(p,v,x+(side==0?fixed:side==1?w:u),y+(side==1?fixed:side==2?w:u),z+(side==2?fixed:side==0?w:u),a*.65F);}}
            else {float inner=.63F;for(int j=0;j<4;j++){var a0=CORNERS[j];var b=CORNERS[(j+1)%4];bit(p,v,x+a0[0]*dx,y+a0[1]*size,z+a0[0]*dz,a);bit(p,v,x+b[0]*dx,y+b[1]*size,z+b[0]*dz,a);bit(p,v,x+b[0]*dx*inner,y+b[1]*size*inner,z+b[0]*dz*inner,a);bit(p,v,x+a0[0]*dx*inner,y+a0[1]*size*inner,z+a0[0]*dz*inner,a);}}
            renderedBits++;
        }
    }
    private static void bit(PoseStack p,VertexConsumer v,float x,float y,float z,float a){v.vertex(p.last().pose(),x,y,z).color(.56F,.9F,1,clamp(a)).endVertex();}
    private CreationTransferEffect(){}
}
