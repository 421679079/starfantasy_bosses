package com.starfantasy.bosses.client.polearm;

import com.starfantasy.bosses.client.GuardTracks;
import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Joint;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class VanillaPolearmPose {
    private VanillaPolearmPose(){}
    static Quaternionf rotation(Quaternionf q,boolean left) {
        return new Quaternionf(-q.x,left?q.y:-q.y,left?-q.z:q.z,q.w);
    }
    static Vector3f position(Vector3f p,boolean left){
        return new Vector3f(left?p.x:-p.x,24-p.y,p.z);
    }
    static void part(ModelPart part,Joint joint,boolean left,float yShift,boolean torso,float weight){
        part(part,joint,left,yShift,torso,weight,null);
    }
    static void part(ModelPart part,Joint joint,boolean left,float yShift,boolean torso,float weight,Quaternionf reference){
        var q=rotation(joint.rot(),left);var p=position(joint.pos(),left);
        if(torso) p.add(new Vector3f(0,-12,0).rotate(q));
        p.y+=yShift;
        p.lerp(new Vector3f(part.x,part.y,part.z),1-weight);
        part.setPos(p.x,p.y,p.z);
        var rotation = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
        if (reference == null) rotation.slerp(q, weight);
        else {
            boolean negate = rotation.dot(rotation(reference,left)) < 0;
            var delta = new Quaternionf(rotation).conjugate().mul(q);
            rotation.mul(weightedTurn(delta, negate, weight));
        }
        var r = new Matrix4f().rotation(rotation).getEulerAnglesZYX(new Vector3f());
        part.setRotation(r.x,r.y,r.z);
    }
    static Quaternionf weightedTurn(Quaternionf turn, boolean negate, float weight) {
        float sign = negate ? -1 : 1;
        float length = (float)Math.sqrt(turn.x*turn.x + turn.y*turn.y + turn.z*turn.z);
        if (length < 1e-7f) return new Quaternionf();
        double angle = weight * Math.atan2(length, sign * turn.w);
        float factor = sign * (float)Math.sin(angle) / length;
        return new Quaternionf(factor*turn.x, factor*turn.y, factor*turn.z, (float)Math.cos(angle));
    }
    private static float sole(ModelPart leg){
        Quaternionf q=new Quaternionf().rotationZYX(leg.zRot,leg.yRot,leg.xRot);
        Vector3f up=new Vector3f(0,1,0).rotate(q.conjugate());
        return leg.y + 2*Math.abs(up.x)+Math.max(0,12*up.y)+2*Math.abs(up.z);
    }
    public static void apply(PlayerModel<?> m,LivingEntity player,float walk,PolearmAnimation.Frame f){
        boolean left=player.getMainArm()==HumanoidArm.LEFT;
        if (f.usesSpearRig() || f.staff()) {
            VanillaSpearPose.apply(m, player, walk, f, left);
            copyLayers(m);
            return;
        }
        var right=left?m.leftLeg:m.rightLeg;var other=left?m.rightLeg:m.leftLeg;
        var r=f.joint("right_leg");var l=f.joint("left_leg");
        float gait=f.baseLegWeight(player, walk);
        float shift=((r.pos().y+l.pos().y)*.5f-12)*gait;
        part(right,r,left,shift,false,f.weight*(1-gait));
        part(other,l,left,shift,false,f.weight*(1-gait));
        float lift=f.airborne()?0:Math.max(0,Math.max(sole(right),sole(other))-24)*f.weight;
        right.y-=lift;other.y-=lift;
        part(m.body,f.joint("body"),left,shift-lift,true,f.weight);
        part(m.head,f.joint("head"),left,shift-lift,false,f.weight);
        part(left?m.leftArm:m.rightArm,f.joint("right_arm"),left,shift-lift,false,f.weight);
        part(left?m.rightArm:m.leftArm,f.joint("left_arm"),left,shift-lift,false,f.weight);
        copyLayers(m);
    }
    private static void guardLeg(ModelPart leg, String name, boolean left, GuardTracks.Frame frame, Vector3f shift) {
        if (frame.hasTurnedStance()) {
            Joint target = frame.movingLeg(name, -leg.xRot);
            target.pos().sub(shift);
            part(leg, target, left, 0, false, frame.weight());
        } else if (frame.legStance() > 0) {
            part(leg, frame.joint(name), left, 0, false, frame.weight() * frame.legStance());
        }
    }

    public static void guard(PlayerModel<?> m, boolean left, GuardTracks.Frame frame) {
        float w = frame.weight();
        Vector3f shift = frame.joint("root").pos().mul(1 - frame.bodyStance());
        guardLeg(left ? m.leftLeg : m.rightLeg, "right_leg", left, frame, shift);
        guardLeg(left ? m.rightLeg : m.leftLeg, "left_leg", left, frame, shift);
        var body = frame.joint("body");
        var main = frame.joint("right_arm");
        var other = frame.joint("left_arm");
        var head = frame.joint("head");
        body.pos().sub(shift);
        main.pos().sub(shift);
        other.pos().sub(shift);
        part(m.body, body, left, 0, true, w);
        part(left ? m.leftArm : m.rightArm, main, left, 0, false, w);
        part(left ? m.rightArm : m.leftArm, other, left, 0, false, w);

        head.pos().sub(shift);
        part(m.head, head, left, 0, false, w);
        copyLayers(m);
    }

    private static void copyLayers(PlayerModel<?> m) {
        m.hat.copyFrom(m.head);m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);m.rightPants.copyFrom(m.rightLeg);
    }
}
