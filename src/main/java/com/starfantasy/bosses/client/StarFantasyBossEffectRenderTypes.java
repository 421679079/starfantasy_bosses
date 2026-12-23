package com.starfantasy.bosses.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import java.util.function.Function;

public final class StarFantasyBossEffectRenderTypes extends RenderType {
    private static final RenderType DENIA_HALO = create("denia_halo",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 4096, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTextureState(new TextureStateShard(StarFantasyBossesMod.id("textures/entity/denia.png"), false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(CULL)
                    .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));

    public static RenderType deniaHalo() { return DENIA_HALO; }

    private static final TransparencyStateShard ADDITIVE_TRANSPARENCY =
            new TransparencyStateShard("starfantasy_bosses_additive_transparency", () -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE);
            }, () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            });

    private static final RenderType PLAYER_AURA_SHELL = create(
            StarFantasyBossesMod.MODID + ":player_aura_shell",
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

    private static final RenderType ADDITIVE_POSITION_COLOR = create(
            StarFantasyBossesMod.MODID + ":additive_position_color",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            32768,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .createCompositeState(false));

    private static final Function<ResourceLocation, RenderType> ADDITIVE_TEXTURE = Util.memoize(texture -> create(
            StarFantasyBossesMod.MODID + ":additive_texture", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS, 32768, false, false, CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false)));

    public static RenderType additiveTexture(ResourceLocation texture) { return ADDITIVE_TEXTURE.apply(texture); }
    private static final Function<ResourceLocation, RenderType> PIXEL_FX = Util.memoize(texture -> create(
            StarFantasyBossesMod.MODID + ":pixel_fx", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS, 16384, false, false, CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture,false,false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false)));
    public static RenderType pixelFx(ResourceLocation texture) { return PIXEL_FX.apply(texture); }
    private static final Function<ResourceLocation, RenderType> GRAVITY_FIELD = Util.memoize(texture -> create(
            "gravity_field", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 8192, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(CULL)
                    .setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false)));
    public static RenderType gravityField(ResourceLocation texture) { return GRAVITY_FIELD.apply(texture); }

    private static final Function<ResourceLocation,RenderType> RADIANCE=Util.memoize(texture->create("three_realms_radiance",
            DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,4096,false,true,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(com.starfantasy.bosses.client.voidworm.VoidWormHopeShaders::translucentLight))
                    .setTextureState(new TextureStateShard(texture,true,false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false)));
    public static RenderType radiance(ResourceLocation texture){return RADIANCE.apply(texture);}
    private static final Function<ResourceLocation,RenderType> SOFT_GLOW=Util.memoize(texture->create("three_realms_soft_glow",
            DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,4096,false,false,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(com.starfantasy.bosses.client.voidworm.VoidWormHopeShaders::softGlow))
                    .setTextureState(new TextureStateShard(texture,true,false)).setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false)));
    public static RenderType softGlow(ResourceLocation texture){return SOFT_GLOW.apply(texture);}

    private static final RenderType TRANSLUCENT_BEAM = closedBeam("translucent_beam", TRANSLUCENT_TRANSPARENCY);
    private static final RenderType ADDITIVE_BEAM = closedBeam("additive_beam", ADDITIVE_TRANSPARENCY);
    private static RenderType closedBeam(String name, TransparencyStateShard transparency) {
        return create(StarFantasyBossesMod.MODID + ":" + name, DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, true, CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(transparency).setCullState(CULL)
                        .setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    }
    public static RenderType translucentBeam() { return TRANSLUCENT_BEAM; }
    public static RenderType additiveBeam() { return ADDITIVE_BEAM; }

    private StarFantasyBossEffectRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                             int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                             Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType playerAuraShell() {
        return PLAYER_AURA_SHELL;
    }

    public static RenderType additivePositionColor() {
        return ADDITIVE_POSITION_COLOR;
    }
}
