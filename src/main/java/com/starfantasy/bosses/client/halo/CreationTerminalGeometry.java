package com.starfantasy.bosses.client.halo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;

public final class CreationTerminalGeometry {
    public static final int CYAN=0x64E7F2,GOLD=0xFFD477;
    private static final float FACE=.091F;
    public static void panel(PoseStack p,MultiBufferSource b,double time,int seed,boolean gold,boolean frame,Component title){
        int color=gold?GOLD:CYAN,dim=gold?0x866330:0x276270;
        var v=b.getBuffer(CreationRealmMaterials.SOLID);
        if(frame){
            box(p,v,-.5F,-.344F,-.09F,.5F,.344F,.075F,0x252D39);
            box(p,v,-.5F,-.344F,.075F,-.461F,.344F,.088F,0x4B5867);
            box(p,v,.461F,-.344F,.075F,.5F,.344F,.088F,0x4B5867);
            box(p,v,-.461F,-.344F,.075F,.461F,-.305F,.088F,0x4B5867);
            box(p,v,-.461F,.305F,.075F,.461F,.344F,.088F,0x4B5867);
            box(p,v,-.38F,-.23F,-.103F,.38F,.23F,-.09F,0x151D28);
            for(int i=0;i<7;i++)box(p,v,-.27F+i*.085F,-.1F,-.108F,-.24F+i*.085F,.1F,-.104F,0x53606A);
        }
        rect(p,v,-.459F,-.303F,.459F,.303F,FACE,0x07131E);
        for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1}){
            line(p,v,sx*.478F,sy*.322F,sx*.34F,sy*.322F,FACE+.001F,.009F,color);
            line(p,v,sx*.478F,sy*.322F,sx*.478F,sy*.23F,FACE+.001F,.009F,color);
        }
        float z=FACE+.002F;
        line(p,v,-.425F,.209F,.425F,.209F,z,.003F,dim);
        line(p,v,-.425F,-.249F,.425F,-.249F,z,.003F,dim);
        for(int i=0;i<9;i++){
            float y=.163F-i*.044F,w=.025F+.12F*(float)(.5+.5*Math.sin(time*.6+seed+i*2.1));
            rect(p,v,-.422F,y,-.422F+w,y+.008F,z,i%3==0?color:dim);
            rect(p,v,.31F,y,.325F,y+.01F,z,color);
            rect(p,v,.343F,y,.42F-(i%3)*.014F,y+.004F,z,dim);
        }
        circle(p,v,0,-.018F,.178F,.178F,z,64,dim,.004F,0);
        circle(p,v,0,-.018F,.213F,.071F,z,64,color,.005F,(float)(time*.12+seed));
        circle(p,v,0,-.018F,.09F,.09F,z,32,dim,.003F,0);
        double a=time*.38+seed;
        float sx=(float)Math.cos(a)*.178F,sy=-.018F+(float)Math.sin(a)*.178F;
        rect(p,v,sx-.007F,sy-.007F,sx+.007F,sy+.007F,z+.001F,0xFFF1CB);
        line(p,v,0,-.018F,sx,sy,z,.002F,dim);
        float[][] cube=new float[8][2];
        for(int i=0;i<8;i++){
            double x=((i&1)==0?-1:1)*.052,y=((i&2)==0?-1:1)*.052,depth=((i&4)==0?-1:1)*.052;
            double rx=x*Math.cos(a*.65)+depth*Math.sin(a*.65),rz=-x*Math.sin(a*.65)+depth*Math.cos(a*.65);
            cube[i][0]=(float)rx;cube[i][1]=(float)(y*.85+rz*.4)-.018F;
        }
        for(int i=0;i<8;i++)for(int bit:new int[]{1,2,4})if((i&bit)==0)
            line(p,v,cube[i][0],cube[i][1],cube[i|bit][0],cube[i|bit][1],z+.001F,.005F,color);
        for(int i=0;i<13;i++){
            float x=-.42F+i*.047F;
            rect(p,v,x,-.279F,x+.028F,-.272F,z,(int)(time*2+i+seed)%7<3?color:dim);
        }
        
        float sweep=-.235F+(float)((time*.10+seed*.17)%1)*.42F;
        line(p,v,-.443F,sweep,.443F,sweep,z+.003F,.002F,color);
        var font=Minecraft.getInstance().font;
        float scale=Math.min(.007F,.82F/Math.max(1,font.width(title)));
        p.pushPose();p.translate(-font.width(title)*scale/2,.265,FACE+.005);p.scale(scale,-scale,scale);
        font.drawInBatch(title,0,0,color,false,p.last().pose(),b,Font.DisplayMode.NORMAL,0,0xF000F0);p.popPose();
    }
    public static void rect(PoseStack p,VertexConsumer v,float x0,float y0,float x1,float y1,float z,int c){
        vertex(p,v,x0,y0,z,c,1);vertex(p,v,x1,y0,z,c,1);vertex(p,v,x1,y1,z,c,1);vertex(p,v,x0,y1,z,c,1);
    }
    public static void line(PoseStack p,VertexConsumer v,float x0,float y0,float x1,float y1,float z,float width,int c){
        float dx=x1-x0,dy=y1-y0,len=(float)Math.sqrt(dx*dx+dy*dy);if(len<.00001F)return;
        float nx=-dy/len*width/2,ny=dx/len*width/2;
        vertex(p,v,x0+nx,y0+ny,z,c,1);vertex(p,v,x1+nx,y1+ny,z,c,1);
        vertex(p,v,x1-nx,y1-ny,z,c,1);vertex(p,v,x0-nx,y0-ny,z,c,1);
    }
    private static void circle(PoseStack p,VertexConsumer v,float x,float y,float rx,float ry,float z,int n,int c,float w,float angle){
        for(int i=0;i<n;i++){
            double a=i*Math.PI*2/n,b=(i+1)*Math.PI*2/n;
            float ax=(float)Math.cos(a)*rx,ay=(float)Math.sin(a)*ry,bx=(float)Math.cos(b)*rx,by=(float)Math.sin(b)*ry;
            float co=(float)Math.cos(angle),si=(float)Math.sin(angle);
            line(p,v,x+ax*co-ay*si,y+ax*si+ay*co,x+bx*co-by*si,y+bx*si+by*co,z,w,c);
        }
    }
    public static void box(PoseStack p,VertexConsumer v,float x0,float y0,float z0,float x1,float y1,float z1,int c){
        rect(p,v,x0,y0,x1,y1,z1,c);rect(p,v,x0,y0,x1,y1,z0,shade(c,.70F));
        int side=shade(c,.82F),top=shade(c,1.12F);
        vertex(p,v,x0,y0,z0,side,1);vertex(p,v,x0,y0,z1,side,1);vertex(p,v,x0,y1,z1,side,1);vertex(p,v,x0,y1,z0,side,1);
        vertex(p,v,x1,y0,z0,side,1);vertex(p,v,x1,y1,z0,side,1);vertex(p,v,x1,y1,z1,side,1);vertex(p,v,x1,y0,z1,side,1);
        for(float y:new float[]{y0,y1}){vertex(p,v,x0,y,z0,top,1);vertex(p,v,x1,y,z0,top,1);vertex(p,v,x1,y,z1,top,1);vertex(p,v,x0,y,z1,top,1);}
    }
    private static int shade(int c,float s){return Math.min(255,(int)((c>>16&255)*s))<<16|Math.min(255,(int)((c>>8&255)*s))<<8|Math.min(255,(int)((c&255)*s));}
    public static void vertex(PoseStack p,VertexConsumer v,float x,float y,float z,int c,float alpha){
        v.vertex(p.last().pose(),x,y,z).color((c>>16&255)/255F,(c>>8&255)/255F,(c&255)/255F,alpha).endVertex();
    }
    private CreationTerminalGeometry(){}
}
