package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.WeaponGuardAnimation;
import com.starfantasy.bosses.client.StarsteelSlamPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PolearmCameraTracks {
    private PolearmCameraTracks() {}
    public static boolean apply(AbstractClientPlayer player, ItemStack stack, float partial,
            PoseStack.Pose camera, PoseStack hand) {
        if (camera == null || !stack.is(player.getMainHandItem().getItem()) || player.isUsingItem()) return false;
        var frame = PolearmAnimation.firstPersonFrame(player, partial);
        if (frame == null) return false;
        float weight = frame.firstPersonWeight();
        if (weight <= 0 || WeaponGuardAnimation.firstPerson(player, partial) != null
                || !frame.usesSpearRig() && StarsteelSlamPose.sample(player, partial) != null) return false;
        var mc = Minecraft.getInstance();
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        var item = mc.getItemRenderer().getModel(stack, player.level(), player, player.getId());
        var first = new PoseStack();
        var actual = item.applyTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, first, left);
        Matrix4f display = first.last().pose();
        if (Math.abs(display.determinant()) < 1e-8f) return false;
        var grip = frame.firstPersonGrip();
        var p = grip.pos();
        var q = grip.rot();
        if (left) { p.x = -p.x; q.set(q.x, -q.y, -q.z, q.w); }
        var axes = PolearmGrip.axes(stack, actual.isCustomRenderer());
        var toForward = new Quaternionf().rotationTo(axes.blade().normalize(), new Vector3f(0, 0, -1));
        Matrix4f result = new Matrix4f().translation(p).rotate(q).rotate(toForward)
                .scale(display.getScale(new Vector3f())).translate(axes.grip().negate());
        if (weight < 1) {
            Matrix4f ordinary = camera.pose().invert(new Matrix4f()).mul(hand.last().pose()).mul(display);
            Vector3f position = ordinary.getTranslation(new Vector3f()).lerp(result.getTranslation(new Vector3f()), weight);
            Quaternionf turn = ordinary.getUnnormalizedRotation(new Quaternionf()).normalize()
                    .slerp(result.getUnnormalizedRotation(new Quaternionf()).normalize(), weight);
            Vector3f size = ordinary.getScale(new Vector3f()).lerp(result.getScale(new Vector3f()), weight);
            result.translationRotateScale(position, turn, size);
        }
        result.mul(display.invert(new Matrix4f()));
        float determinant = result.determinant3x3();
        if (Math.abs(determinant) < 1e-8f) return false;
        hand.last().pose().set(camera.pose()).mul(result);
        hand.last().normal().set(camera.normal()).mul(result.normal(new Matrix3f()).scale((float)Math.cbrt(Math.abs(determinant))));
        return true;
    }
}
