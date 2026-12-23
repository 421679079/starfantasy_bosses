package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.mixin.YayaCropBlockAccessor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;
import net.minecraftforge.event.ForgeEventFactory;

final class YayaFarmGoal extends Goal {
    private static final int RETRY_TICKS = 120;
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2};
    private final YayaEntity pet;
    private final Map<BlockPos, Long> rejected = new HashMap<>();
    private BlockPos target, lastPlot;
    private Path path;
    private long nextSearch, reachBy;
    private boolean searching;
    private Harvest waitingHarvest;

    private record Harvest(BlockPos pos, BlockState crop, ItemStack tool, List<ItemStack> drops) {}

    YayaFarmGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        if (!pet.canFarm() || !(pet.level() instanceof ServerLevel level)) return false;
        long now = level.getGameTime();
        if (now < nextSearch) return false;
        searching = false;
        nextSearch = now + RETRY_TICKS + pet.getRandom().nextInt(RETRY_TICKS);
        var area = pet.workArea();
        if (area == null) return false;
        rejected.values().removeIf(until -> now >= until);
        List<ItemStack> seeds = seeds();
        boolean readyToHarvest = !pet.canSearchChests() || !needsStorage(level);
        if (lastPlot != null && canWorkAt(level, lastPlot, area, seeds, readyToHarvest)
                && (inReach(lastPlot) || findPath(Set.of(lastPlot)))) {
            target = lastPlot;
            return true;
        }
        BlockPos center = pet.mode() == YayaEntity.Mode.FOLLOW ? pet.blockPosition() : area.center();
        Set<BlockPos> candidates = new HashSet<>();
        for (int dy : HEIGHT_OFFSETS) {
            for (BlockPos.MutableBlockPos pos : BlockPos.spiralAround(center.above(dy), area.radius(), Direction.EAST, Direction.SOUTH)) {
                if (!canWorkAt(level, pos, area, seeds, readyToHarvest)) continue;
                if (inReach(pos)) {
                    target = pos.immutable();
                    return true;
                }
                candidates.add(pos.immutable());
            }
        }
        if (candidates.isEmpty() || !findPath(candidates)) {
            lastPlot = null;
            return false;
        }
        target = path.getTarget();
        return true;
    }

    private boolean findPath(Set<BlockPos> candidates) {
        Path candidate = pet.getNavigation().createPath(candidates, 0);
        if (candidate == null || !candidate.canReach()) return false;
        path = candidate;
        return true;
    }

    private boolean canWorkAt(ServerLevel level, BlockPos pos, YayaEntity.WorkArea area, List<ItemStack> seeds, boolean readyToHarvest) {
        if (!area.contains(pos) || rejected.containsKey(pos) || !level.hasChunkAt(pos)
                || !level.getWorldBorder().isWithinBounds(pos) || level.isOutsideBuildHeight(pos.above())) return false;
        BlockPos above = pos.above();
        if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) return false;
        BlockState crop = level.getBlockState(pos);
        return isMature(crop) ? readyToHarvest : !seedFor(level, pos, crop, seeds).isEmpty();
    }

    @Override public void start() {
        lastPlot = target;
        reachBy = pet.level().getGameTime() + 160;
        nextSearch = 0;
        if (path != null) pet.getNavigation().moveTo(path, .85);
    }

    @Override public boolean canContinueToUse() {
        if (target == null || !pet.canFarm()) return false;
        var area = pet.workArea();
        return area != null && area.contains(target);
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (target == null || !(pet.level() instanceof ServerLevel level)) return;
        if (!canContinueToUse()) {
            stop();
            return;
        }
        long now = level.getGameTime();
        pet.getLookControl().setLookAt(Vec3.atCenterOf(target));
        boolean worked = false;
        if (inReach(target) && level.hasChunkAt(target)) {
            BlockState crop = level.getBlockState(target);
            if (isMature(crop) && harvest(level, target, crop)) {
                pet.spendWorkMood(1);
                worked = true;
            }
            crop = level.getBlockState(target);
            if (!pet.isSad() && !isMature(crop) && plant(level, target, crop)) {
                pet.spendWorkMood(1);
                worked = true;
            }
        } else if (now < reachBy && !pet.getNavigation().isDone()) {
            return;
        }
        if (worked) {
            pet.swing(InteractionHand.MAIN_HAND, true);
        } else if (waitingHarvest == null || !waitingHarvest.pos.equals(target)) {
            rejected.put(target, now + RETRY_TICKS);
        }
        nextSearch = now + 5;
        stop();
        searching = worked;
    }

    @Override public void stop() {
        if (target != null) searching = false;
        pet.getNavigation().stop();
        target = null;
        path = null;
    }

    boolean isWorking() { return target != null; }

    YayaEntity.WorkPhase workPhase() {
        if (isWorking()) return YayaEntity.WorkPhase.WORKING;
        return searching && pet.workArea() != null ? YayaEntity.WorkPhase.SEARCHING : YayaEntity.WorkPhase.STOPPED;
    }

    void resetSearch() {
        searching = false;
        lastPlot = null;
        waitingHarvest = null;
        retryHarvest();
    }

    void retryHarvest() {
        nextSearch = 0;
        if (waitingHarvest != null) lastPlot = waitingHarvest.pos;
    }

    boolean needsStorage(ServerLevel level) {
        if (waitingHarvest == null) return false;
        BlockPos pos = waitingHarvest.pos;
        var area = pet.workArea();
        if (area == null || !area.contains(pos) || !level.hasChunkAt(pos) || level.getBlockState(pos) != waitingHarvest.crop
                || !ItemStack.matches(waitingHarvest.tool, pet.getMainHandItem())) {
            waitingHarvest = null;
            return false;
        }
        return !fitsInBackpack(waitingHarvest.drops);
    }

    private boolean fitsInBackpack(List<ItemStack> drops) {
        var backpack = pet.backpack();
        var copy = new SimpleContainer(backpack.getContainerSize());
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) copy.setItem(slot, backpack.getItem(slot).copy());
        for (ItemStack drop : drops) {
            if (!copy.addItem(drop).isEmpty()) return false;
        }
        return true;
    }

    private boolean inReach(BlockPos pos) {
        return pos.below().closerToCenterThan(pet.position(), 1.25) && pet.canReachFromHere(pos, pos.below());
    }

    private static boolean isMature(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        return state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
    }

    private boolean harvest(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.canEntityDestroy(level, pos, pet) || !ForgeEventFactory.onEntityDestroyBlock(pet, pos, state)) return false;
        ItemStack tool = pet.getMainHandItem();
        boolean cut = tool.getItem() instanceof HoeItem;
        List<ItemStack> drops;
        if (waitingHarvest != null && waitingHarvest.pos.equals(pos) && waitingHarvest.crop == state
                && ItemStack.matches(waitingHarvest.tool, tool)) {
            drops = waitingHarvest.drops;
        } else if (state.is(Blocks.NETHER_WART) && !cut) {
            drops = List.of(new ItemStack(Items.NETHER_WART));
        } else {
            drops = Block.getDrops(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null,
                    pet, cut ? ItemStack.EMPTY : tool);
        }
        if (pet.canSearchChests() && !fitsInBackpack(drops)) {
            waitingHarvest = new Harvest(pos, state, tool.copy(), drops);
            return false;
        }
        waitingHarvest = null;
        boolean changed;
        if (cut) {
            changed = level.removeBlock(pos, false);
        } else {
            var age = state.getBlock() instanceof CropBlock crop ? ((YayaCropBlockAccessor)crop).starfantasy$ageProperty() : NetherWartBlock.AGE;
            changed = level.setBlockAndUpdate(pos, state.setValue(age, 0));
        }
        if (!changed) return false;
        for (ItemStack stack : drops) Block.popResource(level, pos, pet.backpack().addItem(stack));
        state.spawnAfterBreak(level, pos, cut ? ItemStack.EMPTY : tool, true);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.gameEvent(pet, cut ? GameEvent.BLOCK_DESTROY : GameEvent.BLOCK_CHANGE, pos);
        return true;
    }

    private boolean plant(ServerLevel level, BlockPos pos, BlockState crop) {
        ItemStack seed = seedFor(level, pos, crop, seeds());
        if (!(seed.getItem() instanceof ItemNameBlockItem item)) return false;
        BlockPos soil = pos.below();
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, soil, false);
        var context = new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, seed, hit);
        if (!context.getClickedPos().equals(pos) || !item.place(context).consumesAction()) return false;
        pet.backpack().setChanged();
        return true;
    }

    private static ItemStack seedFor(ServerLevel level, BlockPos pos, BlockState crop, List<ItemStack> seeds) {
        if (seeds.isEmpty() || !crop.canBeReplaced() || crop.liquid()) return ItemStack.EMPTY;
        BlockPos soil = pos.below();
        BlockState base = level.getBlockState(soil);
        for (ItemStack seed : seeds) {
            var item = (ItemNameBlockItem)seed.getItem();
            if (base.canSustainPlant(level, soil, Direction.UP, (IPlantable)item.getBlock())) return seed;
        }
        return ItemStack.EMPTY;
    }

    private List<ItemStack> seeds() {
        List<ItemStack> seeds = new ArrayList<>();
        addSeed(seeds, pet.getMainHandItem());
        addSeed(seeds, pet.getOffhandItem());
        var backpack = pet.backpack();
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) addSeed(seeds, backpack.getItem(slot));
        return seeds;
    }

    private static void addSeed(List<ItemStack> seeds, ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof ItemNameBlockItem item && item.getBlock() instanceof IPlantable plant
                && (item.getBlock() == Blocks.NETHER_WART
                        || (plant.getPlantType(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == PlantType.CROP
                                && !plant.getPlant(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isAir()))) seeds.add(stack);
    }
}
