package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.block.CorruptedKingAltarBlockEntity;
import com.starfantasy.bosses.block.ExostriderFigureBlockEntity;
import com.starfantasy.bosses.block.VoidRespawnAnchorBlockEntity;
import com.starfantasy.bosses.worldgen.TempleWaystoneMarkerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossBlockEntityRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, StarFantasyBossesMod.MODID);

    public static final RegistryObject<BlockEntityType<ExostriderFigureBlockEntity>> EXOSTRIDER_FIGURE =
            BLOCK_ENTITY_TYPES.register("exostrider_figure", () -> BlockEntityType.Builder.of(
                    ExostriderFigureBlockEntity::new, StarFantasyBossBlockRegistry.EXOSTRIDER_FIGURE.get(),
                    StarFantasyBossBlockRegistry.EXOSTRIDER_FIGURE_GIANT.get(),
                    StarFantasyBossBlockRegistry.EXOSTRIDER_STATUE_LARGE.get()).build(null));

    public static final RegistryObject<BlockEntityType<CorruptedKingAltarBlockEntity>> CORRUPTED_KING_ALTAR =
            BLOCK_ENTITY_TYPES.register("corrupted_king_altar", () -> BlockEntityType.Builder.of(
                    CorruptedKingAltarBlockEntity::new,
                    StarFantasyBossBlockRegistry.CORRUPTED_KING_ALTAR.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.starfantasy.bosses.halo.DimensionManagerBlockEntity>> DIMENSION_MANAGER =
            BLOCK_ENTITY_TYPES.register("dimension_manager", () -> BlockEntityType.Builder.of(
                    com.starfantasy.bosses.halo.DimensionManagerBlockEntity::new, StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get()).build(null));

    public static final RegistryObject<BlockEntityType<VoidRespawnAnchorBlockEntity>> VOID_RESPAWN_ANCHOR =
            BLOCK_ENTITY_TYPES.register("void_respawn_anchor", () -> BlockEntityType.Builder.of(
                    VoidRespawnAnchorBlockEntity::new, StarFantasyBossBlockRegistry.VOID_RESPAWN_ANCHOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<TempleWaystoneMarkerBlock.MarkerEntity>> TEMPLE_WAYSTONE_MARKER =
            BLOCK_ENTITY_TYPES.register("temple_waystone_marker", () -> BlockEntityType.Builder.of(
                    TempleWaystoneMarkerBlock.MarkerEntity::new, StarFantasyBossBlockRegistry.TEMPLE_WAYSTONE_MARKER.get(),
                    StarFantasyBossBlockRegistry.FOUNDRY_WAYSTONE.get()).build(null));

    private StarFantasyBossBlockEntityRegistry() {
    }
}
