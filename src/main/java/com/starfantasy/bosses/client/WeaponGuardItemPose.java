package com.starfantasy.bosses.client;

import com.starfantasy.bosses.item.WeaponProfiles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.polearm.PolearmGrip;
import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class WeaponGuardItemPose {
    static final ResourceLocation HALBERD_BASE = StarFantasyBossesMod.id("item/halberd_base");
    private WeaponGuardItemPose() {}

    private static Matrix4f inverseRest(int side) {
        return new Matrix4f().translate(side*.56f, -.52f, -.72f)
                .translate(side*1.13f/16, 3.2f/16, 1.13f/16)
                .rotateY(rad(-90)).rotateZ(rad(25)).scale(.68f).invert();
    }

    private static final Matrix4f FIRST_RIGHT = inverseRest(1), FIRST_LEFT = inverseRest(-1);

    public static void first(LivingEntity player, ItemStack stack, PoseStack poses, float partial) {
        if (StarsteelSlamPose.sample(player, partial) != null) return;
        var p = WeaponGuardAnimation.firstPerson(player, partial);
        if (p == null || p.guard() <= 0 || !WeaponProfiles.allowsGuard(stack)
                || !stack.is(player.getMainHandItem().getItem())) return;
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        var target = firstTransform(side, p.impact());
        blend(poses, target, p.guard());
        float scale = Mth.lerp(p.guard(), 1, target.getScale(new Vector3f()).x);
        poses.scale(scale, scale, scale);
    }

    static Matrix4f firstTransform(int side, float impact) {
        var target = new Matrix4f().translation(side*.44f, -.33f-.06f*impact, -1.02f)
                .rotateZ(rad(side*(103+20*impact))).rotateY(rad(-12*side));
        if (side < 0) target.rotateY(rad(180));
        return target.scale(.79f).translate(.34f, .34f, 0).mul(side == 1 ? FIRST_RIGHT : FIRST_LEFT);
    }

    public static void third(LivingEntity player, HumanoidArm hand, ModelPart arm, PoseStack poses, float partial) {
        if (hand != player.getMainArm()) return;
        var slam = StarsteelSlamPose.sample(player, partial);
        if (slam != null) {
            poses.translate(0, .625, 0);
            poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(slam.weight() *
                    Mth.lerp(slam.strike(), 36 * slam.raised(), 78)));
            poses.translate(0, -.625, 0);
            return;
        }
        var p = WeaponGuardAnimation.sample(player, partial);
        if (p == null) {
            PolearmGrip.third(player, hand, arm, poses, partial);
            return;
        }
        boolean left = hand == HumanoidArm.LEFT;
        var correction = PolearmGrip.displayCorrection(player, left, false);
        if (correction == null) return;
        var weapon = p.player().joint("weapon");
        Vector3f pos = weapon.pos().mul(left ? 1 : -1, -1, 1).div(16);
        Quaternionf turn = weapon.rot();
        if (left) turn.set(turn.x, -turn.y, -turn.z, turn.w);
        float scale = Mth.lerp(p.weight(), 1, weapon.scaleZ());
        correction.m32(correction.m32() * scale);
        var target = new Matrix4f().translation(pos).rotateZ(Mth.PI).rotate(turn).mul(correction);
        blend(poses, target, p.weight());
        if (scale != 1) poses.scale(1, 1, scale);
    }

    private static Matrix4f firstPersonDisplay(BakedModel model, ItemDisplayContext context, boolean left) {
        var display = new PoseStack();
        if (!model.applyTransform(context, display, left).isCustomRenderer()) return null;
        Matrix4f matrix = display.last().pose();
        return Math.abs(matrix.determinant()) < 1e-8f ? null : matrix;
    }

    public static void alignFirstPersonLance(LivingEntity player, ItemStack stack, PoseStack poses, float partial) {
        if (!PolearmItems.isSpear(stack)) return;
        var guard = WeaponGuardAnimation.firstPerson(player, partial);
        if (guard == null || guard.guard() <= 0) return;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        ItemDisplayContext context = left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        var mc = Minecraft.getInstance();
        Matrix4f lance = firstPersonDisplay(mc.getItemRenderer().getModel(stack, player.level(), player, player.getId()), context, left);
        Matrix4f halberd = firstPersonDisplay(mc.getModelManager().getModel(HALBERD_BASE), context, left);
        if (lance == null || halberd == null) return;

        Quaternionf from = lance.getUnnormalizedRotation(new Quaternionf()).normalize();
        Quaternionf to = halberd.getUnnormalizedRotation(new Quaternionf()).normalize()
                .rotateTo(PolearmGrip.Axes.SPEAR.blade(), PolearmGrip.Axes.HALBERD.blade());
        Quaternionf turn = new Quaternionf(from).slerp(to, guard.guard()).mul(from.conjugate());
        Vector3f grip = lance.transformPosition(PolearmGrip.Axes.SPEAR.grip());
        Vector3f goal = halberd.transformPosition(PolearmGrip.Axes.HALBERD.grip());
        Vector3f duringGuard = new Vector3f(grip).lerp(goal, guard.guard());
        poses.translate(duringGuard.x, duringGuard.y, duringGuard.z);
        poses.mulPose(turn);
        poses.translate(-grip.x, -grip.y, -grip.z);
    }

    private static void blend(PoseStack poses, Matrix4f target, float weight) {
        poses.translate(weight*target.m30(), weight*target.m31(), weight*target.m32());
        var rotation = target.getUnnormalizedRotation(new Quaternionf()).normalize();
        poses.mulPose(new Quaternionf().slerp(rotation, weight));
    }

    private static float rad(float angle) { return angle * Mth.DEG_TO_RAD; }
}
