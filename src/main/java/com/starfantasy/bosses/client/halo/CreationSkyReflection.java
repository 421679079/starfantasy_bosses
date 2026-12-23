package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.starfantasy.library.sky.client.StarFantasySkyRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL33C.*;

final class CreationSkyReflection {
    private static final int SIZE=256;
    private static final float[][] ANGLES={{-90,0},{90,0},{0,-90},{0,90},{0,0},{180,0}};
    private static int cube,lastSky=-1;
    private static double nextUpdate;
    private static TextureTarget target;
    private static final class FaceCamera extends Camera {void face(float yaw,float pitch){setRotation(yaw,pitch);}}
    static int texture(){return cube;}
    static void update(ClientLevel level,float partialTick){
        double now=CreationAnimationClock.seconds();
        if(cube!=0&&lastSky==CreationConsoleClient.sky&&now<nextUpdate)return;
        int draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING),vbo=glGetInteger(GL_ARRAY_BUFFER_BINDING);
        int active=glGetInteger(GL_ACTIVE_TEXTURE),tex=RenderSystem.getShaderTexture(0);
        boolean cull=glIsEnabled(GL_CULL_FACE),depth=glIsEnabled(GL_DEPTH_TEST),blend=glIsEnabled(GL_BLEND),write=glGetBoolean(GL_DEPTH_WRITEMASK);
        int depthFunc=glGetInteger(GL_DEPTH_FUNC),src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB),srcA=glGetInteger(GL_BLEND_SRC_ALPHA),dstA=glGetInteger(GL_BLEND_DST_ALPHA);
        var shader=RenderSystem.getShader();var projection=new Matrix4f(RenderSystem.getProjectionMatrix());var sorting=RenderSystem.getVertexSorting();
        glActiveTexture(GL_TEXTURE0);int previousCube=glGetInteger(GL_TEXTURE_BINDING_CUBE_MAP);
        try(var stack=MemoryStack.stackPush()){
            var viewport=stack.mallocInt(4);glGetIntegerv(GL_VIEWPORT,viewport);
            var clear=stack.mallocFloat(4);glGetFloatv(GL_COLOR_CLEAR_VALUE,clear);
            try{
                if(target==null)target=new TextureTarget(SIZE,SIZE,false,false);
                if(cube==0){
                    cube=glGenTextures();glBindTexture(GL_TEXTURE_CUBE_MAP,cube);
                    for(int i=0;i<6;i++)glTexImage2D(GL_TEXTURE_CUBE_MAP_POSITIVE_X+i,0,GL_RGBA8,SIZE,SIZE,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
                    glTexParameteri(GL_TEXTURE_CUBE_MAP,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);glTexParameteri(GL_TEXTURE_CUBE_MAP,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                    glTexParameteri(GL_TEXTURE_CUBE_MAP,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_CUBE_MAP,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_CUBE_MAP,GL_TEXTURE_WRAP_R,GL_CLAMP_TO_EDGE);
                }
                var captureProjection=new Matrix4f().perspective((float)Math.PI/2,1,.05F,1024).scale(-1,-1,1);
                RenderSystem.setProjectionMatrix(captureProjection,VertexSorting.DISTANCE_TO_ORIGIN);
                var camera=new FaceCamera();
                for(int i=0;i<6;i++){
                    target.bindWrite(true);RenderSystem.clearColor(0,0,0,1);RenderSystem.clear(GL_COLOR_BUFFER_BIT,false);
                    camera.face(ANGLES[i][0],ANGLES[i][1]);var pose=new PoseStack();
                    pose.mulPose(Axis.XP.rotationDegrees(ANGLES[i][1]));pose.mulPose(Axis.YP.rotationDegrees(ANGLES[i][0]+180));
                    StarFantasySkyRenderer.renderManagedSky(level,partialTick,camera,captureProjection,pose);
                    GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,target.frameBufferId);
                    glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_CUBE_MAP,cube);
                    glCopyTexSubImage2D(GL_TEXTURE_CUBE_MAP_POSITIVE_X+i,0,0,0,0,0,SIZE,SIZE);
                }
                glGenerateMipmap(GL_TEXTURE_CUBE_MAP);
                lastSky=CreationConsoleClient.sky;nextUpdate=now+.2;
            }finally{
                GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
                RenderSystem.viewport(viewport.get(0),viewport.get(1),viewport.get(2),viewport.get(3));
                RenderSystem.clearColor(clear.get(0),clear.get(1),clear.get(2),clear.get(3));
            }
        }finally{
            RenderSystem.setProjectionMatrix(projection,sorting);RenderSystem.setShader(()->shader);RenderSystem.setShaderTexture(0,tex);
            if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();RenderSystem.depthMask(write);RenderSystem.depthFunc(depthFunc);
            RenderSystem.blendFuncSeparate(src,dst,srcA,dstA);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_CUBE_MAP,previousCube);glActiveTexture(active);
            glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
        }
    }
    static void clear(){if(target!=null)target.destroyBuffers();target=null;if(cube!=0)glDeleteTextures(cube);cube=0;lastSky=-1;nextUpdate=0;}
    private CreationSkyReflection(){}
}
