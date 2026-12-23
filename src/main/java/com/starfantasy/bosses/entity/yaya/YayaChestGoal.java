package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.mixin.YayaContainerLockAccessor;
import com.starfantasy.bosses.mixin.YayaContainerLootAccessor;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.YayaChestPickupMessage;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class YayaChestGoal extends Goal {
    static final int OPEN_TICKS = 24, TAKE_TICK = 14;
    private static final int SEARCH_INTERVAL = 200, LID_DELAY = 6, SKIP_TICKS = 600;
    private static final int STORAGE_RETRY = 100, MAX_STORED_STACKS = 3;
    private static final double INTERACT_DISTANCE = 1.95;
    private final YayaEntity pet;
    private final Map<BlockPos, Long> skippedUntil = new HashMap<>();
    private final Map<BlockPos, Long> storageUnreachable = new HashMap<>();
    private Chest target;
    private Path path;
    private long nextSearch, nextStorageSearch, reachBy, openUntil;
    private boolean lidOpen, searched, storing, eatingSnack, mealRequestedByCatch;

    YayaChestGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }
    boolean hasCatchMealRequest() { return mealRequestedByCatch; }
    void requestMealAfterCatch() { mealRequestedByCatch = true; }
    void clearCatchMealRequest() { mealRequestedByCatch = false; }
    void retryMealSearch() { nextSearch = 0; }

    @Override public boolean canUse() {
        if (!pet.onGround() || pet.hasPendingChestMeal() || !pet.canLookForMeal()
                || !(pet.level() instanceof ServerLevel level)) return false;
        var area = pet.workArea();
        boolean useChests = area != null && pet.canSearchChests();
        if (!useChests && pet.snack().isEmpty()) {
            clearCatchMealRequest();
            return false;
        }
        long now = level.getGameTime();
        if (pet.job() == YayaEntity.Job.FISH) {
            if (useChests && needsStorage(level) && tryStorage(level, area, now)) return true;
            if (!mealRequestedByCatch && (!pet.isSad() || now < nextSearch)) return false;
            nextSearch = now + SEARCH_INTERVAL;
            if (selectMeal(level, area, now, useChests)) return true;
            clearCatchMealRequest();
            return false;
        }
        if (now >= nextSearch) {
            nextSearch = now + SEARCH_INTERVAL;
            float chance = YayaEntity.mealSearchChance(pet.mood());
            if (chance > 0 && pet.getRandom().nextFloat() < chance && selectMeal(level, area, now, useChests)) return true;
        }
        return useChests && needsStorage(level) && tryStorage(level, area, now);
    }

    private boolean selectMeal(ServerLevel level, YayaEntity.WorkArea area, long now, boolean useChests) {
        if (YayaEntity.isSnack(pet.snack().getItem(0), pet)) {
            eatingSnack = true;
            return true;
        }
        return useChests && selectChest(level, area, now, false);
    }

    private boolean tryStorage(ServerLevel level, YayaEntity.WorkArea area, long now) {
        if (now < nextStorageSearch) return false;
        nextStorageSearch = now + STORAGE_RETRY;
        return selectChest(level, area, now, true);
    }

    private boolean selectChest(ServerLevel level, YayaEntity.WorkArea area, long now, boolean storage) {
        Map<BlockPos, Long> skipped = storage ? storageUnreachable : skippedUntil;
        skipped.values().removeIf(until -> now >= until);
        var navigation = (YayaNavigation)pet.getNavigation();
        for (Chest chest : findChests(level, area, skipped, storage)) {
            boolean beside = besideChest(chest);
            Path route = beside ? null : navigation.findInteractionPath(chest.first.getBlockPos(), chest.secondPos(), INTERACT_DISTANCE);
            if (beside || route != null) {
                target = chest;
                path = route;
                storing = storage;
                return true;
            }
            if (!storage) defer(chest.first.getBlockPos(), now);
        }
        return false;
    }

    @Override public void start() {
        if (eatingSnack) {
            eatingSnack = false;
            clearCatchMealRequest();
            pet.eatSnack((ServerLevel)pet.level());
            return;
        }
        reachBy = pet.level().getGameTime() + 160;
        if (path != null) pet.getNavigation().moveTo(path, 1);
    }

    @Override public boolean canContinueToUse() {
        return target != null && pet.canSearchChests() && (openUntil != 0 || targetInWorkArea())
                && (!storing || (pet.job() != YayaEntity.Job.FISH && pet.job() != YayaEntity.Job.MINE) || pet.canWorkNow());
    }

    private boolean targetInWorkArea() {
        var area = pet.workArea();
        return area != null && area.contains(target.first.getBlockPos());
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (target == null || !(pet.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        var pos = target.first.getBlockPos();
        pet.getLookControl().setLookAt(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
        if (openUntil == 0) {
            var navigation = (YayaNavigation)pet.getNavigation();
            if (!targetInWorkArea()) {
                stop();
                return;
            }
            if (besideChest(target)) {
                Chest current = getChest(level, pos);
                if (!target.sameBlocks(current) || isUsedByAnotherPet(level, current)) {
                    stop();
                    return;
                }
                openUntil = now + OPEN_TICKS;
                pet.beginOpeningChest(pos, openUntil);
            } else if (now >= reachBy || (navigation.isDone() && !navigation.finishInteractionApproach(path))) {
                if (storing) {
                    storageUnreachable.put(pos, now + STORAGE_RETRY);
                    if (target.second != null) storageUnreachable.put(target.secondPos(), now + STORAGE_RETRY);
                } else {
                    defer(pos, now);
                }
                stop();
            }
            return;
        }

        if (!lidOpen && now >= openUntil - OPEN_TICKS + LID_DELAY) {
            if (!target.sameBlocks(getChest(level, pos)) || !besideChest(target)) {
                stop();
                return;
            }
            lidOpen = true;
            animateLid(level, true);
        }
        if (!storing && !searched && now >= openUntil - OPEN_TICKS + TAKE_TICK) {
            searched = true;
            takeMeal(level, pos);
        }
        if (now >= openUntil) {
            if (storing) storeItems(level, pos, now);
            else pet.eatChestMeal(level);
            clearAttempt();
        }
    }

    private void takeMeal(ServerLevel level, BlockPos pos) {
        Chest current = getChest(level, pos);
        if (!target.sameBlocks(current) || !besideChest(current)) return;
        Meal meal = findFood(current.inventory);
        ItemStack taken = meal == null ? ItemStack.EMPTY : current.inventory.removeItem(meal.slot, 1);
        if (taken.isEmpty()) {
            defer(pos, openUntil);
            if (current.second != null) defer(current.secondPos(), openUntil);
        } else {
            clearCatchMealRequest();
            pet.queueChestMeal(taken, meal.tea, meal.food, pos);
            current.inventory.setChanged();
        }
    }

    @Override public void stop() {
        if (openUntil != 0 && target != null && pet.hasPendingChestMeal() && pet.level() instanceof ServerLevel level) {
            BlockPos chest = target.first.getBlockPos();
            float progress = 1 - (openUntil - level.getGameTime()) / (float)(OPEN_TICKS - TAKE_TICK);
            Vec3 drop = YayaChestPickupMessage.flightPosition(chest, pet.position().add(0, pet.getBbHeight() * .6, 0),
                    Mth.clamp(progress, 0, 1));
            if (BlockPos.containing(drop).equals(chest)) drop = new Vec3(drop.x, Math.max(drop.y, chest.getY() + .9), drop.z);
            StarFantasyBossNetwork.cancelYayaChestPickup(pet);
            pet.dropChestMeal(level, drop);
        }
        clearAttempt();
    }

    void clearAttempt() {
        if (target != null) {
            if (lidOpen && pet.level() instanceof ServerLevel level) animateLid(level, false);
            pet.getNavigation().stop();
        }
        pet.finishOpeningChest();
        target = null;
        path = null;
        openUntil = 0;
        lidOpen = false;
        searched = false;
        storing = false;
    }

    boolean isSeeking() { return target != null; }
    boolean openingAt(BlockPos pos) { return openUntil != 0 && target != null && target.includes(pos); }

    private List<Chest> findChests(ServerLevel level, YayaEntity.WorkArea area, Map<BlockPos, Long> skipped, boolean storage) {
        List<Chest> candidates = new ArrayList<>();
        boolean requiresFood = !storage && (pet.job() == YayaEntity.Job.FISH || pet.job() == YayaEntity.Job.MINE);
        area.loadedChunks(level).forEach(chunk -> {
            for (var entry : chunk.getBlockEntities().entrySet()) {
                if (!(entry.getValue() instanceof ChestBlockEntity)) continue;
                BlockPos pos = entry.getKey();
                if (!area.contains(pos) || skipped.containsKey(pos)) continue;
                Chest chest = getChest(level, pos);
                if (chest != null && (!storage || canStoreIn(chest.inventory))
                        && (!requiresFood || findFood(chest.inventory) != null) && !isUsedByAnotherPet(level, chest))
                    candidates.add(chest);
            }
        });
        BlockPos petPos = pet.blockPosition();
        candidates.sort(Comparator.comparingDouble(chest -> petPos.distSqr(chest.first.getBlockPos())));
        return candidates;
    }

    private boolean needsStorage(ServerLevel level) {
        if (pet.job() == YayaEntity.Job.FISH || pet.job() == YayaEntity.Job.MINE)
            return pet.canWorkNow() && !pet.hasFreeBackpackSlot();
        if (pet.needsFarmStorage(level)) return true;
        var backpack = pet.backpack();
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            ItemStack stack = backpack.getItem(slot);
            if (stack.isEmpty() || stack.getCount() < Math.min(stack.getMaxStackSize(), backpack.getMaxStackSize())) return false;
        }
        return true;
    }

    private boolean canStoreIn(Container inventory) {
        var backpack = pet.backpack();
        for (int slot = backpack.getContainerSize() - 1; slot >= 0; slot--) {
            ItemStack stack = backpack.getItem(slot);
            if (stack.isEmpty()) continue;
            for (int destination = inventory.getContainerSize() - 1; destination >= 0; destination--) {
                if (roomInSlot(inventory, destination, stack) > 0) return true;
            }
        }
        return false;
    }

    private void storeItems(ServerLevel level, BlockPos pos, long now) {
        Chest current = getChest(level, pos);
        if (!pet.canSearchChests() || !target.sameBlocks(current) || !besideChest(current) || !needsStorage(level)) return;
        var backpack = pet.backpack();
        int storedStacks = 0;
        for (int slot = backpack.getContainerSize() - 1; slot >= 0 && storedStacks < MAX_STORED_STACKS; slot--) {
            ItemStack original = backpack.getItem(slot);
            if (original.isEmpty()) continue;
            ItemStack rest = original.copy();
            storeInSlots(current.inventory, rest, false);
            storeInSlots(current.inventory, rest, true);
            if (rest.getCount() == original.getCount()) continue;
            backpack.setItem(slot, rest.isEmpty() ? ItemStack.EMPTY : rest);
            storedStacks++;
        }
        if (storedStacks == 0) return;
        current.inventory.setChanged();
        pet.onChestStorageChanged();
        nextStorageSearch = now + 5;
    }

    private static void storeInSlots(Container inventory, ItemStack stack, boolean emptySlots) {
        for (int slot = inventory.getContainerSize() - 1; slot >= 0 && !stack.isEmpty(); slot--) {
            ItemStack contents = inventory.getItem(slot);
            if (contents.isEmpty() != emptySlots) continue;
            int count = Math.min(stack.getCount(), roomInSlot(inventory, slot, stack));
            if (count <= 0) continue;
            if (emptySlots) inventory.setItem(slot, stack.copyWithCount(count));
            else contents.grow(count);
            stack.shrink(count);
        }
    }

    private static int roomInSlot(Container inventory, int slot, ItemStack stack) {
        ItemStack contents = inventory.getItem(slot);
        if (!inventory.canPlaceItem(slot, stack) || (!contents.isEmpty() && !ItemStack.isSameItemSameTags(contents, stack))) return 0;
        return Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize()) - contents.getCount();
    }

    private static Chest getChest(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock block) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity first)
                || !isUnlocked(first)) return null;
        ChestBlockEntity second = null;
        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos neighbor = pos.relative(ChestBlock.getConnectedDirection(state));
            if (!level.hasChunkAt(neighbor) || !(level.getBlockEntity(neighbor) instanceof ChestBlockEntity other)
                    || !isUnlocked(other)) return null;
            second = other;
        }
        Container inventory = ChestBlock.getContainer(block, state, level, pos, false);
        if (inventory == null || (second != null && inventory == first)) return null;
        return new Chest(inventory, first, second);
    }

    private static boolean isUnlocked(ChestBlockEntity chest) {
        return !chest.isRemoved() && ((YayaContainerLockAccessor)chest).starfantasy$lock().unlocksWith(ItemStack.EMPTY)
                && ((YayaContainerLootAccessor)chest).starfantasy$lootTable() == null;
    }

    private Meal findFood(Container inventory) {
        Meal fallback = null;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.is(StarFantasyBossItemRegistry.MILK_TEA.get())) return new Meal(slot, true, null);
            if (fallback == null) {
                FoodProperties food = stack.getFoodProperties(pet);
                if (food != null) fallback = new Meal(slot, false, food);
            }
        }
        return fallback;
    }

    private boolean besideChest(Chest chest) {
        BlockPos pos = chest.first.getBlockPos();
        return pos.closerToCenterThan(pet.position(), INTERACT_DISTANCE) && pet.canReachFromHere(pos, chest.secondPos());
    }

    private boolean isUsedByAnotherPet(ServerLevel level, Chest chest) {
        return !level.getEntitiesOfClass(YayaEntity.class, new AABB(chest.first.getBlockPos()).inflate(4),
                other -> other != pet && (other.openingChestAt(chest.first.getBlockPos())
                        || (chest.second != null && other.openingChestAt(chest.secondPos())))).isEmpty();
    }

    private void defer(BlockPos pos, long now) { skippedUntil.put(pos, now + SKIP_TICKS); }

    private void animateLid(ServerLevel level, boolean open) {
        boolean playSound = animateHalf(level, target.first, open);
        if (target.second != null) playSound |= animateHalf(level, target.second, open);
        if (playSound) level.playSound(null, target.first.getBlockPos(), open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
                SoundSource.BLOCKS, .5F, .9F + pet.getRandom().nextFloat() * .1F);
    }

    private static boolean animateHalf(ServerLevel level, ChestBlockEntity half, boolean open) {
        BlockPos pos = half.getBlockPos();
        if (!level.hasChunkAt(pos) || half.isRemoved() || level.getBlockEntity(pos) != half) return false;
        int players = ChestBlockEntity.getOpenCount(level, pos);
        if (players != 0) return false;
        level.blockEvent(pos, half.getBlockState().getBlock(), 1, open ? 1 : 0);
        return true;
    }

    private record Chest(Container inventory, ChestBlockEntity first, ChestBlockEntity second) {
        BlockPos secondPos() { return second == null ? null : second.getBlockPos(); }
        boolean includes(BlockPos pos) { return first.getBlockPos().equals(pos) || (second != null && secondPos().equals(pos)); }
        boolean sameBlocks(Chest other) { return other != null && first == other.first && second == other.second; }
    }

    private record Meal(int slot, boolean tea, FoodProperties food) {}
}
