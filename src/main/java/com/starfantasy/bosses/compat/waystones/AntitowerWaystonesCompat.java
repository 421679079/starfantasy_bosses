package com.starfantasy.bosses.compat.waystones;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class AntitowerWaystonesCompat {
    private static final ResourceLocation WAYSTONE = new ResourceLocation("waystones", "waystone");

    private AntitowerWaystonesCompat() {
    }

    public static boolean place(ServerLevel level, BlockPos pos, Direction facing) {
        return place(level, pos, facing, "颠倒塔");
    }

    public static boolean place(ServerLevel level, BlockPos pos, Direction facing, String name) {
        if (!ModList.get().isLoaded("waystones") || !ForgeRegistries.BLOCKS.containsKey(WAYSTONE)) {
            return false;
        }
        Block block = ForgeRegistries.BLOCKS.getValue(WAYSTONE);
        boolean existing = level.getBlockState(pos).is(block) && level.getBlockState(pos.above()).is(block);
        if (!existing && (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))) {
            return false;
        }
        try {
            Class<?> api = Class.forName("net.blay09.mods.waystones.api.WaystonesAPI");
            Class<?> styleType = Class.forName("net.blay09.mods.waystones.api.WaystoneStyle");
            Class<?> stoneType = Class.forName("net.blay09.mods.waystones.api.IWaystone");
            Class<?> mutableType = Class.forName("net.blay09.mods.waystones.api.IMutableWaystone");
            Class<?> managerType = Class.forName("net.blay09.mods.waystones.core.WaystoneManager");
            var place = api.getMethod("placeWaystone", Level.class, BlockPos.class, styleType);
            var lookup = api.getMethod("getWaystoneAt", ServerLevel.class, BlockPos.class);
            var setName = mutableType.getMethod("setName", String.class);
            var managerGet = managerType.getMethod("get", MinecraftServer.class);
            var update = managerType.getMethod("updateWaystone", stoneType);
            Object style = styleType.getConstructor(ResourceLocation.class).newInstance(WAYSTONE);
            Optional<?> result = (Optional<?>) (existing ? lookup.invoke(null, level, pos)
                    : place.invoke(null, level, pos, style));
            if (result.isEmpty()) {
                return false;
            }
            Object stone = result.get();
            setName.invoke(stone, name);
            update.invoke(managerGet.invoke(null, level.getServer()), stone);
            for (BlockPos half : new BlockPos[]{pos, pos.above()}) {
                var state = level.getBlockState(half);
                if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                    level.setBlock(half, state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing), Block.UPDATE_CLIENTS);
                }
                var entity = level.getBlockEntity(half);
                if (entity != null) {
                    entity.setChanged();
                }
                level.sendBlockUpdated(half, state, level.getBlockState(half), Block.UPDATE_CLIENTS);
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            StarFantasyBossesMod.LOGGER.warn("Could not initialize optional waystone {} at {}", name, pos, exception);
            return false;
        }
    }
}
