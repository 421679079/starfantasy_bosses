package com.starfantasy.bosses.client.ruingrader;

import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.IdentityHashMap;
import java.util.Map;

final class GraderArticulation implements AutoCloseable {
    private final Map<GeoBone,Vector3f> saved = new IdentityHashMap<>(3);
    private final GeoModel<RuinGraderEntity> model;
    private static final float RAD = Mth.DEG_TO_RAD;

    GraderArticulation(GeoModel<RuinGraderEntity> model, RuinGraderEntity entity, float partial) {
        this.model=model;
        float t=entity.moveAge()+partial;
        if (entity.move().tracking()) {
            float pitch=entity.renderTilt(partial)*RAD;
            if (pitch==0 && t<59) return;
            GeoBone root=bone("Bip001"), pelvis=bone("Bip001_Pelvis");
            var original=rotation(root);
            var tilted=new Quaternionf().rotationX(pitch).mul(original);
            rotate(root,tilted);
            rotate(pelvis,tilted.invert().mul(original).mul(rotation(pelvis)));
            if (t>=59 && t<159) set(bone("Bone_Spine_02"),-12.52668F*RAD,-11.15879F*RAD,1.00081F*RAD);
        } else if (t>51 && t<70) {
            liftFoot(ease((t-51)/14)*(1-ease((t-67)/3)));
        }
    }

    private GeoBone bone(String name) { return model.getBone(name).orElseThrow(); }
    private static float ease(float t) {
        t=Mth.clamp(t,0,1);
        return t*t*(3-2*t);
    }
    private static Quaternionf rotation(GeoBone b) {
        return new Quaternionf().rotationZYX(b.getRotZ(),b.getRotY(),b.getRotX());
    }
    private static Vector3f segment(GeoBone parent, GeoBone child, Quaternionf rotation) {
        return rotation.transform(new Vector3f(child.getPivotX()-parent.getPivotX()-child.getPosX(),
                child.getPivotY()-parent.getPivotY()+child.getPosY(),
                child.getPivotZ()-parent.getPivotZ()+child.getPosZ())).mul(RuinGraderEntity.SCALE/16);
    }

    private void liftFoot(float u) {
        GeoBone thigh=bone("Bip001_R_Thigh"), shin=bone("Bip001_R_Calf"), foot=bone("Bip001_R_Foot");
        var pelvis=rotation(bone("Bip001")).mul(rotation(bone("Bip001_Pelvis")));
        var upper=new Quaternionf(pelvis).mul(rotation(thigh));
        var lower=new Quaternionf(upper).mul(rotation(shin));
        var ankle=new Quaternionf(lower).mul(rotation(foot));
        var a=segment(thigh,shin,upper);
        var b=segment(shin,foot,lower);
        var oldFoot=new Vector3f(a).add(b);
        var dest=new Vector3f(.19F,1.72F,-.33F).mul(u).add(oldFoot);
        float length=dest.length();
        if (length<.001F || oldFoot.lengthSquared()<.0001F) return;
        var axis=new Vector3f(dest).normalize();
        oldFoot.normalize();
        var pole=new Vector3f(a).fma(-a.dot(oldFoot),oldFoot);
        if (pole.lengthSquared()<.0001F) return;
        new Quaternionf().rotationTo(oldFoot,axis).transform(pole.normalize());
        float along=(dest.lengthSquared()+a.lengthSquared()-b.lengthSquared())/(2*length);
        float across=Mth.sqrt(Math.max(0,a.lengthSquared()-along*along));
        var knee=axis.mul(along).fma(across,pole);
        var newUpper=new Quaternionf().rotationTo(a,knee).mul(upper);
        var newLower=new Quaternionf().rotationTo(b,dest.sub(knee)).mul(lower);
        rotate(thigh,pelvis.invert().mul(newUpper));
        rotate(shin,newUpper.invert().mul(newLower));
        rotate(foot,newLower.invert().rotateX(-16*u*RAD).mul(ankle));
    }

    private void rotate(GeoBone b, Quaternionf q) {
        var m=new Matrix3f().rotation(q);
        set(b,(float)Math.atan2(m.m12(),m.m22()),(float)Math.asin(Mth.clamp(-m.m02(),-1,1)),
                (float)Math.atan2(m.m01(),m.m00()));
    }
    private void set(GeoBone b,float x,float y,float z) {
        saved.put(b,new Vector3f(b.getRotX(),b.getRotY(),b.getRotZ()));
        b.setRotX(x);
        b.setRotY(y);
        b.setRotZ(z);
    }
    @Override public void close() {
        saved.forEach((b,v)->{
            b.setRotX(v.x);
            b.setRotY(v.y);
            b.setRotZ(v.z);
        });
    }
}
