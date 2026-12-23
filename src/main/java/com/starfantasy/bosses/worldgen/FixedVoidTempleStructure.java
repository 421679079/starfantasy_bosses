package com.starfantasy.bosses.worldgen;

import com.mojang.serialization.Codec;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossStructureRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

public final class FixedVoidTempleStructure extends Structure {
    public static final Codec<FixedVoidTempleStructure> CODEC = simpleCodec(FixedVoidTempleStructure::new);
    private static final String TEMPLATE_ID = StarFantasyBossesMod.MODID + ":denia/void_temple_sanctum";
    private static final int ALTAR_HEIGHT = 189;
    private static final int ALTAR_CHUNK_OFFSET = 40;
    private static final BlockPos TEMPLATE_ALTAR = new BlockPos(46, 33, 46);

    public FixedVoidTempleStructure(StructureSettings settings) {
        super(settings);
    }

    public static BlockPos altarAt(ChunkPos chunkPos) {
        return new BlockPos(chunkPos.getMinBlockX() + ALTAR_CHUNK_OFFSET,
                ALTAR_HEIGHT, chunkPos.getMinBlockZ() + ALTAR_CHUNK_OFFSET);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos altar = altarAt(context.chunkPos());
        BlockPos origin = altar.subtract(TEMPLATE_ALTAR);
        StructurePoolElement element = StructurePoolElement.single(TEMPLATE_ID)
                .apply(StructureTemplatePool.Projection.RIGID);
        BoundingBox initialBox = element.getBoundingBox(
                context.structureTemplateManager(), origin, Rotation.NONE);
        PoolElementStructurePiece piece = new PoolElementStructurePiece(
                context.structureTemplateManager(),
                element,
                origin,
                element.getGroundLevelDelta(),
                Rotation.NONE,
                initialBox
        );

        return Optional.of(new GenerationStub(altar, builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return StarFantasyBossStructureRegistry.FIXED_VOID_TEMPLE.get();
    }
}
