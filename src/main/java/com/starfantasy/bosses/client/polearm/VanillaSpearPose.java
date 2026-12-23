package com.starfantasy.bosses.client.polearm;

import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Joint;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.starfantasy.bosses.client.polearm.VanillaPolearmPose.part;
import static com.starfantasy.bosses.client.polearm.VanillaPolearmPose.rotation;

final class VanillaSpearPose {
    private VanillaSpearPose() {}
    static final float TIP_LENGTH = 49.075f * .76f;

    static float ease(float start, float end, float time) {
        float t = Mth.clamp((time - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float airborne(PolearmAnimation.Frame f) {
        float t = f.authoredTicks();
        return switch (f.id()) {
            case "spear_dash_ground", "spear_dash_air" -> 1 - ease(8, 18, t);
            case "spear_a_3" -> ease(3.7f, 5.4f, t) * (1 - ease(9, 11.2f, t));
            case "spear_a_6" -> ease(.35f, 1.25f, t) * (1 - ease(11.4f, 12.65f, t));
            case "spear_combo_d" -> ease(1, 3, t) * (1 - ease(14, 19, t));
            default -> 0;
        };
    }

    static boolean slim(LivingEntity player) {
        return player instanceof AbstractClientPlayer p && "slim".equals(p.getModelName());
    }

    static Joint arm(PolearmAnimation.Frame f, boolean main, boolean slim) {
        var joint = f.joint(main ? "right_arm" : "left_arm");
        if (!slim) return joint;
        var offset = new Vector3f(main ? .5f : -.5f, 0, 0).rotate(joint.rot());
        return new Joint(offset.add(joint.pos()), joint.rot(), 1, 0);
    }

    private static Joint movingLeg(Joint authored,
            Joint pelvis, ModelPart base, boolean mirror, float offset, float gait) {
        if (gait <= 0) return authored;
        var nativeRotation = new Quaternionf().rotationZYX(base.zRot, base.yRot, base.xRot);
        var target = new Quaternionf(pelvis.rot()).mul(rotation(nativeRotation, mirror));
        var pivot = new Vector3f(offset, 0, 0).rotate(pelvis.rot()).add(pelvis.pos());
        return new Joint(new Vector3f(authored.pos()).lerp(pivot, gait),
                new Quaternionf(authored.rot()).slerp(target, gait), 1, 0);
    }

    private static float sole(Joint leg) {
        var up = new Vector3f(0, 1, 0).rotate(new Quaternionf(leg.rot()).conjugate());
        return leg.pos().y - 12 * up.y - 2 * (Math.abs(up.x) + Math.abs(up.z));
    }

    static void apply(PlayerModel<?> m, LivingEntity player, float walk, PolearmAnimation.Frame f, boolean mirror) {
        ModelPart mainLeg = mirror ? m.leftLeg : m.rightLeg, otherLeg = mirror ? m.rightLeg : m.leftLeg;
        var right = f.joint("right_leg");
        var left = f.joint("left_leg");
        var pelvis = f.joint("pelvis");
        float lift = f.staff() ? ease(13, 17, pelvis.pos().y) : airborne(f);
        float gait = f.staff() || player.onGround() ? .91f * Mth.clamp(walk * 3, 0, 1) * (1 - lift) : 0;
        if (f.staff()) gait *= f.staffChannelGait();
        float offset = f.staff() ? 1.9f : 2;
        var r = movingLeg(right, pelvis, mainLeg, mirror, offset, gait);
        var l = movingLeg(left, pelvis, otherLeg, mirror, -offset, gait);
        float shift = Math.min(sole(r), sole(l)) - Math.min(sole(right), sole(left));
        part(mainLeg, r, mirror, shift, false, f.weight);
        part(otherLeg, l, mirror, shift, false, f.weight);
        applyBone(m.body, f, "body", f.joint("body"), mirror, shift);
        applyBone(m.head, f, "head", f.joint("head"), mirror, shift);
        boolean slim = !f.staff() && slim(player);
        applyBone(mirror ? m.leftArm : m.rightArm, f, "right_arm", arm(f, true, slim), mirror, shift);
        applyBone(mirror ? m.rightArm : m.leftArm, f, "left_arm", arm(f, false, slim), mirror, shift);
    }

    private static void applyBone(ModelPart part, PolearmAnimation.Frame f, String name, Joint joint,
            boolean mirror, float shift) {
        part(part,joint,mirror,shift,name.equals("body"),f.weight,f.weight < 1 ? f.fadeReference(name) : null);
    }

    static Vector3f itemOffset(PolearmAnimation.Frame f, LivingEntity player, ModelPart arm, boolean mirror,
            Joint weapon, Quaternionf orientation) {
        boolean slim = slim(player);
        var shoulder = arm(f, true, slim).pos();
        var center = new Vector3f(weapon.pos());
        var dir = orientation.transform(new Vector3f(0, 0, -1));
        if (!f.id().equals("spear_a_6")) {
            float lowered = (arm.y - (24 - shoulder.y)) * ease(.65f, 1, f.weight);
            float endY = center.y + Math.min(TIP_LENGTH * dir.y, -23.2f * dir.y);
            if (lowered > 0 && endY < lowered + .1f) {
                var palm = f.joint("grip").pos();
                float slide = new Vector3f(center).sub(palm).dot(dir);
                float height = Math.max(0, palm.y - lowered - .1f);
                if (Math.abs(dir.y) > .55f) {
                    float limit = -height / dir.y + (dir.y < 0 ? -TIP_LENGTH : 23.2f);
                    float target = dir.y < 0 ? Math.min(slide, limit) : Math.max(slide, limit);
                    slide = Mth.lerp(ease(.55f, .88f, Math.abs(dir.y)), slide, Mth.clamp(target, -18.4f, 15));
                }
                float pitch = Mth.clamp(dir.y, -height / (TIP_LENGTH + slide), height / (23.2f - slide));
                if (pitch != dir.y) {
                    var corrected = new Vector3f(dir.x, 0, dir.z);
                    if (corrected.lengthSquared() < 1e-8f) corrected.set(0, 0, -1);
                    corrected.normalize((float)Math.sqrt(Math.max(0, 1 - pitch * pitch))).y = pitch;
                    orientation.premul(new Quaternionf().rotationTo(dir, corrected));
                    dir.set(corrected);
                }
                center.set(palm).fma(slide, dir);
            }
        }
        var delta = center.sub(shoulder).mul(mirror ? 1 : -1, -1, 1);
        if (slim) delta.x += mirror ? .5f : -.5f;
        return delta;
    }
}
