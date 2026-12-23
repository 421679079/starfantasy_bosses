package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class PortalClipBuffer implements MultiBufferSource {
    private final MultiBufferSource source;
    private final Matrix4f inverse;
    private final Vec3 point, normal;

    PortalClipBuffer(MultiBufferSource source, Matrix4f rootPose, Vec3 point, Vec3 normal) {
        this.source = source;
        this.inverse = new Matrix4f(rootPose).invert();
        this.point = point;
        this.normal = normal;
    }

    @Override public VertexConsumer getBuffer(RenderType type) { return new Clipped(source.getBuffer(type)); }

    private final class Clipped implements VertexConsumer {
        private final VertexConsumer target;
        private final List<float[]> quad = new ArrayList<>(4);
        private float[] vertex = fresh();
        Clipped(VertexConsumer target) { this.target = target; }
        private float[] fresh() { float[] v = new float[16]; v[3] = v[4] = v[5] = v[6] = 255; return v; }
        @Override public VertexConsumer vertex(double x, double y, double z) { vertex[0]=(float)x;vertex[1]=(float)y;vertex[2]=(float)z;return this; }
        @Override public VertexConsumer color(int r,int g,int b,int a) { vertex[3]=r;vertex[4]=g;vertex[5]=b;vertex[6]=a;return this; }
        @Override public VertexConsumer uv(float u,float v) { vertex[7]=u;vertex[8]=v;return this; }
        @Override public VertexConsumer overlayCoords(int u,int v) { vertex[9]=u;vertex[10]=v;return this; }
        @Override public VertexConsumer uv2(int u,int v) { vertex[11]=u;vertex[12]=v;return this; }
        @Override public VertexConsumer normal(float x,float y,float z) { vertex[13]=x;vertex[14]=y;vertex[15]=z;return this; }
        @Override public void defaultColor(int r,int g,int b,int a) { color(r,g,b,a); }
        @Override public void unsetDefaultColor() {}
        private double distance(float[] v) {
            var p = inverse.transformPosition(new Vector3f(v[0],v[1],v[2]));
            return (p.x-point.x)*normal.x+(p.y-point.y)*normal.y+(p.z-point.z)*normal.z;
        }
        @Override public void endVertex() {
            quad.add(vertex);vertex=fresh();
            if (quad.size()!=4) return;
            List<float[]> clipped = new ArrayList<>(6);
            float[] before=quad.get(3);double previous=distance(before);
            for (float[] after:quad) {
                double current=distance(after);
                if ((previous>=0)!=(current>=0)) {
                    float t=(float)(previous/(previous-current));float[] cut=new float[16];
                    for(int i=0;i<16;i++)cut[i]=before[i]+(after[i]-before[i])*t;
                    clipped.add(cut);
                }
                if(current>=0)clipped.add(after);
                before=after;previous=current;
            }
            if(clipped.size()==4)for(float[] v:clipped)emit(v);
            else for(int i=1;i+1<clipped.size();i++){emit(clipped.get(0));emit(clipped.get(i));emit(clipped.get(i+1));emit(clipped.get(i+1));}
            quad.clear();
        }
        private void emit(float[] v) {
            target.vertex(v[0],v[1],v[2]).color((int)v[3],(int)v[4],(int)v[5],(int)v[6])
                    .uv(v[7],v[8]).overlayCoords((int)v[9],(int)v[10]).uv2((int)v[11],(int)v[12])
                    .normal(v[13],v[14],v[15]).endVertex();
        }
    }
}
