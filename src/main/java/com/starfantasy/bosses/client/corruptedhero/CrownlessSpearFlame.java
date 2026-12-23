package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.io.IOException;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtils;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class CrownlessSpearFlame extends GeoRenderLayer<CorruptedHeroEntity> {
    private static final int SURFACE = 0, FIRE = 1, HAZE = 2, FIRST_RIBBON = 3, SECOND_RIBBON = 4, TIP = 5;
    private static ShaderInstance shader;
    private final CorruptedHeroRenderer owner;

    CrownlessSpearFlame(CorruptedHeroRenderer owner) {
        super(owner);
        this.owner = owner;
    }

    @SubscribeEvent
    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), StarFantasyBossesMod.id("crownless_spear"),
                DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
    }

    @Override
    public void renderForBone(PoseStack pose, CorruptedHeroEntity entity, GeoBone bone, RenderType type,
                              MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
        boolean planted = bone.getName().equals("static_halberd");
        if (!planted && !bone.getName().equals("halberd_rotation")) return;
        if (!owner.isRenderingMainBody() || entity.isInvisible() || bone.isHidden()
                || bone.getCubes().isEmpty() || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;

        if (Math.abs(pose.last().pose().determinant3x3()) < 0.000001F) return;
        float age = (entity.tickCount + partial) / 20F;
        float alpha = entity.summonIntroAlpha(partial);
        pose.pushPose();
        RenderUtils.translateToPivotPoint(pose, bone);
        if (!planted) owner.trackBlade(pose);
        if (shader == null) {
            pose.popPose();
            return;
        }
        pose.scale(1F / 16, 1F / 16, 1F / 16);
        float zOffset = planted ? 1 : 0;
        pose.translate(0, 0, zOffset);
        StarFantasyTranslucentWorldRenderer.defer(pose, 0, 0, -30,
                (restored, sorted) -> draw(restored, sorted, bone, zOffset, age, alpha));
        pose.popPose();
    }

    static void draw(PoseStack pose, MultiBufferSource.BufferSource sorted, GeoBone bone, float zOffset, float age, float alpha) {
        if (shader == null || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        shader.safeGetUniform("BladePose").set(pose.last().pose());
        shader.safeGetUniform("tick").set(age);
        shader.safeGetUniform("Opacity").set(alpha);
        VertexConsumer stream = sorted.getBuffer(Material.FLAME);
        strip(stream, HAZE, 64);
        surface(stream, bone, zOffset);
        strip(stream, FIRE, 100);
        for (int face = 0; face < 4; face++) strip(stream, TIP + face, 5);
        strip(stream, FIRST_RIBBON, 64);
        strip(stream, SECOND_RIBBON, 64);
        sorted.endBatch(Material.FLAME);
    }

    private static void surface(VertexConsumer stream, GeoBone bone, float zOffset) {
        PoseStack local = new PoseStack();
        local.translate(-bone.getPivotX(), -bone.getPivotY(), -bone.getPivotZ() - zOffset);
        local.scale(16, 16, 16);
        Vector3f point = new Vector3f();
        for (var cube : bone.getCubes()) {
            local.pushPose();
            RenderUtils.translateToPivotPoint(local, cube);
            RenderUtils.rotateMatrixAroundCube(local, cube);
            RenderUtils.translateAwayFromPivotPoint(local, cube);
            for (var quad : cube.quads()) {
                if (quad == null) continue;
                for (var v : quad.vertices()) {
                    local.last().pose().transformPosition(v.position(), point);
                    stream.vertex(point.x, point.y, point.z).uv(v.texU(), v.texV()).color(SURFACE, 0, 0, 255).endVertex();
                }
            }
            local.popPose();
        }
    }

    private static void strip(VertexConsumer stream, int layer, int segments) {
        for (int i = 0; i < segments; i++) {
            float start = (float)i / segments, end = (float)(i + 1) / segments;
            sample(stream, layer, start, 0);
            sample(stream, layer, start, 1);
            sample(stream, layer, end, 1);
            sample(stream, layer, end, 0);
        }
    }

    private static void sample(VertexConsumer stream, int layer, float t, float side) {
        stream.vertex(0, 0, 0).uv(t, side).color(layer, 0, 0, 255).endVertex();
    }

    private static final class Material extends RenderType {
        static final RenderType FLAME = create("crownless_spear_flame", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(MultiTextureStateShard.builder()
                                .add(StarFantasyBossesMod.id("textures/effect/crownless_spear_noise.png"), true, false)
                                .add(StarFantasyBossesMod.id("textures/entity/corrupted_hero.png"), false, false).build())
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Material(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                         boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
