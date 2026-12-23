package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.client.halo.CreationHaloRenderer;
import com.starfantasy.library.vfx.client.afterimage.StarFantasyAfterimageClient;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class MirrorBossRenderer extends LivingEntityRenderer<MirrorBossEntity, PlayerModel<MirrorBossEntity>> {
    private static final float FLIGHT_SPIN_DEGREES_PER_TICK = 48.0F;
    private static final Map<Integer, Integer> LAST_FLIGHT_RENDER_DEBUG_TICK = new HashMap<>();
    private static final Map<Integer, Boolean> LAST_CENTER_STAR_ACTIVE = new HashMap<>();

    private final PlayerModel<MirrorBossEntity> defaultModel;
    private final PlayerModel<MirrorBossEntity> slimModel;
    private MultiBufferSource mainHaloBuffer;

    public MirrorBossRenderer(EntityRendererProvider.Context context) {
        super(context, new com.starfantasy.mirrorboss.client.blade.MirrorBladePlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.defaultModel = this.model;
        this.slimModel = new com.starfantasy.mirrorboss.client.blade.MirrorBladePlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new com.starfantasy.mirrorboss.client.blade.MirrorBladeLayer(this));
        this.addLayer(new RenderLayer<MirrorBossEntity, PlayerModel<MirrorBossEntity>>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, MirrorBossEntity boss,
                               float limbSwing, float limbAmount, float partialTick, float age, float headYaw, float headPitch) {
                if (mainHaloBuffer != null) renderCreationHalo(boss, partialTick, pose, mainHaloBuffer);
            }
        });
    }

    @Override
    public void render(MirrorBossEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float beforeYRot = entity.getYRot();
        float beforeBody = entity.yBodyRot;
        float beforeHead = entity.yHeadRot;
        float beforeXRot = entity.getXRot();
        entity.applyMirrorSyncedFlightRotation();
        float renderYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        this.debugFlightRender(entity, entityYaw, renderYaw, partialTick, beforeYRot, beforeXRot, beforeBody, beforeHead);
        boolean centerStarActive = entity.isMirrorFlightCenterStarActive();
        this.clearCenterStarVisualStateOnTransition(entity, centerStarActive);
        float alpha = entity.isMirrorRenderHidden() ? 0.0F : entity.getMirrorRenderAlpha();
        if (alpha <= 0.01F) {
            return;
        }
        this.renderAfterimages(entity, partialTick, poseStack, buffer, packedLight);
        MultiBufferSource renderBuffer = alpha >= 0.995F
                ? buffer
                : new TintedMultiBufferSource(buffer, 1.0F, 1.0F, 1.0F, alpha);
        poseStack.pushPose();
        this.applyFlightRoll(entity, partialTick, poseStack);
        YsmMirrorBossClientBridge.RenderResult ysmRender = YsmMirrorBossClientBridge.renderMirrorBoss(
                entity, renderYaw, partialTick, poseStack, renderBuffer, packedLight);
        if (ysmRender == YsmMirrorBossClientBridge.RenderResult.FALLBACK) {
            this.model = this.isSlim(entity) ? this.slimModel : this.defaultModel;
            poseStack.pushPose();
            this.applyFallbackSeatOffset(entity, poseStack);
            MultiBufferSource previousHaloBuffer = this.mainHaloBuffer;
            this.mainHaloBuffer = buffer;
            try {
                super.render(entity, renderYaw, partialTick, poseStack, renderBuffer, packedLight);
            } finally {
                this.mainHaloBuffer = previousHaloBuffer;
                poseStack.popPose();
            }
        } else if (ysmRender == YsmMirrorBossClientBridge.RenderResult.RENDERED) {
            poseStack.pushPose();
            CreationHaloRenderer.applyYsmMount(poseStack, entity, partialTick);
            renderCreationHalo(entity, partialTick, poseStack, buffer);
            poseStack.popPose();
        }
        if (centerStarActive) {
            MirrorBossCenterStarRenderer.renderAttached(entity, entity.getId(), entity.tickCount,
                    partialTick, poseStack, renderBuffer);
        }
        poseStack.popPose();
    }

    private static void renderCreationHalo(MirrorBossEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffer) {
        if (entity.getType() != MirrorBossEntityRegistry.MIRROR_BOSS.get()
                || entity.isInvisible() || entity.isMirrorRenderHidden()) return;
        int color = Mth.clamp(entity.getMirrorPhase(), 1, 4) - 1;
        CreationHaloRenderer.renderAttached(pose, buffer, color,
                entity.level().getGameTime() + (double)partialTick, entity.getMirrorRenderAlpha());
    }

    @Override
    protected void setupRotations(MirrorBossEntity entity, PoseStack poseStack, float age, float yaw, float partialTick) {
        super.setupRotations(entity, poseStack, age, yaw, partialTick);
        boolean swordAction = com.starfantasy.mirrorboss.item.MirrorBladeItem.isBlade(entity.getMainHandItem())
                && com.starfantasy.mirrorboss.client.blade.MirrorBladeNativeAnimation.sample(entity, partialTick, 0).attacking();
        if (entity.isFallFlying() && !swordAction) {
            float flight = entity.getFallFlyingTicks() + partialTick;
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.clamp(flight * flight / 100F, 0, 1)
                    * (-90F - entity.getXRot())));
        }
    }

    private void applyFallbackSeatOffset(MirrorBossEntity entity, PoseStack poseStack) {
        if (entity.isMirrorUnengaged() && !entity.isPassenger()) poseStack.translate(0, -.70, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossEntity entity) {
        Optional<UUID> targetUuid = entity.getMirrorTargetUuid();
        if (targetUuid.isPresent()) {
            PlayerInfo playerInfo = this.getPlayerInfo(targetUuid.get());
            if (playerInfo != null) {
                return playerInfo.getSkinLocation();
            }
            return DefaultPlayerSkin.getDefaultSkin(targetUuid.get());
        }
        return DefaultPlayerSkin.getDefaultSkin(entity.getUUID());
    }

    private boolean isSlim(MirrorBossEntity entity) {
        Optional<UUID> targetUuid = entity.getMirrorTargetUuid();
        if (targetUuid.isEmpty()) {
            return false;
        }
        PlayerInfo playerInfo = this.getPlayerInfo(targetUuid.get());
        return playerInfo != null && "slim".equals(playerInfo.getModelName());
    }

    private PlayerInfo getPlayerInfo(UUID uuid) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() == null) {
            return null;
        }
        return minecraft.getConnection().getPlayerInfo(uuid);
    }

    private void debugFlightRender(MirrorBossEntity entity, float entityYaw, float renderYaw, float partialTick,
                                   float beforeYRot, float beforeXRot, float beforeBody, float beforeHead) {
        if (!MirrorBossSkillConfig.settings().debugLog || !entity.hasMirrorFlightRotation()) {
            return;
        }
        int tick = entity.tickCount;
        if (tick % 2 != 0 || LAST_FLIGHT_RENDER_DEBUG_TICK.getOrDefault(entity.getId(), Integer.MIN_VALUE) == tick) {
            return;
        }
        LAST_FLIGHT_RENDER_DEBUG_TICK.put(entity.getId(), tick);
        Float motionYaw = MirrorBossEntity.yawFromHorizontalDirection(entity.getDeltaMovement());
        StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} FACING_DIAG client_render tick={} partial={} entityYawArg={} renderYaw={} flightYaw={} flightPitch={} beforeYRot={} beforeXRot={} beforeBody={} beforeHead={} afterYRot={} afterXRot={} afterBody={} afterHead={} motionYaw={} spin={} bank={} pos={} delta={}.",
                entity.getStringUUID(), tick, partialTick, entityYaw, renderYaw, entity.getMirrorFlightYaw(),
                entity.getMirrorFlightPitch(), beforeYRot, beforeXRot, beforeBody, beforeHead, entity.getYRot(),
                entity.getXRot(), entity.yBodyRot, entity.yHeadRot, motionYaw, entity.isMirrorFlightSpinActive(),
                entity.getMirrorFlightBankDegrees(), entity.position(), entity.getDeltaMovement());
    }

    private void applyFlightRoll(MirrorBossEntity entity, float partialTick, PoseStack poseStack) {
        float roll = entity.getMirrorFlightBankDegrees();
        if (entity.isMirrorFlightSpinActive()) {
            roll += (entity.tickCount + partialTick) * FLIGHT_SPIN_DEGREES_PER_TICK;
        }
        if (Math.abs(roll) < 0.01F) {
            return;
        }

        poseStack.translate(0.0D, entity.getBbHeight() * 0.52D, 0.0D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        poseStack.translate(0.0D, -entity.getBbHeight() * 0.52D, 0.0D);
    }

    private void clearCenterStarVisualStateOnTransition(MirrorBossEntity entity, boolean centerStarActive) {
        int id = entity.getId();
        boolean wasActive = LAST_CENTER_STAR_ACTIVE.getOrDefault(id, false);
        if (centerStarActive && !wasActive) {
            MirrorBossCenterStarRenderer.clearVisualState(id);
        } else if (!centerStarActive && wasActive) {
            MirrorBossCenterStarRenderer.clearVisualState(id);
        }
        LAST_CENTER_STAR_ACTIVE.put(id, centerStarActive);
    }

    private void renderAfterimages(MirrorBossEntity entity, float partialTick, PoseStack poseStack,
                                   MultiBufferSource buffer, int packedLight) {
        Vec3 currentRenderPosition = new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );

        for (StarFantasyAfterimageClient.Afterimage afterimage : StarFantasyAfterimageClient.snapshotsFor(entity)) {
            float alpha = afterimage.alpha(partialTick);
            if (alpha <= 0.01F) {
                continue;
            }

            Vec3 offset = afterimage.position().subtract(currentRenderPosition);
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            MultiBufferSource tintedBuffer = new TintedMultiBufferSource(
                    buffer,
                    afterimage.red(),
                    afterimage.green(),
                    afterimage.blue(),
                    alpha
            );
            if (!YsmMirrorBossClientBridge.tryRenderAfterimage(entity, afterimage, partialTick, poseStack,
                    tintedBuffer, packedLight)) {
                this.model = this.isSlim(entity) ? this.slimModel : this.defaultModel;
                this.applyFallbackSeatOffset(entity, poseStack);
                super.render(entity, afterimage.yaw(), partialTick, poseStack, tintedBuffer, packedLight);
            }
            poseStack.popPose();
        }
    }
}
