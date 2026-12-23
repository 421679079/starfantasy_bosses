package com.starfantasy.mirrorboss.client.blade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.item.MirrorBladeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.*;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.RenderUtils;
import java.util.*;

public final class MirrorBladePlayerModel extends PlayerModel<MirrorBossEntity> {
    private static final float DEG = (float)java.lang.Math.PI / 180;
    private final boolean slim;
    private boolean active, articulated;
    private int generation = -1;
    private BakedGeoModel rig;
    private final Map<String, GeoBone> bones = new LinkedHashMap<>();
    private final Map<String, Matrix4f> locators = new HashMap<>();
    private String animation = "";

    public MirrorBladePlayerModel(ModelPart root, boolean slim) { super(root, slim); this.slim = slim; }
    private void load() {
        if (generation == MirrorBladeNativeAnimation.generation()) return;
        var file = MirrorBladeAssets.location("cc0/" + (slim ? "alex" : "steve") + ".geo.json");
        rig = BakedModelFactory.DEFAULT_FACTORY.constructGeoModel(GeometryTree.fromModel(FileLoader.loadModelFile(file, Minecraft.getInstance().getResourceManager())));
        bones.clear();
        rig.topLevelBones().forEach(this::index);
        generation = MirrorBladeNativeAnimation.generation();
    }
    private void index(GeoBone bone) {
        bone.saveInitialSnapshot();
        bones.put(bone.getName(), bone); bone.getChildBones().forEach(this::index);
    }
    @Override public void setupAnim(MirrorBossEntity boss, float swing, float amount, float age, float yaw, float pitch) {
        boolean forwardRun = boss instanceof MirrorBossFutureShadowEntity shadow && shadow.hasPhase2VisualForwardInput();
        riding = boss.isPassenger() || boss.isMirrorUnengaged();
        leftArmPose = rightArmPose = ArmPose.EMPTY;
        if (boss.isMirrorBowVisualActive()) {
            if (boss.getMainArm() == HumanoidArm.RIGHT) rightArmPose = ArmPose.BOW_AND_ARROW;
            else leftArmPose = ArmPose.BOW_AND_ARROW;
        }
        if (forwardRun) { swing = age * .9F; amount = 1; }
        else if (boss.isMirrorVisualActionLocked() || riding || boss.isMirrorCreativeFlyingVisualActive() || boss.isFallFlying()) amount = 0;
        super.setupAnim(boss, swing, amount, age, yaw, pitch);
        var frame = MirrorBladeItem.isBlade(boss.getMainHandItem())
                ? MirrorBladeNativeAnimation.sample(boss, age - boss.tickCount, amount) : null;
        articulated = frame != null && frame.attacking(); active = articulated;
        animation = frame == null ? (boss.hurtTime > 0 ? "attacked" : "vanilla") : frame.animation();
        locators.clear();
        if (!articulated) {
            if (boss.hurtTime > 0) {
                float recoil = Mth.sin(Mth.clamp((boss.hurtDuration - boss.hurtTime + age - boss.tickCount)
                        / Math.max(1F, boss.hurtDuration), 0, 1) * Mth.PI);
                body.xRot -= recoil * .16F; head.xRot += recoil * .16F;
                rightArm.xRot -= recoil * .25F; leftArm.xRot -= recoil * .25F;
                jacket.copyFrom(body); hat.copyFrom(head);
                rightSleeve.copyFrom(rightArm); leftSleeve.copyFrom(leftArm);
            }
            return;
        }
        load();
        bones.forEach((name, bone) -> {
            var bind = bone.getInitialSnapshot();
            bone.setRotX(bind.getRotX()); bone.setRotY(bind.getRotY()); bone.setRotZ(bind.getRotZ());
            bone.setPosX(0); bone.setPosY(0); bone.setPosZ(0);
            float scale = name.equals("BladeLocator") || name.equals("SheathLocator") ? 0 : 1;
            bone.setScaleX(scale); bone.setScaleY(scale); bone.setScaleZ(scale);
            var channel = frame.bones().get(name);
            if (channel == null) return;
            var r = channel.rotation(); var p = channel.position(); var s = channel.scale();
            bone.setRotX(bind.getRotX() - r[0]*DEG); bone.setRotY(bind.getRotY() - r[1]*DEG); bone.setRotZ(bind.getRotZ() + r[2]*DEG);
            bone.setPosX(p[0]); bone.setPosY(p[1]); bone.setPosZ(p[2]);
            bone.setScaleX(s[0]); bone.setScaleY(s[1]); bone.setScaleZ(s[2]);
        });
        GeoBone face = bones.get("Face");
        if (face != null) { face.setHidden(true); face.setChildrenHidden(true); }
        var pose = new PoseStack(); toBedrock(pose);
        for (var root : rig.topLevelBones()) capture(pose, root);
    }
    private static void toBedrock(PoseStack pose) { pose.translate(0, 1.5, 0); pose.scale(-1, -1, 1); }
    private void capture(PoseStack pose, GeoBone bone) {
        pose.pushPose();
        RenderUtils.translateMatrixToBone(pose, bone); RenderUtils.translateToPivotPoint(pose, bone);
        RenderUtils.rotateMatrixAroundBone(pose, bone); RenderUtils.scaleMatrixForBone(pose, bone);
        locators.put(bone.getName(), new Matrix4f(pose.last().pose()));
        RenderUtils.translateAwayFromPivotPoint(pose, bone);
        for (var child : bone.getChildBones()) capture(pose, child);
        pose.popPose();
    }
    public Matrix4f locator(String name) { return new Matrix4f(locators.getOrDefault(name, new Matrix4f())); }
    public boolean visible(String name) {
        if (!articulated) return false;
        var bone = bones.get(name);
        return bone != null && (bone.getScaleX() != 0 || bone.getScaleY() != 0 || bone.getScaleZ() != 0);
    }
    public String animation() { return animation; }
    public boolean articulated() { return articulated; }
    public int boneCount() { return bones.size(); }
    @Override public void translateToHand(HumanoidArm arm, PoseStack pose) {
        if (!articulated) { super.translateToHand(arm, pose); return; }
        Matrix4f matrix = locator(arm == HumanoidArm.RIGHT ? "RightHandLocator" : "LeftHandLocator");
        pose.mulPoseMatrix(matrix); pose.last().normal().mul(matrix.get3x3(new Matrix3f()));
    }
    @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!articulated) { super.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha); return; }
        pose.pushPose(); toBedrock(pose);
        for (var bone : rig.topLevelBones()) renderBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
    private void renderBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        if (bone.getScaleX() == 0 && bone.getScaleY() == 0 && bone.getScaleZ() == 0) return;
        pose.pushPose(); RenderUtils.prepMatrixForBone(pose, bone);
        if (!bone.isHidden()) for (var cube : bone.getCubes()) {
            pose.pushPose(); RenderUtils.translateToPivotPoint(pose, cube); RenderUtils.rotateMatrixAroundCube(pose, cube); RenderUtils.translateAwayFromPivotPoint(pose, cube);
            for (var quad : cube.quads()) {
                if (quad == null) continue;
                Vector3f normal = new Vector3f(quad.normal()); RenderUtils.fixInvertedFlatCube(cube, normal);
                normal.mul(pose.last().normal()).normalize();
                for (var vertex : quad.vertices()) {
                    var v = vertex.position();
                    buffer.vertex(pose.last().pose(), v.x(), v.y(), v.z()).color(r,g,b,a).uv(vertex.texU(),vertex.texV())
                            .overlayCoords(overlay).uv2(light).normal(normal.x(),normal.y(),normal.z()).endVertex();
                }
            }
            pose.popPose();
        }
        if (!bone.isHidingChildren()) for (var child : bone.getChildBones()) renderBone(pose, child, buffer, light, overlay, r,g,b,a);
        pose.popPose();
    }
}
