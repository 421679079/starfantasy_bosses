package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaser;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaserEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalAttackEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class VoidWormCoreImpactVfx {
    private static final int BLUE = 0x8DCFFF, WHITE = 0xFFFFFF;
    private static final float LAUNCH_BURST_TICKS = 12;
    private static final float SCALE = 2;

    static void sweep(VoidWormFinalAttackEntity cast,int lane,float age,PoseStack pose,MultiBufferSource buffers,Camera camera) {
        Vec3 origin=cast.position(),impact=cast.impact(lane,age);int seed=cast.getId()*31+lane*7919;
        float elapsed=age-cast.openingTicks();
        Vec3 center=impact.subtract(origin).add(0,.4,0);
        Vec3 right=vector(new Vector3f(1,0,0).rotate(camera.rotation())),up=vector(new Vector3f(0,1,0).rotate(camera.rotation()));
        var out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());var m=pose.last().pose();
        float pulse=.75F+.25F*Mth.sin(elapsed*2.1F);
        glow(out,m,center,right,up,1.7,.55F*pulse,BLUE);glow(out,m,center,right,up,.65,1,WHITE);
        for(int birth=Math.max(0,(int)elapsed-10);birth<=elapsed;birth++)for(int i=0;i<4;i++) {
            float life=elapsed-birth;if(life>=10)continue;
            int key=seed+birth*65537+i*997;double a=random(key)*Math.PI*2,speed=.3+random(key+1)*.55;
            Vec3 velocity=new Vec3(Math.cos(a)*speed,.65+random(key+2)*.7,Math.sin(a)*speed);
            Vec3 at=cast.impact(lane,cast.openingTicks()+birth).subtract(origin).add(0,.2,0);
            Vec3 tip=at.add(velocity.scale(life)).add(0,-.045*life*life,0);
            Vec3 direction=velocity.add(0,-.09*life,0).normalize(),tail=tip.subtract(direction.scale(.9+random(key+3)*1.1));
            Vec3 side=VoidWormWebRenderer.cameraFacingRight(origin.add(tip),direction,camera.getPosition());
            spark(out,m,tail,tip,side,.09+random(key+4)*.1,Mth.clamp(life*3,0,1)*(1-life/10));
        }
    }

    static void render(VoidWormCoreLaserEntity entity, int index, float age, float partial,
                       PoseStack pose, MultiBufferSource buffers, Camera camera) {
        float elapsed=age-VoidWormCoreLaser.LAUNCH_TICKS,fade=VoidWormCoreLaser.fade(age);
        if(elapsed<0 || fade<=0) return;
        int seed=entity.getId()*197+index*7919;
        Vec3 origin=entity.position(),impact=entity.renderImpact(index,age,partial).subtract(origin).add(0,.12,0);
        Vec3 right=vector(new Vector3f(1,0,0).rotate(camera.rotation()));
        Vec3 up=vector(new Vector3f(0,1,0).rotate(camera.rotation()));
        VertexConsumer out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        Matrix4f matrix=pose.last().pose();
        float start=Mth.clamp(elapsed/1.5F,0,1),strength=start*fade;
        Vec3 center=impact.add(0,.45*SCALE,0);

        glow(out,matrix,center,right,up,2.1*SCALE,.85F*strength,BLUE);
        glow(out,matrix,center,right,up,.85*SCALE,1.8F*strength,WHITE);
        for(int lane=0;lane<11;lane++) {
            float period=5+random(seed+lane*31)*6;
            float clock=elapsed+random(seed+lane*47)*period;
            int cycle=(int)(clock/period);
            float t=(clock-cycle*period)/period;
            int key=seed+lane*997+cycle*65537;
            float envelope=Mth.sin(Mth.PI*t);
            double angle=(lane+random(key)*.85)*Math.PI*2/11;
            double length=(1.8+random(key+3)*2.0)*(.45+.55*envelope)*SCALE;
            Vec3 direction=right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)*.8));
            Vec3 side=right.scale(-Math.sin(angle)).add(up.scale(Math.cos(angle)));
            spark(out,matrix,center,center.add(direction.scale(length)),side,
                    (.20+random(key+7)*.25)*SCALE,strength*envelope);
        }

        if(elapsed<LAUNCH_BURST_TICKS) {
            float t=elapsed/LAUNCH_BURST_TICKS;
            float burst=Mth.clamp(elapsed/1.2F,0,1)*(1-t)*(1-t)*fade;
            double spread=1-Math.pow(1-t,3);
            glow(out,matrix,center,right,up,(3+spread*4)*SCALE,burst*.8F,BLUE);
            for(int ray=0;ray<18;ray++) {
                int key=seed+ray*719;
                double angle=(ray+random(key)*.75)*Math.PI*2/18;
                Vec3 direction=new Vec3(Math.cos(angle),.12+random(key+1)*1.0,Math.sin(angle)).normalize();
                double reach=(4.5+random(key+2)*3.5)*(.4+.6*spread)*SCALE;
                Vec3 tip=impact.add(direction.scale(reach));
                Vec3 side=VoidWormWebRenderer.cameraFacingRight(origin.add(impact.lerp(tip,.5)),direction,camera.getPosition());
                spark(out,matrix,impact.add(0,.3*SCALE,0),tip,side,(.35+random(key+4)*.55)*SCALE,burst);
            }
        }

        int lastBirth=(int)Math.min(elapsed,VoidWormCoreLaser.END_TICKS-VoidWormCoreLaser.LAUNCH_TICKS-1)/2*2;
        for(int batch=0;batch<5;batch++) for(int particle=0;particle<2;particle++) {
            int birth=lastBirth-batch*2;
            float life=elapsed-birth;
            if(birth<0 || life<0) continue;
            int key=seed+birth*1013+particle*199;
            float duration=5+random(key)*4;
            if(life>=duration) continue;
            double angle=random(key+1)*Math.PI*2,speed=.16+random(key+2)*.32;
            Vec3 velocity=new Vec3(Math.cos(angle)*speed,.32+random(key+3)*.42,Math.sin(angle)*speed);
            Vec3 atBirth=entity.renderImpact(index,VoidWormCoreLaser.LAUNCH_TICKS+birth,partial).subtract(origin).add(0,.3*SCALE,0);
            Vec3 head=atBirth.add(velocity.scale(life*SCALE)).add(0,-.025*life*life*SCALE,0);
            Vec3 tangent=velocity.add(0,-.05*life,0).normalize();
            Vec3 tail=head.subtract(tangent.scale((.35+random(key+4)*.7)*SCALE));
            Vec3 side=VoidWormWebRenderer.cameraFacingRight(origin.add(head),tangent,camera.getPosition());
            float alpha=Mth.clamp(life*2,0,1)*(1-life/duration)*fade;
            spark(out,matrix,tail,head,side,(.06+random(key+5)*.06)*SCALE,alpha);
        }
    }

    private static void spark(VertexConsumer out,Matrix4f matrix,Vec3 root,Vec3 tip,Vec3 side,double width,float alpha) {
        if(alpha<=.001F) return;
        Vec3 middle=root.lerp(tip,.22),axis=tip.subtract(root);
        kite(out,matrix,root.subtract(axis.scale(.12)),middle,tip.add(axis.scale(.12)),side,width*2.8,BLUE,alpha*.32F);
        kite(out,matrix,root,middle,tip,side,width,WHITE,alpha*1.3F);
    }

    private static void kite(VertexConsumer out,Matrix4f matrix,Vec3 root,Vec3 middle,Vec3 tip,Vec3 side,
                             double width,int color,float alpha) {
        Vec3 left=middle.subtract(side.scale(width)),right=middle.add(side.scale(width));
        triangle(out,matrix,middle,root,left,color,alpha);
        triangle(out,matrix,middle,left,tip,color,alpha);
        triangle(out,matrix,middle,tip,right,color,alpha);
        triangle(out,matrix,middle,right,root,color,alpha);
    }

    private static void glow(VertexConsumer out,Matrix4f matrix,Vec3 center,Vec3 right,Vec3 up,
                             double radius,float alpha,int color) {
        for(int i=0;i<32;i++) {
            double a=i*Math.PI/16,b=(i+1)*Math.PI/16;
            Vec3 p=center.add(right.scale(Math.cos(a)*radius)).add(up.scale(Math.sin(a)*radius));
            Vec3 q=center.add(right.scale(Math.cos(b)*radius)).add(up.scale(Math.sin(b)*radius));
            triangle(out,matrix,center,p,q,color,alpha);
        }
    }

    private static void triangle(VertexConsumer out,Matrix4f matrix,Vec3 center,Vec3 a,Vec3 b,int color,float alpha) {
        vertex(out,matrix,center,color,alpha);
        vertex(out,matrix,a,color,0);
        vertex(out,matrix,b,color,0);
        vertex(out,matrix,b,color,0);
    }

    private static void vertex(VertexConsumer out,Matrix4f matrix,Vec3 p,int color,float alpha) {
        out.vertex(matrix,(float)p.x,(float)p.y,(float)p.z)
                .color((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,Mth.clamp(alpha,0,1)).endVertex();
    }
    private static float random(int seed) {
        int x=seed;
        x=(x^(x>>>16))*0x7feb352d;
        x=(x^(x>>>15))*0x846ca68b;
        return ((x^(x>>>16))&0xFFFFFF)/16777216F;
    }
    private static Vec3 vector(Vector3f v) { return new Vec3(v.x,v.y,v.z); }
    private VoidWormCoreImpactVfx() {}
}
