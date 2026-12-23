package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.block.CorruptedHeroArenaFloorBlock;
import com.starfantasy.bosses.block.CorruptedKingAltarBlock;
import com.starfantasy.bosses.block.RuinGraderAltarBlock;
import com.starfantasy.bosses.block.AntitowerLanternBlock;
import com.starfantasy.bosses.block.AntitowerPassageBlock;
import com.starfantasy.bosses.block.ExostriderFigureBlock;
import com.starfantasy.bosses.block.ExostriderGiantFigureBlock;
import com.starfantasy.bosses.outworld.OutWorldShieldGridBlock;
import com.starfantasy.bosses.block.VoidRespawnAnchorBlock;
import com.starfantasy.bosses.worldgen.TempleWaystoneMarkerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossBlockRegistry {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, StarFantasyBossesMod.MODID);

    public static final RegistryObject<ExostriderFigureBlock> EXOSTRIDER_FIGURE = BLOCKS.register("exostrider_figure",
            () -> new ExostriderFigureBlock(figureProperties()));
    public static final RegistryObject<ExostriderGiantFigureBlock> EXOSTRIDER_FIGURE_GIANT = BLOCKS.register("exostrider_figure_giant",
            () -> new ExostriderGiantFigureBlock(figureProperties()));
    public static final RegistryObject<ExostriderGiantFigureBlock> EXOSTRIDER_STATUE_LARGE = BLOCKS.register("exostrider_statue_large",
            () -> new ExostriderGiantFigureBlock(figureProperties(), true));

    private static BlockBehaviour.Properties figureProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                .strength(5.0F, 3600000.0F).sound(SoundType.METAL).noOcclusion().noLootTable()
                .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false);
    }

    public static final RegistryObject<RuinGraderAltarBlock> RUIN_GRADER_ALTAR = BLOCKS.register("ruin_grader_altar",
            () -> new RuinGraderAltarBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<Block> CORRUPTED_KING_ALTAR = BLOCKS.register(
            "corrupted_king_altar",
            () -> new CorruptedKingAltarBlock(BlockBehaviour.Properties.copy(Blocks.CHISELED_POLISHED_BLACKSTONE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable())
    );

    public static final RegistryObject<AntitowerLanternBlock> ANTITOWER_LANTERN = BLOCKS.register(
            "antitower_lantern", () -> new AntitowerLanternBlock(
                    BlockBehaviour.Properties.copy(Blocks.SOUL_LANTERN).noOcclusion().noLootTable()));

    public static final RegistryObject<AntitowerPassageBlock> ANTITOWER_PASSAGE = BLOCKS.register(
            "antitower_passage", () -> new AntitowerPassageBlock(
                    BlockBehaviour.Properties.copy(Blocks.POLISHED_BLACKSTONE_BRICKS)
                            .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().dynamicShape()
                            .pushReaction(PushReaction.BLOCK)
                            .isSuffocating((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false)
                            .isValidSpawn((state, level, pos, type) -> false)));

    public static final RegistryObject<CorruptedHeroArenaFloorBlock> CORRUPTED_HERO_ARENA_FLOOR = BLOCKS.register(
            "corrupted_hero_arena_floor",
            () -> new CorruptedHeroArenaFloorBlock(BlockBehaviour.Properties.copy(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                    .strength(-1.0F, 3600000.0F)
                    .noOcclusion()
                    .noLootTable())
    );

    public static final RegistryObject<Block> ILLUSORY_BIRTH_ALTAR = BLOCKS.register(
            "illusory_birth_altar",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.ANCIENT_DEBRIS)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable())
    );

    public static final RegistryObject<OutWorldShieldGridBlock> OUT_WORLD_SHIELD_GRID = BLOCKS.register(
            "out_world_shield_grid",
            () -> new OutWorldShieldGridBlock(shieldGridProperties()));

    public static final RegistryObject<com.starfantasy.bosses.halo.CreationRealmShieldBlock> CREATION_REALM_SHIELD = BLOCKS.register(
            "creation_realm_shield",
            () -> new com.starfantasy.bosses.halo.CreationRealmShieldBlock(shieldGridProperties()));

    private static BlockBehaviour.Properties shieldGridProperties() {
        return BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 5)
                    .emissiveRendering((state, level, pos) -> true)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .isValidSpawn((state, level, pos, entityType) -> false);
    }

    public static final RegistryObject<com.starfantasy.bosses.halo.DimensionManagerBlock> DIMENSION_MANAGER = BLOCKS.register("dimension_manager",
            () -> new com.starfantasy.bosses.halo.DimensionManagerBlock(BlockBehaviour.Properties.copy(Blocks.LECTERN)
                    .strength(-1F,3600000F).noLootTable().pushReaction(PushReaction.BLOCK).noOcclusion()));

    public static final RegistryObject<VoidRespawnAnchorBlock> VOID_RESPAWN_ANCHOR = BLOCKS.register("void_respawn_anchor",
            () -> new VoidRespawnAnchorBlock(BlockBehaviour.Properties.copy(Blocks.RESPAWN_ANCHOR)
                    .strength(-1.0F, 3600000.0F).noLootTable().lightLevel(state -> 7).noOcclusion()));
    public static final RegistryObject<TempleWaystoneMarkerBlock> TEMPLE_WAYSTONE_MARKER = BLOCKS.register("temple_waystone_marker",
            () -> new TempleWaystoneMarkerBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable(), "虚空神殿"));
    public static final RegistryObject<TempleWaystoneMarkerBlock> FOUNDRY_WAYSTONE = BLOCKS.register("foundry_waystone_marker",
            () -> new TempleWaystoneMarkerBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable(), "废弃铸造厂"));
    public static final RegistryObject<Block> FOUNDRY_EMITTER = BLOCKS.register("foundry_laser_emitter",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.CUT_COPPER)));
    public static final RegistryObject<com.starfantasy.bosses.block.FoundryLaserGateBlock> FOUNDRY_GATE = BLOCKS.register("foundry_laser_gate",
            () -> new com.starfantasy.bosses.block.FoundryLaserGateBlock(BlockBehaviour.Properties.of()
                    .strength(-1F, 3600000F).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(BlockStateProperties.OPEN) ? 0 : 15)
                    .isSuffocating((s,l,p) -> false).isViewBlocking((s,l,p) -> false)));

    private StarFantasyBossBlockRegistry() {
    }
}
