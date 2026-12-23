package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

final class DeniaSlamEchoRenderTypes extends RenderType {
    static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/effect/denia_slam_contours.png");
    private static final TransparencyStateShard GLOW = new TransparencyStateShard("denia_slam_glow", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }, () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); });
    static final RenderType GROUND = pattern("denia_slam_ground", false);
    static final RenderType SHELL_PATTERN = pattern("denia_slam_shell_pattern", true);
    static final RenderType SHELL = create("denia_slam_shell", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 32768, false, true, CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(CULL).setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));

    private static RenderType pattern(String name, boolean closed) {
        return create(name, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS,
                65536, false, true, CompositeState.builder().setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                        .setTextureState(new TextureStateShard(TEXTURE, true, false)).setTransparencyState(GLOW)
                        .setCullState(closed ? CULL : NO_CULL).setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    }
    private DeniaSlamEchoRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                                     boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }
}
