package com.starfantasy.bosses.client.halo;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.CreationRealm;
import com.starfantasy.bosses.halo.CreationRealmData;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.opengl.GL33C.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class WanderersEndRenderer {
    private static final String ROOT="environment/wanderers_end/";
    private static Program background,mesh;
    private static int skyVao,skyVbo,meshVao,meshVbo,meshIndices;
    private static int vegetationCount,towerStart,towerCount,petalStart,petalCount;
    private static boolean failed;
    private static long frames;
    public static boolean active(ClientLevel level){return CreationRealm.isRealm(level)
            &&(CreationConsoleClient.sky==CreationRealmData.WANDERERS_END||CreationConsoleClient.ground==CreationRealmData.GROUND_SCENE);}
    public static long renderedFrames(){return frames;}
    public static boolean ready(){return mesh!=null&&!failed;}

    public static boolean render(ClientLevel level,Camera camera,Matrix4f projection,PoseStack pose,float partialTick){
        if(!active(level)||StarFantasyShaderCompat.isRenderingShaderShadowPass())return false;
        RenderSystem.assertOnRenderThread();
        boolean ground=CreationConsoleClient.ground==CreationRealmData.GROUND_SCENE;
        boolean ownSky=CreationConsoleClient.sky==CreationRealmData.WANDERERS_END;
        try(State ignored=new State()){
            if(failed)return false;
            if(ground&&!ownSky)CreationSkyReflection.update(level,partialTick);
            if(mesh==null)load(Minecraft.getInstance().getResourceManager());
            var cam=camera.getPosition();
            double anchor=Math.round(Minecraft.getInstance().player.getX()/1000D)*1000D+.5;
            Matrix4f sceneToClip=new Matrix4f(projection).mul(pose.last().pose())
                    .translate((float)(anchor-cam.x),(float)(65-cam.y),(float)(.5-cam.z))
                    .scale(1,1,-1).translate(4,0,0);
            Matrix4f clipToScene=new Matrix4f(sceneToClip).invert();
            Vector4f eye=clipToScene.transform(new Vector4f(0,0,1,0));
            float cx=eye.x/eye.w,cy=eye.y/eye.w,cz=eye.z/eye.w;
            float time=18+(float)CreationAnimationClock.seconds();
            glDisable(GL_CULL_FACE);glDisable(GL_BLEND);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);
            common(background,sceneToClip,clipToScene,cx,cy,cz,time);
            glUniform1f(background.at("uGround"),ground?1:0);
            glBindVertexArray(skyVao);glDrawArrays(GL_TRIANGLES,0,3);
            if(ground){
            common(mesh,sceneToClip,clipToScene,cx,cy,cz,time);glBindVertexArray(meshVao);
            glEnable(GL_BLEND);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);
            glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
            glDepthFunc(GL_ALWAYS);glDepthMask(false);batch(2,towerStart,towerCount);
            glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_BLEND);
            batch(0,0,vegetationCount);batch(1,towerStart,towerCount);batch(3,petalStart,petalCount);
            }
            frames++;return true;
        }catch(IOException|RuntimeException ex){
            failed=true;LogUtils.getLogger().error("Unable to render Wanderer's End realm preset",ex);return false;
        }
    }
    private static void common(Program p,Matrix4f matrix,Matrix4f inverse,float x,float y,float z,float time){
        glUseProgram(p.id);
        try(var stack=MemoryStack.stackPush()){
            var viewport=stack.mallocInt(4);glGetIntegerv(GL_VIEWPORT,viewport);
            glUniform4f(p.at("uViewport"),viewport.get(0),viewport.get(1),viewport.get(2),viewport.get(3));
            glUniform2f(p.at("uResolution"),viewport.get(2),viewport.get(3));
            glUniformMatrix4fv(p.at("uSceneToClip"),false,matrix.get(stack.mallocFloat(16)));
            glUniformMatrix4fv(p.at("uClipToScene"),false,inverse.get(stack.mallocFloat(16)));
        }
        glUniform3f(p.at("uCamera"),x,y,z);glUniform1f(p.at("uTime"),time);
        glUniform1f(p.at("uWind"),1);glUniform1f(p.at("uAurora"),1.8F);glUniform1f(p.at("uNight"),0);
        glUniform1f(p.at("uOwnSky"),CreationConsoleClient.sky==CreationRealmData.WANDERERS_END?1:0);
        glUniform1i(p.at("uSkyReflection"),0);
        glBindTexture(GL_TEXTURE_CUBE_MAP,CreationSkyReflection.texture());
    }
    private static void batch(float pass,int first,int count){glUniform1f(mesh.at("uPass"),pass);glDrawElements(GL_TRIANGLES,count,GL_UNSIGNED_INT,first*4L);}
    private static InputStream open(ResourceManager resources,String file)throws IOException{return resources.open(StarFantasyBossesMod.id(ROOT+file));}
    private static String text(ResourceManager resources,String file)throws IOException{try(var in=open(resources,file)){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
    private static void load(ResourceManager resources)throws IOException{
        background=new Program(text(resources,"background.vsh"),text(resources,"background.fsh"));
        mesh=new Program(text(resources,"mesh.vsh"),text(resources,"mesh.fsh"));
        JsonObject metadata=JsonParser.parseString(text(resources,"scene.json")).getAsJsonObject();
        int vertices=metadata.get("vertexCount").getAsInt(),indices=metadata.get("indexCount").getAsInt();
        if(vertices<1||vertices>3_000_000||indices<1||indices>3_000_000||metadata.get("stride").getAsInt()!=36)throw new IOException("Invalid scene mesh size");
        vegetationCount=metadata.get("vegetationCount").getAsInt();towerStart=metadata.get("towerStart").getAsInt();
        towerCount=metadata.get("towerCount").getAsInt();petalStart=metadata.get("petalStart").getAsInt();petalCount=metadata.get("petalCount").getAsInt();
        if(vegetationCount!=towerStart||towerStart+towerCount!=petalStart||petalStart+petalCount!=indices)throw new IOException("Invalid scene mesh ranges");
        skyVao=glGenVertexArrays();skyVbo=glGenBuffers();glBindVertexArray(skyVao);glBindBuffer(GL_ARRAY_BUFFER,skyVbo);
        glBufferData(GL_ARRAY_BUFFER,new float[]{-1,-1,3,-1,-1,3},GL_STATIC_DRAW);
        glEnableVertexAttribArray(0);glVertexAttribPointer(0,2,GL_FLOAT,false,8,0);
        meshVao=glGenVertexArrays();meshVbo=glGenBuffers();glBindVertexArray(meshVao);glBindBuffer(GL_ARRAY_BUFFER,meshVbo);
        var bytes=MemoryUtil.memAlloc(vertices*36+indices*4);
        try(var in=new GZIPInputStream(open(resources,"scene.bin.gz"))){
            byte[] chunk=new byte[65536];int n;
            while((n=in.read(chunk))!=-1){if(n>bytes.remaining())throw new IOException("Oversized scene mesh");bytes.put(chunk,0,n);}
            if(bytes.hasRemaining())throw new IOException("Truncated scene mesh");bytes.flip();bytes.limit(vertices*36);glBufferData(GL_ARRAY_BUFFER,bytes,GL_STATIC_DRAW);
            bytes.limit(bytes.capacity());bytes.position(vertices*36);
            meshIndices=glGenBuffers();glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,meshIndices);glBufferData(GL_ELEMENT_ARRAY_BUFFER,bytes,GL_STATIC_DRAW);
        }finally{MemoryUtil.memFree(bytes);}
        for(int i=0;i<3;i++){glEnableVertexAttribArray(i);glVertexAttribPointer(i,3,GL_FLOAT,false,36,i*12L);}
    }
    public static void clear(){
        RenderSystem.assertOnRenderThread();
        CreationSkyReflection.clear();
        if(background!=null)background.close();if(mesh!=null)mesh.close();background=mesh=null;
        if(skyVao!=0)glDeleteVertexArrays(skyVao);if(meshVao!=0)glDeleteVertexArrays(meshVao);
        if(skyVbo!=0)glDeleteBuffers(skyVbo);if(meshVbo!=0)glDeleteBuffers(meshVbo);
        if(meshIndices!=0)glDeleteBuffers(meshIndices);
        skyVao=skyVbo=meshVao=meshVbo=meshIndices=0;failed=false;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase==TickEvent.Phase.END&&!active(Minecraft.getInstance().level)&&(mesh!=null||failed))clear();
    }
    @Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Resources {
        @SubscribeEvent public static void reload(RegisterShadersEvent e){clear();}
    }
    private static final class Program implements AutoCloseable {
        final int id;final Map<String,Integer> uniforms=new HashMap<>();
        Program(String vertex,String fragment){
            int vs=0,fs=0,p=0;
            try{
                vs=compile(GL_VERTEX_SHADER,vertex);fs=compile(GL_FRAGMENT_SHADER,fragment);p=glCreateProgram();
                glAttachShader(p,vs);glAttachShader(p,fs);glBindAttribLocation(p,0,"aPosition");glBindAttribLocation(p,1,"aColor");glBindAttribLocation(p,2,"aInfo");
                glLinkProgram(p);if(glGetProgrami(p,GL_LINK_STATUS)==GL_FALSE)throw new IllegalStateException(glGetProgramInfoLog(p));id=p;
            }catch(RuntimeException e){if(p!=0)glDeleteProgram(p);throw e;}
            finally{if(vs!=0)glDeleteShader(vs);if(fs!=0)glDeleteShader(fs);}
        }
        private static int compile(int type,String source){int id=glCreateShader(type);glShaderSource(id,source);glCompileShader(id);if(glGetShaderi(id,GL_COMPILE_STATUS)==GL_FALSE){String log=glGetShaderInfoLog(id);glDeleteShader(id);throw new IllegalStateException(log);}return id;}
        int at(String name){return uniforms.computeIfAbsent(name,k->glGetUniformLocation(id,k));}
        public void close(){glDeleteProgram(id);}
    }
    private static final class State implements AutoCloseable {
        final int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING),vbo=glGetInteger(GL_ARRAY_BUFFER_BINDING);
        final int activeTexture=glGetInteger(GL_ACTIVE_TEXTURE),cube;
        State(){glActiveTexture(GL_TEXTURE0);cube=glGetInteger(GL_TEXTURE_BINDING_CUBE_MAP);}
        final boolean cull=glIsEnabled(GL_CULL_FACE),blend=glIsEnabled(GL_BLEND),depth=glIsEnabled(GL_DEPTH_TEST),write=glGetBoolean(GL_DEPTH_WRITEMASK);
        final int function=glGetInteger(GL_DEPTH_FUNC),src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB),srcA=glGetInteger(GL_BLEND_SRC_ALPHA),dstA=glGetInteger(GL_BLEND_DST_ALPHA),eq=glGetInteger(GL_BLEND_EQUATION_RGB),eqA=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        public void close(){glBindTexture(GL_TEXTURE_CUBE_MAP,cube);glActiveTexture(activeTexture);glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);enable(GL_CULL_FACE,cull);enable(GL_BLEND,blend);enable(GL_DEPTH_TEST,depth);glDepthFunc(function);glDepthMask(write);glBlendFuncSeparate(src,dst,srcA,dstA);glBlendEquationSeparate(eq,eqA);}
        private static void enable(int cap,boolean value){if(value)glEnable(cap);else glDisable(cap);}
    }
    private WanderersEndRenderer(){}
}
