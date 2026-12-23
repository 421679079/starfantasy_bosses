package com.starfantasy.bosses.client.yaya;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.util.RenderUtils;

public final class YayaRenderer extends GeoEntityRenderer<YayaEntity> {
    private static final ResourceLocation GEO = StarFantasyBossesMod.id("geo/entity/yaya.geo.json");
    private static final ResourceLocation SKIN = StarFantasyBossesMod.id("textures/entity/yaya.png");
    private static final ResourceLocation CLIPS = StarFantasyBossesMod.id("animations/entity/yaya.animation.json");
    private static final float HELD_SCALE = .48f;
    private static final float FOOD_SCALE = .24f;
    private static final float MODEL_SCALE = .60f;
    private static final float ROD_GRIP = -.34f;
    private static final float ROD_TIP = .405f;
    private static final float PICKAXE_SOCKET_SCALE = .79f;
    private static final float PICKAXE_SPRITE_SCALE = .85f;
    private static final String RIGHT_PICKAXE = "RightMiningLocator", LEFT_PICKAXE = "LeftMiningLocator";
    private PoseStack miningPickaxePose;

    public YayaRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<YayaEntity>() {
            @Override public ResourceLocation getModelResource(YayaEntity pet) { return GEO; }
            @Override public ResourceLocation getTextureResource(YayaEntity pet) { return SKIN; }
            @Override public ResourceLocation getAnimationResource(YayaEntity pet) { return CLIPS; }

            @Override
            public void setCustomAnimations(YayaEntity pet, long instanceId, AnimationState<YayaEntity> state) {
                boolean fishing = pet.fishingPhase() != 0;
                boolean trackHands = fishing || pet.isHuggingDoll();
                getBone("LeftHandLocator").ifPresent(hand -> hand.setTrackingMatrices(trackHands));
                getBone("RightHandLocator").ifPresent(hand -> hand.setTrackingMatrices(trackHands));
                getBone("Head01").ifPresent(head -> {
                    var angles = state.getData(DataTickets.ENTITY_MODEL_DATA);
                    float pitch = 0;
                    float yaw = 0;
                    if (!pet.isConsuming() && !pet.isSleeping() && !pet.isOpeningChest() && angles != null) {
                        pitch = Mth.clamp(angles.headPitch(), -30, 30) * Mth.DEG_TO_RAD;
                        yaw = Mth.clamp(Mth.wrapDegrees(angles.netHeadYaw()), -35, 35) * Mth.DEG_TO_RAD;
                    }
                    head.setRotX(head.getInitialSnapshot().getRotX() + pitch);
                    head.setRotY(head.getInitialSnapshot().getRotY() + yaw);
                });
            }
        });
        withScale(MODEL_SCALE); shadowRadius = .27F;
        addRenderLayer(new BlockAndItemGeoLayer<YayaEntity>(this) {
            @Override public void renderForBone(PoseStack pose, YayaEntity pet, GeoBone bone, RenderType type,
                    MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
                String name = bone.getName();
                if (name.equals(LEFT_PICKAXE) || name.equals(RIGHT_PICKAXE)) {
                    String mainSocket = pet.getMainArm() == HumanoidArm.LEFT ? LEFT_PICKAXE : RIGHT_PICKAXE;
                    if (pet.isMining() && name.equals(mainSocket)) {
                        miningPickaxePose = new PoseStack();
                        miningPickaxePose.last().pose().set(pose.last().pose());
                        miningPickaxePose.last().normal().set(pose.last().normal());
                        RenderUtils.translateToPivotPoint(miningPickaxePose, bone);
                    }
                } else {
                    super.renderForBone(pose, pet, bone, type, buffers, vertices, partial, light, overlay);
                }
            }

            @Override protected ItemStack getStackForBone(GeoBone bone, YayaEntity pet) {
                if (pet.isHuggingDoll() || pet.isSleeping() || pet.isOpeningChest() || pet.isMining() || pet.fishingPhase() != 0) return null;
                if (pet.isConsuming())
                    return bone.getName().equals("RightHandLocator") ? pet.eatingStack() : null;
                return switch (bone.getName()) {
                    case "LeftHandLocator" -> pet.getMainArm() == HumanoidArm.LEFT
                            ? pet.getMainHandItem() : pet.getOffhandItem();
                    case "RightHandLocator" -> pet.getMainArm() == HumanoidArm.RIGHT
                            ? pet.getMainHandItem() : pet.getOffhandItem();
                    default -> null;
                };
            }

            @Override protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, YayaEntity pet,
                    MultiBufferSource buffers, float partialTick, int packedLight, int packedOverlay) {
                if (stack.isEmpty()) return;
                boolean left = bone.getName().equals("LeftHandLocator");
                ItemDisplayContext display;
                if (pet.isConsuming()) {
                    pose.mulPose(Axis.YP.rotationDegrees(15));
                    pose.scale(FOOD_SCALE, FOOD_SCALE, FOOD_SCALE);
                    display = ItemDisplayContext.NONE;
                } else if (stack.getItem() instanceof BowItem) {
                    pose.mulPose(Axis.XP.rotationDegrees(-38));
                    pose.mulPose(Axis.YP.rotationDegrees(left ? -68 : -112));
                    pose.mulPose(Axis.ZP.rotationDegrees(40));
                    pose.scale(HELD_SCALE, HELD_SCALE, HELD_SCALE);
                    pose.translate(.21, -.105, 0);
                    display = ItemDisplayContext.NONE;
                } else {
                    if (stack.getItem() instanceof TieredItem) pose.translate(0, -.041, -.041);
                    else if (stack.canPerformAction(ToolActions.FISHING_ROD_CAST)) pose.translate(0, -.035, -.065);
                    pose.mulPose(Axis.XP.rotationDegrees(-90));
                    pose.scale(HELD_SCALE, HELD_SCALE, HELD_SCALE);
                    display = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                }
                var items = Minecraft.getInstance().getItemRenderer();
                items.renderStatic(pet, stack, display, left,
                        pose, buffers, pet.level(), packedLight, packedOverlay, pet.getId());
            }
        });
    }

    @Override protected void applyRotations(YayaEntity pet, PoseStack pose, float age, float yaw, float partial) {
        if (pet.isSleeping()) pose.translate(0, .13, 0);
        super.applyRotations(pet, pose, age, yaw, partial);
    }

    private static void renderMiningPickaxe(YayaEntity pet, ItemStack pickaxe, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.scale(PICKAXE_SOCKET_SCALE, PICKAXE_SOCKET_SCALE, PICKAXE_SOCKET_SCALE);
        pose.translate(0, -.5 / 16, -5.6 / 16);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(55));
        pose.scale(PICKAXE_SPRITE_SCALE, PICKAXE_SPRITE_SCALE, PICKAXE_SPRITE_SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(pet, pickaxe, ItemDisplayContext.NONE, false,
                pose, buffers, pet.level(), light, overlay, pet.getId());
    }

    private void renderDoll(YayaEntity pet, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = pet.hugAge(partial);
        if (age >= 90.6F) return;
        var left = getGeoModel().getBone("LeftHandLocator").orElse(null);
        var right = getGeoModel().getBone("RightHandLocator").orElse(null);
        if (left == null || right == null) return;
        var grip = left.getLocalSpaceMatrix().getTranslation(new Vector3f())
                .lerp(right.getLocalSpaceMatrix().getTranslation(new Vector3f()), .5F);
        float yaw = (180 - Mth.rotLerp(partial, pet.yBodyRotO, pet.yBodyRot)) * Mth.DEG_TO_RAD;
        float unit = MODEL_SCALE / 16;
        grip.add(new Vector3f(-.48F * smooth((age - 17) / 11), -.32F, -.2F).mul(unit).rotateY(yaw));
        var center = new Vector3f(-8.8F, 10.8F, -14).mul(unit).rotateY(yaw).lerp(grip, smooth(age / 14));
        float scale = 7.8F * unit * (1 - smooth((age - 83) / 7.6F));
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Axis.YP.rotation(yaw + Mth.PI + .08F));
        getGeoModel().getBone("UpBody").ifPresent(body -> pose.mulPose(Axis.ZP.rotation(-.9F * body.getRotZ())));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(pet, pet.eatingStack(), ItemDisplayContext.NONE, false,
                pose, buffers, pet.level(), light, OverlayTexture.NO_OVERLAY, pet.getId());
        pose.popPose();
    }

    private static float smooth(float fraction) {
        float t = Mth.clamp(fraction, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private void renderFishingRod(YayaEntity pet, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var rod = pet.getMainHandItem();
        if (!rod.canPerformAction(ToolActions.FISHING_ROD_CAST)) return;
        var left = getGeoModel().getBone("LeftHandLocator").orElse(null);
        var right = getGeoModel().getBone("RightHandLocator").orElse(null);
        if (left == null || right == null || !left.isTrackingMatrices() || !right.isTrackingMatrices()) return;
        boolean leftMain = pet.getMainArm() == HumanoidArm.LEFT;
        var grip = (leftMain ? left : right).getLocalSpaceMatrix().getTranslation(new Vector3f());
        var support = (leftMain ? right : left).getLocalSpaceMatrix().getTranslation(new Vector3f());
        var direction = support.sub(grip);
        if (direction.lengthSquared() < 1.0e-6f) return;
        direction.normalize();

        float scale = HELD_SCALE * MODEL_SCALE;
        double horizontal = Math.hypot(direction.x, direction.z);
        pose.pushPose();
        pose.translate(grip.x, grip.y, grip.z);
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(-direction.z, direction.x)));
        pose.mulPose(Axis.ZP.rotation((float)(Math.atan2(direction.y, horizontal) - Math.PI / 4)));
        pose.scale(scale, scale, scale);
        pose.translate(-ROD_GRIP, -ROD_GRIP, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(pet, rod, ItemDisplayContext.NONE, false,
                pose, buffers, pet.level(), light, OverlayTexture.NO_OVERLAY, pet.getId());
        pose.popPose();

        double length = (ROD_TIP - ROD_GRIP) * scale * Math.sqrt(2);
        pet.setClientRodTip(pet.getPosition(partial).add(grip.x, grip.y, grip.z)
                .add(new Vec3(direction.x, direction.y, direction.z).scale(length)));
    }

    @Override public void render(YayaEntity pet, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        miningPickaxePose = null;
        super.render(pet, yaw, partial, pose, buffers, light);
        var pickaxePose = miningPickaxePose;
        miningPickaxePose = null;
        if (!pet.isInvisibleTo(Minecraft.getInstance().player)) {
            if (pet.isHuggingDoll()) {
                renderDoll(pet, partial, pose, buffers, light);
            } else if (pickaxePose != null && pet.getMainHandItem().canPerformAction(ToolActions.PICKAXE_DIG)) {
                renderMiningPickaxe(pet, pet.getMainHandItem(), pickaxePose, buffers, light, OverlayTexture.NO_OVERLAY);
            } else if (pet.fishingPhase() != 0) {
                renderFishingRod(pet, partial, pose, buffers, light);
            }
        }
        if (!pet.isSleeping() || !pet.isAlive() || pet.isInvisible()) return;
        var font = Minecraft.getInstance().font;
        float time = (pet.tickCount + partial) / 20F;
        for (int i = 0; i < 3; i++) {
            float age = (time + i * 1.2F) % 3.6F;
            float progress = age / 3.6F;
            float alpha = Math.min(1F, Math.min(age / .22F, (3.6F - age) / .6F));
            if (alpha < .02F) continue;
            pose.pushPose();
            pose.translate(0, .28F, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.translate(-.12F - .55F * progress, .10F + .65F * progress, 0);
            float scale = .035F * (.6F + progress);
            pose.scale(-scale, -scale, scale);
            font.drawInBatch("z", 0, 0, ((int)(alpha * 255) << 24) | 0x826A98, false, pose.last().pose(),
                    buffers, Font.DisplayMode.NORMAL, 0, light);
            pose.popPose();
        }
    }

    @Override public RenderType getRenderType(YayaEntity pet, ResourceLocation texture, MultiBufferSource buffers, float partial) {
        return RenderType.entityTranslucent(texture);
    }
    @Override public Color getRenderColor(YayaEntity pet, float partial, int packedLight) {
        return Color.ofRGBA(1F,1F,1F,pet.opacity(partial));
    }
}
