package com.starfantasy.mirrorboss.registry;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.block.PowerChairBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MirrorBossBlockRegistry {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, StarFantasyMirrorBossMod.MODID);

    public static final RegistryObject<Block> POWER_CHAIR = BLOCKS.register(
            "power_chair",
            () -> new PowerChairBlock(BlockBehaviour.Properties.of()
                    .strength(0.8F)
                    .sound(SoundType.WOOL)
                    .noOcclusion())
    );

    private MirrorBossBlockRegistry() {
    }
}
