package com.starfantasy.mirrorboss.client.blade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.item.MirrorBladeItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.joml.Matrix3f;

public final class MirrorBladeLayer extends RenderLayer<MirrorBossEntity, PlayerModel<MirrorBossEntity>> {
    public MirrorBladeLayer(RenderLayerParent<MirrorBossEntity, PlayerModel<MirrorBossEntity>> parent) { super(parent); }
    @Override public void render(PoseStack pose, MultiBufferSource buffer, int light, MirrorBossEntity boss,
                                 float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!MirrorBladeItem.isBlade(boss.getMainHandItem()) || !(getParentModel() instanceof MirrorBladePlayerModel model)) return;
        if (!model.articulated()) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            pose.translate(.32, .75, .05);
            pose.mulPose(Axis.XP.rotationDegrees(boss.isFallFlying() ? -78 : -12));
            drawWeapon(pose, buffer, light, false, true, true, true);
            pose.popPose();
            return;
        }
        draw(pose, buffer, light, model, "LeftWaistLocator", false, true, true);
        draw(pose, buffer, light, model, "BladeLocator", true, true, false);
        draw(pose, buffer, light, model, "SheathLocator", false, false, true);
    }
    private static void draw(PoseStack pose, MultiBufferSource buffer, int light, MirrorBladePlayerModel model,
                             String name, boolean held, boolean blade, boolean sheath) {
        if (!model.visible(name)) return;
        pose.pushPose();
        var transform = model.locator(name);
        pose.mulPoseMatrix(transform); pose.last().normal().mul(transform.get3x3(new Matrix3f()));
        drawWeapon(pose, buffer, light, held, blade, sheath, false);
        pose.popPose();
    }
    private static void drawWeapon(PoseStack pose, MultiBufferSource buffer, int light,
                                   boolean held, boolean blade, boolean sheath, boolean vanillaAxes) {
        pose.translate(0, held ? .035 : .025, held ? 0 : -.6);
        pose.scale(.01F,.01F,.01F);
        pose.mulPose(Axis.YP.rotationDegrees(-90)); pose.mulPose((held ? Axis.XP : Axis.ZP).rotationDegrees(180));
        if (vanillaAxes) pose.mulPose(Axis.XP.rotationDegrees(180));
        if (blade) MirrorBladeAssets.draw(pose, buffer, light, "blade");
        if (sheath) MirrorBladeAssets.draw(pose, buffer, light, "sheath");
    }
}
