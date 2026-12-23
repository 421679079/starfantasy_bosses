package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.worldgen.FixedVoidTempleStructure;
import com.starfantasy.bosses.worldgen.FoundryPlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossStructureRegistry {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, StarFantasyBossesMod.MODID);

    public static final RegistryObject<StructureType<FixedVoidTempleStructure>> FIXED_VOID_TEMPLE =
            STRUCTURE_TYPES.register("fixed_void_temple", () -> () -> FixedVoidTempleStructure.CODEC);

    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENT_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, StarFantasyBossesMod.MODID);
    public static final RegistryObject<StructurePlacementType<FoundryPlacement>> FOUNDRY_SPREAD =
            PLACEMENT_TYPES.register("foundry_random_spread", () -> () -> FoundryPlacement.CODEC);

    private StarFantasyBossStructureRegistry() {
    }

    public static final RegistryObject<StructureType<com.starfantasy.bosses.worldgen.AbandonedFoundryStructure>> ABANDONED_FOUNDRY =
            STRUCTURE_TYPES.register("abandoned_foundry", () -> () -> com.starfantasy.bosses.worldgen.AbandonedFoundryStructure.CODEC);
}
