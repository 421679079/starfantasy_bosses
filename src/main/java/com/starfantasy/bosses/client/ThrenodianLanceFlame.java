package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ThrenodianLanceFlame {
    private static final int LENGTH_SEGMENTS = 18, RING_SEGMENTS = 20;
    private static final int EMBERS = 14;
    private static final int RIBBON_SEGMENTS = 28;
    private static ShaderInstance shader;

    private ThrenodianLanceFlame() {}

    @SubscribeEvent
    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), StarFantasyBossesMod.id("threnodian_lance_flame"),
                DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
    }

    static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, float seconds, float rotorAngle, float charge) {
        if (shader == null) return;
        shader.safeGetUniform("BladePose").set(pose.last().pose());
        shader.safeGetUniform("Time").set(seconds);
        shader.safeGetUniform("RotorAngle").set(rotorAngle);
        shader.safeGetUniform("Charge").set(charge);
        VertexConsumer out = buffers.getBuffer(Material.FLAME);
        for (int layer = 0; layer < 4; layer++) {
            for (int row = 0; row < LENGTH_SEGMENTS; row++) {
                float u = (float) row / LENGTH_SEGMENTS, nextU = (float) (row + 1) / LENGTH_SEGMENTS;
                for (int side = 0; side < RING_SEGMENTS; side++) {
                    float v = (float) side / RING_SEGMENTS, nextV = (float) (side + 1) / RING_SEGMENTS;
                    sample(out, layer, u, v);
                    sample(out, layer, nextU, v);
                    sample(out, layer, nextU, nextV);
                    sample(out, layer, u, nextV);
                }
            }
        }
        if (charge > .4F) {
            for (int wing = 0; wing < 6; wing++) {
                for (int segment = 0; segment < RIBBON_SEGMENTS; segment++) {
                    float start = (float) segment / RIBBON_SEGMENTS;
                    float end = (float) (segment + 1) / RIBBON_SEGMENTS;
                    sample(out, 5 + wing, start, 0);
                    sample(out, 5 + wing, end, 0);
                    sample(out, 5 + wing, end, 1);
                    sample(out, 5 + wing, start, 1);
                }
            }
        }
        for (int i = 0; i < EMBERS; i++) {
            for (int plane = 0; plane < 2; plane++) {
                ember(out, i, -1, 0, 0);
                ember(out, i, 0, 1 - plane, plane);
                ember(out, i, 1, 0, 0);
                ember(out, i, 0, plane - 1, -plane);
            }
        }
        buffers.endBatch(Material.FLAME);
    }

    private static void sample(VertexConsumer out, int layer, float u, float v) {
        out.vertex(0, 0, 0).uv(u, v).color(layer, 0, 0, 255).endVertex();
    }

    private static void ember(VertexConsumer out, int index, int x, int y, int z) {
        out.vertex(x, y, z).uv(0, 0).color(4, index, 0, 255).endVertex();
    }

    private static final class Material extends RenderType {
        static final RenderType FLAME = create("threnodian_lance_flame", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 131072, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Material(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                         boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
