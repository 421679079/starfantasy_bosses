package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

final class VoidWormWebBoundaryRenderType extends RenderType {
    private static final Function<ResourceLocation, RenderType> WALL = Util.memoize(texture -> create(
            StarFantasyBossesMod.MODID + ":arena_boundary/" + texture.getPath(),
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            32768,
            false,
            true,
            CompositeState.builder()
                    .setTextureState(new TextureStateShard(texture, true, false))
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false)));

    private VoidWormWebBoundaryRenderType(
            String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
            boolean affectsCrumbling, boolean sortOnUpload,
            Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload,
                setupState, clearState);
    }

    static RenderType get(ResourceLocation texture) {
        return WALL.apply(texture);
    }
}
