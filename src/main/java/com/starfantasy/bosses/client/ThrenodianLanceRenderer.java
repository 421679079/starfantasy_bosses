package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.ThrenodianLanceItem;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ThrenodianLanceRenderer extends GeoItemRenderer<ThrenodianLanceItem> {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/item/weapon/threnodian_lance.png");
    private static final RenderType GLOW = RenderType.eyes(ThrenodianLanceMesh.EMISSIVE);
    private boolean emissivePass;
    private final MultiBufferSource.BufferSource flameBuffers = MultiBufferSource.immediate(new BufferBuilder(65536));

    public ThrenodianLanceRenderer() {
        super(new DefaultedItemGeoModel<>(StarFantasyBossesMod.id("threnodian_lance")) {
            @Override public ResourceLocation getModelResource(ThrenodianLanceItem item) {
                return ThrenodianLanceMesh.enabled() ? ThrenodianLanceMesh.MESH_MODEL : super.getModelResource(item);
            }

            @Override public ResourceLocation getTextureResource(ThrenodianLanceItem item) {
                return TEXTURE;
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override protected RenderType getRenderType(ThrenodianLanceItem item) {
                return GLOW;
            }
        });
    }

    @SubscribeEvent
    public static void registerUsePose(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(StarFantasyBossItemRegistry.THRENODIAN_LANCE.get(),
                StarFantasyBossesMod.id("charging"), (stack, level, holder, seed) ->
                        holder != null && holder.getUseItem() == stack ? 1F : 0F));
    }

    @Override public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer vertices, int light,
            int overlay, float red, float green, float blue, float alpha) {
        if (bone.isHidden()) return;
        if (ThrenodianLanceMesh.enabled()) {
            var mesh = ThrenodianLanceMesh.get(bone.getName(), emissivePass);
            if (mesh != null) renderCube(pose, mesh, vertices, light, overlay, red, green, blue, alpha);
        } else if (emissivePass) {
            for (var cube : ThrenodianLanceMesh.glowingCubes(bone)) {
                pose.pushPose();
                renderCube(pose, cube, vertices, light, overlay, red, green, blue, alpha);
                pose.popPose();
            }
        } else {
            super.renderCubesOfBone(pose, bone, vertices, light, overlay, red, green, blue, alpha);
        }
    }

    @Override public void renderRecursively(PoseStack pose, ThrenodianLanceItem item, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light,
            int overlay, float red, float green, float blue, float alpha) {
        boolean previousPass = emissivePass;
        emissivePass = type == GLOW;
        boolean rotor = bone.getName().equals("tip_rotor");
        float baseAngle = bone.getRotX();
        if (rotor) bone.setRotX(baseAngle + chargeAngle(partial));
        try {
            super.renderRecursively(pose, item, bone, type, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
        } finally {
            if (rotor) bone.setRotX(baseAngle);
            emissivePass = previousPass;
        }
        if (reRender || !bone.getName().equals("lance") || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        switch (renderPerspective) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                var level = Minecraft.getInstance().level;
                if (level == null) return;
                float seconds = ((level.getGameTime() % 120000L) + partial) / 20F;
                float charge = ThrenodianLanceRotor.chargeProgress(currentItemStack, level.getGameTime(), partial);
                float rotorAngle = getGeoModel().getBone("tip_rotor").map(GeoBone::getRotX).orElse(0F) + chargeAngle(partial);
                pose.pushPose();
                pose.translate(-49.075F / 16F, 0, 0);
                pose.scale(.23F / 16F, .322F / 16F, .322F / 16F);
                boolean worldProjection = Math.abs(RenderSystem.getProjectionMatrix().m33()) < 0.5F;
                if (worldProjection) ThrenodianChargeRipple.submit(currentItemStack, pose, renderPerspective.firstPerson());
                if (worldProjection && (!renderPerspective.firstPerson() || StarFantasyShaderCompat.usingShaderPack())) {
                    StarFantasyTranslucentWorldRenderer.defer(pose, 55, 0, 0,
                            (restored, sorted) -> ThrenodianLanceFlame.draw(restored, sorted, seconds, rotorAngle, charge));
                } else {
                    if (buffers instanceof MultiBufferSource.BufferSource batch) batch.endBatch(type);
                    ThrenodianLanceFlame.draw(pose, flameBuffers, seconds, rotorAngle, charge);
                }
                pose.popPose();
            }
            default -> {}
        }
    }

    private float chargeAngle(float partial) {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : ThrenodianLanceRotor.additionalAngle(currentItemStack, level.getGameTime(), partial);
    }
}
