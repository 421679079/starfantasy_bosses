package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

final class ThreeRealmsBlockGeometry {
    private static final int LATITUDES=12,LONGITUDES=32;
    private static final float[] SPHERE=new float[LATITUDES*LONGITUDES*4*3];
    static {
        int at=0;
        for(int y=0;y<LATITUDES;y++)for(int x=0;x<LONGITUDES;x++)for(int k=0;k<4;k++) {
            double latitude=-Math.PI/2+(y+(k==1||k==2?1:0))*Math.PI/LATITUDES;
            double angle=(x+(k>=2?1:0))*Math.PI*2/LONGITUDES;
            SPHERE[at++]=(float)(Math.cos(latitude)*Math.cos(angle));
            SPHERE[at++]=(float)Math.sin(latitude);
            SPHERE[at++]=(float)(Math.cos(latitude)*Math.sin(angle));
        }
    }

    static void sphere(VertexConsumer out,PoseStack pose,float radius,int color,float alpha,boolean inside) {
        for(int quad=0;quad<SPHERE.length;quad+=12)for(int k=0;k<4;k++) {
            int i=quad+(inside?3-k:k)*3;
            vertex(out,pose,SPHERE[i]*radius,SPHERE[i+1]*radius,SPHERE[i+2]*radius,color,alpha);
        }
    }

    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,int color,float alpha) {
        out.vertex(pose.last().pose(),x,y,z).color((color>>16)&255,(color>>8)&255,color&255,(int)(alpha*255)).endVertex();
    }

    private ThreeRealmsBlockGeometry(){}
}
