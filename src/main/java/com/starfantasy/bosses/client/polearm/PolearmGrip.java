package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PolearmGrip {
    private PolearmGrip(){}
    public enum Axes {
        HALBERD, SPEAR, HANDHELD;

        public Vector3f blade() {
            return switch (this) {
                case HALBERD -> new Vector3f(0, 0, -1);
                case SPEAR -> new Vector3f(-1, 0, 0);
                case HANDHELD -> new Vector3f(1, 1, 0);
            };
        }

        public Vector3f face() {
            return this == HALBERD ? new Vector3f(-1, 0, 0) : new Vector3f(0, 0, 1);
        }

        public Vector3f grip() {
            return this == HANDHELD ? new Vector3f(-.30f, -.30f, 0) : new Vector3f(0, .01f, 0);
        }
    }

    public static Axes axes(ItemStack stack, boolean customRenderer) {
        if (!customRenderer) return Axes.HANDHELD;
        if (PolearmItems.isSpear(stack)) return Axes.SPEAR;
        return (PolearmItems.isHalberd(stack) || PolearmItems.isStaff(stack)) ? Axes.HALBERD : Axes.HANDHELD;
    }
    public static Matrix4f displayCorrection(LivingEntity user, boolean left, boolean ysm) {
        var stack=user.getMainHandItem();
        var model=Minecraft.getInstance().getItemRenderer().getModel(stack,user.level(),user,user.getId());
        var pose=new PoseStack();
        if(ysm) pose.translate(0,-.0625,-.1);
        if (ysm) pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        else handToItem(pose, left);
        var actual=model.applyTransform(left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,pose,left);
        return displayCorrection(pose.last().pose(), axes(stack, actual.isCustomRenderer()));
    }
    public static Matrix4f displayCorrection(Matrix4f display, Axes itemAxes) {
        if(Math.abs(display.determinant())<1e-8f) return null;
        Vector3f blade = itemAxes.blade(), face = itemAxes.face(), grip = itemAxes.grip();
        Matrix3f axes=new Matrix3f(display);
        axes.transform(blade).normalize();axes.invert().transpose().transform(face).normalize();
        face.fma(-face.dot(blade),blade).normalize();
        Quaternionf align=basis(Axes.HALBERD.blade(), Axes.HALBERD.face())
            .mul(basis(blade,face).transpose()).getNormalizedRotation(new Quaternionf());
        return new Matrix4f().rotation(align).translate(display.transformPosition(grip).negate());
    }
    private static Matrix3f basis(Vector3f blade,Vector3f face) {
        return new Matrix3f().setColumn(0,blade).setColumn(1,new Vector3f(face).cross(blade)).setColumn(2,face);
    }
    static void handToItem(PoseStack pose, boolean left) {
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
        pose.translate((left ? -1 : 1) / 16f, .125f, -.625f);
    }
    public static boolean third(LivingEntity user,HumanoidArm hand,ModelPart arm,PoseStack pose,float partial){
        var f=PolearmAnimation.frame(user,partial,false);
        if(f==null || hand!=user.getMainArm()) return false;
        boolean left=hand==HumanoidArm.LEFT;
        Matrix4f correct=displayCorrection(user,left,false);
        if(correct==null) return false;
        var weapon=f.joint("weapon");
        Quaternionf authored=new Quaternionf(weapon.rot());
        boolean fadingSpear = f.usesSpearRig() && f.weight < 1;
        Quaternionf inverseArm = fadingSpear ? VanillaPolearmPose.rotation(f.joint("right_arm").rot(), left).conjugate()
                : new Quaternionf().rotationZYX(arm.zRot,arm.yRot,arm.xRot).conjugate();
        Vector3f offset = f.usesSpearRig()
                ? VanillaSpearPose.itemOffset(f, user, arm, left, weapon, authored).rotate(inverseArm).div(16)
                : new Vector3f((left?1:-1)/16f,9/16f,0);
        if (f.staff()) {
            Vector3f shoulder = f.joint("right_arm").pos();
            offset = new Vector3f(weapon.pos()).sub(shoulder).mul(left ? 1 : -1, -1, 1).rotate(inverseArm).div(16);
        }
        Quaternionf aim=VanillaPolearmPose.rotation(authored,left);
        aim.rotateZ(Mth.PI);
        Quaternionf local = inverseArm.mul(aim);
        Matrix4f result=new Matrix4f().translation(offset).rotate(local).mul(correct);
        float w=f.weight;
        Vector3f translation=result.getTranslation(new Vector3f()).mul(w);
        pose.translate(translation.x,translation.y,translation.z);
        if (fadingSpear) {
            Quaternionf display = correct.getNormalizedRotation(new Quaternionf());
            Quaternionf anchor = VanillaPolearmPose.rotation(f.fadeReference("right_arm"),left).conjugate()
                    .mul(VanillaPolearmPose.rotation(f.fadeReference("weapon"),left).rotateZ(Mth.PI)).mul(display);
            pose.mulPose(VanillaPolearmPose.weightedTurn(local.mul(display), anchor.w < 0, w));
        } else pose.mulPose(new Quaternionf().slerp(result.getNormalizedRotation(new Quaternionf()),w));
        return true;
    }
}
