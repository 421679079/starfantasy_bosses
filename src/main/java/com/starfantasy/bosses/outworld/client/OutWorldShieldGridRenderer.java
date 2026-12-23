package com.starfantasy.bosses.outworld.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.outworld.OutWorldMaintenance;
import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

@OnlyIn(Dist.CLIENT)
public final class OutWorldShieldGridRenderer {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int TILE_SIZE = 4;
    private static final int QUADRANT_SIZE = 2;
    private static final int MAX_RENDER_RADIUS = 96;
    private static final float SURFACE_Y_OFFSET = 1.002F;
    private static final ResourceLocation[] SPRITES = new ResourceLocation[]{
            StarFantasyBossesMod.id("block/out_world_shield_grid_0"),
            StarFantasyBossesMod.id("block/out_world_shield_grid_1"),
            StarFantasyBossesMod.id("block/out_world_shield_grid_2"),
            StarFantasyBossesMod.id("block/out_world_shield_grid_3")
    };

    private OutWorldShieldGridRenderer() {
    }

    public static void renderAfterLevel(ClientLevel level, Camera camera, PoseStack poseStack) {
        boolean realmGrid = com.starfantasy.bosses.halo.CreationRealm.isRealm(level)
                && com.starfantasy.bosses.client.halo.CreationConsoleClient.ground == com.starfantasy.bosses.halo.CreationRealmData.GROUND_GRID;
        if (level == null || camera == null || poseStack == null || (!OutWorlds.isOutWorld(level) && !realmGrid)
                || StarFantasyShaderCompat.isRenderingShaderShadowPass() || hiddenForArena(level)) {
            return;
        }

        int renderDistance = Minecraft.getInstance().options.renderDistance().get() * 16;
        int radius = Math.min(MAX_RENDER_RADIUS, Math.max(16, renderDistance));
        Vec3 cameraPos = camera.getPosition();
        int centerX = BlockPos.containing(cameraPos).getX();
        int centerZ = BlockPos.containing(cameraPos).getZ();
        int minX = centerX - radius;
        int maxX = centerX + radius;
        int minZ = centerZ - radius;
        int maxZ = centerZ + radius;

        setupRenderState();
        try {
            poseStack.pushPose();
            poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
            Matrix4f matrix = poseStack.last().pose();
            for (int quadrant = 0; quadrant < SPRITES.length; quadrant++) {
                renderQuadrant(level, matrix, minX, maxX, minZ, maxZ, quadrant);
            }
            poseStack.popPose();
        } finally {
            clearRenderState();
        }
    }

    public static boolean hiddenForArena(ClientLevel level) {
        if(level==null||!OutWorlds.isOutWorld(level))return false;
        for(var entity:level.entitiesForRendering())if(entity instanceof VoidWormEntity head&&head.isHead()&&!head.isRemoved()&&!head.isDying()
                &&head.combatPhase()==4&&head.isFinalSequence()&&head.finalCinematicStage()==0)return true;
        return false;
    }

    private static void renderQuadrant(ClientLevel level, Matrix4f matrix, int minX, int maxX, int minZ, int maxZ,
                                       int quadrant) {
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(SPRITES[quadrant]);
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);

        boolean hasAny = false;
        float y = OutWorldMaintenance.FLOOR_Y + SURFACE_Y_OFFSET;
        int tileMinX = Math.floorDiv(minX, TILE_SIZE) * TILE_SIZE;
        int tileMaxX = Math.floorDiv(maxX, TILE_SIZE) * TILE_SIZE;
        int tileMinZ = Math.floorDiv(minZ, TILE_SIZE) * TILE_SIZE;
        int tileMaxZ = Math.floorDiv(maxZ, TILE_SIZE) * TILE_SIZE;
        int offsetX = (quadrant & 1) * QUADRANT_SIZE;
        int offsetZ = ((quadrant >> 1) & 1) * QUADRANT_SIZE;
        for (int tileX = tileMinX; tileX <= tileMaxX; tileX += TILE_SIZE) {
            for (int tileZ = tileMinZ; tileZ <= tileMaxZ; tileZ += TILE_SIZE) {
                int x = tileX + offsetX;
                int z = tileZ + offsetZ;
                if (!hasAnyShieldBlock(level, x, z)) {
                    continue;
                }
                addTopQuad(builder, matrix, x, y, z, QUADRANT_SIZE, sprite);
                hasAny = true;
            }
        }

        if (hasAny) {
            BufferUploader.drawWithShader(builder.end());
        } else {
            builder.end().release();
        }
    }

    private static boolean hasAnyShieldBlock(ClientLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < QUADRANT_SIZE; dx++) {
            for (int dz = 0; dz < QUADRANT_SIZE; dz++) {
                int blockX = x + dx;
                int blockZ = z + dz;
                if (!level.hasChunk(blockX >> 4, blockZ >> 4)) {
                    continue;
                }
                pos.set(blockX, OutWorldMaintenance.FLOOR_Y, blockZ);
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof com.starfantasy.bosses.outworld.OutWorldShieldGridBlock) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void addTopQuad(BufferBuilder builder, Matrix4f matrix, int x, float y, int z, int size,
                                   TextureAtlasSprite sprite) {
        vertex(builder, matrix, x, y, z + size, sprite.getU0(), sprite.getV1());
        vertex(builder, matrix, x + size, y, z + size, sprite.getU1(), sprite.getV1());
        vertex(builder, matrix, x + size, y, z, sprite.getU1(), sprite.getV0());
        vertex(builder, matrix, x, y, z, sprite.getU0(), sprite.getV0());
    }

    private static void setupRenderState() {
        RenderSystem.setShader(GameRenderer::getPositionColorTexLightmapShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void clearRenderState() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, float u, float v) {
        builder.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .uv2(FULL_BRIGHT)
                .endVertex();
    }
}
