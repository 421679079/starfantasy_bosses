package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public final class DeniaEnergyWallRenderTypes extends RenderType {
    private static final Function<ResourceLocation, RenderType> CURTAIN = Util.memoize(texture -> create(
            StarFantasyBossesMod.MODID + ":denia_energy_wall_curtain/" + texture.getPath(),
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

    private DeniaEnergyWallRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                       boolean affectsCrumbling, boolean sortOnUpload,
                                       Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType curtain(ResourceLocation texture) {
        return CURTAIN.apply(texture);
    }
}
