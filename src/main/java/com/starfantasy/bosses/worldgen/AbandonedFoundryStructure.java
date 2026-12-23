package com.starfantasy.bosses.worldgen;

import com.mojang.serialization.Codec;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossStructureRegistry;
import com.starfantasy.library.structure.StructureProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

public final class AbandonedFoundryStructure extends Structure {
    public static final Codec<AbandonedFoundryStructure> CODEC = simpleCodec(AbandonedFoundryStructure::new);
    private static final ResourceLocation TEMPLATE = StarFantasyBossesMod.id("abandoned_foundry");
    private static final Vec3 ALTAR_CENTER = new Vec3(26, 32, 26);
    private static final int PILE_SECTION_Y = 15;
    private static final int EXTRA_PILE_DEPTH = 16;
    private static final Map<StructureTemplate, List<StructureTemplate.StructureBlockInfo>> PILES = new WeakHashMap<>();

    public AbandonedFoundryStructure(StructureSettings settings) { super(settings); }

    private static BlockPos altarOffset(Rotation rotation) {
        return BlockPos.containing(StructureTemplate.transform(ALTAR_CENTER, Mirror.NONE, rotation, BlockPos.ZERO));
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var chunk = context.chunkPos();
        int sea = context.chunkGenerator().getSeaLevel();
        int height = Math.max(sea + 4, context.heightAccessor().getMinBuildHeight() + 32 + EXTRA_PILE_DEPTH);
        var center = new BlockPos(chunk.getMinBlockX() + 8, height, chunk.getMinBlockZ() + 8);
        var rotation = Rotation.getRandom(context.random());
        var origin = center.subtract(altarOffset(rotation));
        if (!(context.heightAccessor() instanceof ServerLevel) && !openSea(context, origin, rotation, sea))
            return Optional.empty();
        var template = StructurePoolElement.single(TEMPLATE.toString()).apply(StructureTemplatePool.Projection.RIGID);
        var box = template.getBoundingBox(context.structureTemplateManager(), origin, rotation);
        var piece = new PoolElementStructurePiece(context.structureTemplateManager(), template, origin,
                template.getGroundLevelDelta(), rotation, box);
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(piece)));
    }

    private boolean openSea(GenerationContext context, BlockPos origin, Rotation rotation, int sea) {
        if (!navigable(context, origin, rotation, 26, 26, sea, 14)) return false;
        for (int x = 0; x <= 56; x += 8) {
            for (int z = 0; z <= 80; z += 8) {
                if (!navigable(context, origin, rotation, Math.min(x, 51), Math.min(z, 75), sea, 14))
                    return false;
            }
        }
        for (int x = 16; x <= 32; x += 8) {
            for (int z = 83; z <= 107; z += 8) {
                if (!navigable(context, origin, rotation, x, z, sea, 4)) return false;
            }
        }
        var template = context.structureTemplateManager().getOrCreate(TEMPLATE);
        for (var pile : pileSections(template)) {
            var pos = origin.offset(pile.pos().rotate(rotation));
            int bed = context.chunkGenerator().getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState()) - 1;
            if (bed < origin.getY() - EXTRA_PILE_DEPTH - 1 || bed >= pos.getY()) return false;
        }
        return true;
    }

    private boolean navigable(GenerationContext context, BlockPos origin, Rotation rotation,
                              int x, int z, int sea, int depth) {
        BlockPos pos = origin.offset(new BlockPos(x, 0, z).rotate(rotation));
        var biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(sea),
                QuartPos.fromBlock(pos.getZ()), context.randomState().sampler());
        if (!biomes().contains(biome)) return false;
        var column = context.chunkGenerator().getBaseColumn(pos.getX(), pos.getZ(), context.heightAccessor(), context.randomState());
        if (!column.getBlock(sea).isAir()) return false;
        for (int y = sea - 1; y >= sea - depth; y--) {
            if (!column.getBlock(y).getFluidState().is(FluidTags.WATER)) return false;
        }
        if (depth == 4) return true;
        for (int y = sea - depth - 1; y >= origin.getY() - EXTRA_PILE_DEPTH - 1; y--) {
            if (column.getBlock(y).blocksMotion()) return true;
        }
        return false;
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox pieceBounds) {
        var box = super.adjustBoundingBox(pieceBounds);
        return new BoundingBox(box.minX(), box.minY() - EXTRA_PILE_DEPTH, box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                           BoundingBox placed, ChunkPos chunk, PiecesContainer pieces) {
        var piece = (PoolElementStructurePiece) pieces.pieces().get(0);
        extendPiles(level, placed, piece);
        if (!(level instanceof ServerLevel server)) return;
        var startPos = new ChunkPos(piece.getPosition().offset(altarOffset(piece.getRotation())));
        var startChunk = server.getChunk(startPos.x, startPos.z);
        var previous = startChunk.getStartForStructure(this);
        if (previous == null || !previous.isValid() || !previous.getBoundingBox().equals(adjustBoundingBox(piece.getBoundingBox()))) {
            startChunk.setStartForStructure(this, new StructureStart(this, startPos, 0, pieces));
            startChunk.setUnsaved(true);
        }
        var placedChunk = server.getChunk(chunk.x, chunk.z);
        placedChunk.addReferenceForStructure(this, startPos.toLong());
        placedChunk.setUnsaved(true);
        StructureProtection.invalidate(server, chunk);
    }

    private static void extendPiles(WorldGenLevel level, BoundingBox placed, PoolElementStructurePiece piece) {
        var origin = piece.getPosition();
        int seam = origin.getY() + PILE_SECTION_Y;
        int limit = Math.max(level.getMinBuildHeight(), origin.getY() - EXTRA_PILE_DEPTH);
        var template = level.getLevel().getStructureManager().getOrCreate(TEMPLATE);
        for (var foot : pileSections(template)) {
            var pos = origin.offset(foot.pos().rotate(piece.getRotation())).mutable();
            if (!placed.isInside(pos)) continue;
            var material = foot.state().getBlock();
            int bottom = seam;
            while (bottom > limit) {
                var state = level.getBlockState(pos.setY(bottom - 1));
                if (!state.canBeReplaced() && (state.blocksMotion() || !state.getFluidState().is(FluidTags.WATER))) break;
                bottom--;
            }
            for (int y = bottom; y < seam; y++) {
                var block = material == Blocks.DEEPSLATE_BRICKS
                        ? (y < bottom + 2 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS)
                        : ((seam - y) % 8 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_BASALT);
                level.setBlock(pos.setY(y), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static synchronized List<StructureTemplate.StructureBlockInfo> pileSections(StructureTemplate template) {
        return PILES.computeIfAbsent(template, t -> {
            var size = t.getSize();
            var slice = new BoundingBox(0, PILE_SECTION_Y, 0, size.getX()-1, PILE_SECTION_Y, size.getZ()-1);
            var settings = new StructurePlaceSettings().setBoundingBox(slice);
            var result = new ArrayList<>(t.filterBlocks(BlockPos.ZERO, settings, Blocks.POLISHED_DEEPSLATE));
            result.addAll(t.filterBlocks(BlockPos.ZERO, settings, Blocks.DEEPSLATE_BRICKS));
            return List.copyOf(result);
        });
    }

    @Override public StructureType<?> type() { return StarFantasyBossStructureRegistry.ABANDONED_FOUNDRY.get(); }
}

