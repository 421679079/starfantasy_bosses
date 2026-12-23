package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public final class MirrorBossEffectRenderTypes extends RenderType {
    private static final TransparencyStateShard PHANTOM_SWORD_TRANSPARENCY =
            new TransparencyStateShard("mirror_boss_phantom_sword_additive_transparency", () -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE,
                        GlStateManager.SourceFactor.ONE,
                        GlStateManager.DestFactor.ZERO);
            }, () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            });

    private static final Function<ResourceLocation, RenderType> PARTICLE = Util.memoize(location -> {
        TextureStateShard texture = new TextureStateShard(location, false, false);
        CompositeState state = CompositeState.builder()
                .setTextureState(texture)
                .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(NO_DEPTH_TEST)
                .createCompositeState(false);
        return create(StarFantasyMirrorBossMod.MODID + ":effect_particle",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS,
                256, true, true, state);
    });

    private static final Function<ResourceLocation, RenderType> DEPTH_PARTICLE = Util.memoize(location -> {
        TextureStateShard texture = new TextureStateShard(location, false, false);
        CompositeState state = CompositeState.builder()
                .setTextureState(texture)
                .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(LEQUAL_DEPTH_TEST)
                .createCompositeState(false);
        return create(StarFantasyMirrorBossMod.MODID + ":effect_particle_depth",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS,
                256, true, true, state);
    });

    private static final Function<ResourceLocation, RenderType> PHANTOM_SWORD = Util.memoize(location -> {
        TextureStateShard texture = new TextureStateShard(location, true, true);
        CompositeState state = CompositeState.builder()
                .setTextureState(texture)
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTransparencyState(PHANTOM_SWORD_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false);
        return create(StarFantasyMirrorBossMod.MODID + ":phantom_sword",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES,
                256, false, true, state);
    });

    private MirrorBossEffectRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                        boolean affectsCrumbling, boolean sortOnUpload,
                                        Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType particle(ResourceLocation location) {
        return PARTICLE.apply(location);
    }

    public static RenderType depthParticle(ResourceLocation location) {
        return DEPTH_PARTICLE.apply(location);
    }

    public static RenderType lightParticle(ResourceLocation location) {
        return StarFantasyVfxRenderTypes.lightParticle(location);
    }

    public static RenderType depthLightParticle(ResourceLocation location) {
        return StarFantasyVfxRenderTypes.depthLightParticle(location);
    }

    public static RenderType phantomSword(ResourceLocation location) {
        return PHANTOM_SWORD.apply(location);
    }

}
