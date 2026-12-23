package com.starfantasy.bosses.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starfantasy.bosses.registry.StarFantasyBossStructureRegistry;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

public final class FoundryPlacement extends RandomSpreadStructurePlacement {
    private record Avoidance(TagKey<StructureSet> sets, int radius) {
        static final Codec<Avoidance> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.hashedCodec(Registries.STRUCTURE_SET).fieldOf("sets").forGetter(Avoidance::sets),
                Codec.intRange(1, 32).fieldOf("radius").forGetter(Avoidance::radius)
        ).apply(i, Avoidance::new));
    }

    private record Base(Vec3i offset, FrequencyReductionMethod reduction, float frequency, int salt,
                        Optional<ExclusionZone> exclusion) {}

    public static final Codec<FoundryPlacement> CODEC = RecordCodecBuilder.<FoundryPlacement>mapCodec(i ->
            i.group(placementCodec(i).apply(i, Base::new),
                    Codec.intRange(1, 4096).fieldOf("spacing").forGetter(FoundryPlacement::spacing),
                    Codec.intRange(0, 4095).fieldOf("separation").forGetter(FoundryPlacement::separation),
                    RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(FoundryPlacement::spreadType),
                    Avoidance.CODEC.listOf().fieldOf("avoid").forGetter(p -> p.avoid)
            ).apply(i, FoundryPlacement::new)).flatXmap(p -> p.spacing() > p.separation()
                    ? DataResult.success(p) : DataResult.error(() -> "Foundry spacing must exceed separation"), DataResult::success).codec();

    private final List<Avoidance> avoid;

    private FoundryPlacement(Base base, int spacing, int separation, RandomSpreadType spread, List<Avoidance> avoid) {
        super(base.offset(), base.reduction(), base.frequency(), base.salt(), base.exclusion(), spacing, separation, spread);
        this.avoid = List.copyOf(avoid);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        if (!super.isPlacementChunk(state, x, z)) return false;
        for (var set : state.possibleStructureSets()) {
            var other = set.value().placement();
            if (other == this) continue;
            for (var rule : avoid) {
                if (!set.is(rule.sets())) continue;
                boolean overlaps = other instanceof RandomSpreadStructurePlacement spread
                        ? hasCandidate(spread, state.getLevelSeed(), x, z, rule.radius())
                        : state.hasStructureChunkInRange(set, x, z, rule.radius());
                if (overlaps) return false;
            }
        }
        return true;
    }

    private static boolean hasCandidate(RandomSpreadStructurePlacement other, long seed, int x, int z, int radius) {
        int spacing = other.spacing();
        for (int gx = Math.floorDiv(x - radius, spacing); gx <= Math.floorDiv(x + radius, spacing); gx++) {
            for (int gz = Math.floorDiv(z - radius, spacing); gz <= Math.floorDiv(z + radius, spacing); gz++) {
                var candidate = other.getPotentialStructureChunk(seed, gx * spacing, gz * spacing);
                if (Math.abs(candidate.x - x) <= radius && Math.abs(candidate.z - z) <= radius) return true;
            }
        }
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return StarFantasyBossStructureRegistry.FOUNDRY_SPREAD.get();
    }
}

