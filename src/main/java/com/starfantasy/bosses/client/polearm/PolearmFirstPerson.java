package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PolearmFirstPerson {
    private PolearmFirstPerson() {}

    public static boolean apply(LivingEntity player, ItemStack rendered, PoseStack poses, float partial) {
        if (!rendered.is(player.getMainHandItem().getItem())) return false;
        var frame = PolearmAnimation.firstPersonFrame(player, partial);
        if (frame == null || frame.usesSpearRig()) return false;
        if (frame.staff()) return true;

        var grip = frame.projectedFirstPersonGrip();
        var rest = frame.restGrip();
        var offset = new Vector3f(grip.pos()).sub(rest.pos());
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        float weight = frame.weight;

        poses.translate(weight * side * Mth.clamp(offset.x / 50, -.40f, .20f),
                weight * Mth.clamp(offset.y / 46, -.22f, .31f),
                weight * Mth.clamp(offset.z / 43, -.52f, .22f));
        var restPose = new PoseStack();
        restPose.translate(side * .56f, -.52f, -.72f);
        var model = Minecraft.getInstance().getItemRenderer().getModel(rendered, player.level(), player, player.getId());
        var context = left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        var actual = model.applyTransform(context, restPose, left);
        var display = restPose.last().pose();
        if (Math.abs(display.determinant()) < 1e-8f) return true;
        var axes = PolearmGrip.axes(rendered, actual.isCustomRenderer());
        var blade = display.transformDirection(axes.blade()).normalize();
        var pivot = display.transformPosition(axes.grip());
        var aim = grip.rot().transform(new Vector3f(0, 0, -1));
        if (frame.verticalPlunge()) {
            float pitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
            aim.set(0, -Mth.cos(pitch), -Mth.sin(pitch));
        } else aim.set(side * (aim.x - .18f), .30f + .68f * aim.y, Math.min(-.58f, aim.z)).normalize();
        poses.translate(weight * (side * .42f - pivot.x), weight * (-.33f - pivot.y),
                weight * (-.82f - pivot.z));
        poses.translate(pivot.x, pivot.y, pivot.z);
        poses.mulPose(new Quaternionf().slerp(new Quaternionf().rotationTo(blade, aim), weight));
        poses.translate(-pivot.x, -pivot.y, -pivot.z);
        return true;
    }
}
