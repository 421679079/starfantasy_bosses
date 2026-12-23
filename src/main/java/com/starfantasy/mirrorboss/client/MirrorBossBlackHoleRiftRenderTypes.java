package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import net.minecraft.client.renderer.RenderType;

public final class MirrorBossBlackHoleRiftRenderTypes extends RenderType {
    private static final RenderType BLACK_HOLE_SURFACE = create(
            StarFantasyMirrorBossMod.MODID + ":black_hole_surface",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));

    private static final RenderType BLACK_HOLE_OVERLAY = create(
            StarFantasyMirrorBossMod.MODID + ":black_hole_overlay",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));

    private MirrorBossBlackHoleRiftRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                               int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                               Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType blackHoleSurface() {
        return BLACK_HOLE_SURFACE;
    }

    public static RenderType blackHoleOverlay() {
        return BLACK_HOLE_OVERLAY;
    }
}
