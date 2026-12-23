package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;

final class YayaFishingGoal extends Goal {
    static final byte CASTING = 1, WAITING = 2, REELING = 3;
    private static final int[] CAST_DISTANCES = {3, 4, 2, 1};
    private static final int CANDIDATES_PER_SCAN = 48;
    private static final int MAX_BANKS_PER_SCAN = 4;
    private static final double AT_BANK_SQR = .75 * .75;
    private static final List<BlockPos> BANK_OFFSETS = bankOffsets();

    private final YayaEntity pet;
    private BlockPos searchCenter;
    private int cursor;
    private long nextSearch, nextCast, arriveBy;
    private Spot spot;
    private Path path;
    private YayaFishingHook hook;
    private ItemStack castRod = ItemStack.EMPTY;
    private YayaFishingRig rig;
    private boolean working, searching;

    private record Spot(BlockPos bank, BlockPos water) {}

    YayaFishingGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    boolean isWorking() { return working; }

    YayaEntity.WorkPhase workPhase() {
        if (working) return YayaEntity.WorkPhase.WORKING;
        return searching && !pet.hasCatchMealRequest() && pet.hasFreeBackpackSlot()
                && pet.canPrepareWorkTool(ToolActions.FISHING_ROD_CAST) && pet.workArea() != null
                ? YayaEntity.WorkPhase.SEARCHING : YayaEntity.WorkPhase.STOPPED;
    }

    private boolean canStartCast() {
        return !pet.isSad() && !pet.hasCatchMealRequest() && pet.hasFreeBackpackSlot()
                && pet.prepareWorkTool(ToolActions.FISHING_ROD_CAST);
    }

    @Override public boolean canUse() {
        if (!(pet.level() instanceof ServerLevel level) || !pet.canFish() || level.getGameTime() < nextSearch) return false;
        var area = pet.workArea();
        if (area == null || !canStartCast()) return false;
        rig = YayaFishingRig.inspect(pet.getMainHandItem());
        if (spot != null && validSpot(level, area)) {
            if (atBank() || planWalk(spot.bank())) return true;
            spot = null;
        }
        return findSpot(level, area);
    }

    @Override public boolean canContinueToUse() {
        if (!working || !pet.canFish() || spot == null) return false;
        var area = pet.workArea();
        if (area == null || !area.contains(spot.bank()) || !area.contains(spot.water())) return false;
        if (hook != null) return sameRod() && !hook.isRemoved() && atBank();
        return pet.fishingPhase() == REELING || canStartCast();
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        searching = false;
        working = true;
        arriveBy = pet.level().getGameTime() + 160;
        if (path != null) pet.getNavigation().moveTo(path, 1);
    }

    @Override public void stop() {
        if (!working) return;
        searching = true;
        working = false;
        pet.getNavigation().stop();
        if (hook != null) hook.discard();
        hook = null;
        path = null;
        castRod = ItemStack.EMPTY;
        pet.setFishingPhase((byte)0);
    }

    void reset() {
        stop();
        searching = false;
        spot = null;
        searchCenter = null;
        cursor = 0;
        nextSearch = nextCast = 0;
    }

    @Override public void tick() {
        ServerLevel level = (ServerLevel)pet.level();
        long now = level.getGameTime();
        if (!atBank()) {
            if (now >= arriveBy || pet.getNavigation().isDone()) invalidate(now);
            return;
        }

        pet.stopMovement();
        Vec3 water = floatPosition(spot.water());
        float yaw = (float)(Math.toDegrees(Math.atan2(water.z - pet.getZ(), water.x - pet.getX())) - 90);
        pet.setYRot(yaw);
        pet.setYBodyRot(yaw);
        pet.getLookControl().setLookAt(water.x, water.y, water.z);
        if (hook != null) {
            if (hook.isFloating()) pet.setFishingPhase(WAITING);
            return;
        }
        if (now < nextCast) return;
        if (pet.fishingPhase() == REELING) {
            stop();
            return;
        }
        if (!canStartCast()) {
            stop();
            return;
        }
        rig = YayaFishingRig.inspect(pet.getMainHandItem());
        if (!validSpot(level, pet.workArea())) {
            invalidate(now);
            return;
        }
        cast(level, water, now);
    }

    private void cast(ServerLevel level, Vec3 water, long now) {
        YayaFishingHook projectile = StarFantasyBossEntityRegistry.YAYA_FISHING_HOOK.get().create(level);
        nextCast = now + 16;
        if (projectile == null) return;
        castRod = pet.getMainHandItem().copy();
        Vec3 start = pet.getEyePosition().add(water.subtract(pet.getEyePosition()).normalize().scale(.22));
        projectile.cast(pet, spot.water(), start, rig);
        hook = projectile;
        if (!level.addFreshEntity(projectile)) {
            hook = null;
            castRod = ItemStack.EMPTY;
            return;
        }
        pet.setFishingPhase(CASTING);
        pet.playSound(SoundEvents.FISHING_BOBBER_THROW, .5f, 1);
    }

    boolean keeps(YayaFishingHook projectile) {
        if (hook != projectile || !pet.canFish() || !sameRod() || !atBank()) return false;
        var area = pet.workArea();
        return area != null && area.contains(spot.bank()) && area.contains(spot.water());
    }

    void onCatch(YayaFishingHook projectile, List<ItemStack> loot) {
        if (!keeps(projectile)) return;
        var rod = pet.getMainHandItem();
        if (!loot.isEmpty()) {
            var level = (ServerLevel)pet.level();
            for (ItemStack result : loot) {
                ItemStack excess = pet.backpack().addItem(result);
                if (!excess.isEmpty()) pet.spawnAtLocation(excess);
                level.addFreshEntity(new ExperienceOrb(level, pet.getX(), pet.getY() + .5, pet.getZ(),
                        pet.getRandom().nextInt(6) + 1));
            }
            pet.finishFishingCatch();
            rig.consumeBait(rod, pet.getRandom());
            if (pet.getRandom().nextDouble() >= rig.durabilityProtection())
                rod.hurtAndBreak(1, pet, yaya -> yaya.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        }
        pet.setFishingPhase(REELING);
        pet.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, .5f, 1);
        hook = null;
        castRod = ItemStack.EMPTY;
        nextCast = pet.level().getGameTime() + 12;
    }

    private boolean sameRod() {
        var held = pet.getMainHandItem();
        return held.canPerformAction(ToolActions.FISHING_ROD_CAST) && YayaEntity.sameWorkTool(castRod, held);
    }
    private boolean atBank() { return spot != null && pet.distanceToSqr(Vec3.atBottomCenterOf(spot.bank())) <= AT_BANK_SQR; }

    private void invalidate(long now) {
        stop();
        searching = false;
        spot = null;
        nextSearch = now + 30;
    }

    private boolean planWalk(BlockPos bank) {
        path = pet.getNavigation().createPath(bank, 0);
        return path != null && path.canReach();
    }

    private boolean findSpot(ServerLevel level, YayaEntity.WorkArea area) {
        searching = true;
        if (!area.center().equals(searchCenter)) {
            searchCenter = area.center().immutable();
            cursor = 0;
        }
        int banks = 0;
        for (int i = 0; i < CANDIDATES_PER_SCAN && banks < MAX_BANKS_PER_SCAN && cursor < BANK_OFFSETS.size(); i++) {
            BlockPos bank = searchCenter.offset(BANK_OFFSETS.get(cursor++));
            if (!area.contains(bank) || !dryBank(level, bank)) continue;
            banks++;
            BlockPos water = waterFromBank(level, area, bank);
            if (water == null) continue;
            if (pet.distanceToSqr(Vec3.atBottomCenterOf(bank)) <= AT_BANK_SQR) {
                path = null;
            } else if (!planWalk(bank)) {
                nextSearch = level.getGameTime() + 8;
                return false;
            }
            spot = new Spot(bank, water);
            return true;
        }
        if (cursor == BANK_OFFSETS.size()) {
            searching = false;
            cursor = 0;
            nextSearch = level.getGameTime() + 100 + pet.getRandom().nextInt(40);
        }
        return false;
    }

    private BlockPos waterFromBank(ServerLevel level, YayaEntity.WorkArea area, BlockPos bank) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int drop = 1; drop <= 6; drop++) {
                for (int distance : CAST_DISTANCES) {
                    BlockPos water = bank.relative(direction, distance).below(drop);
                    if (area.contains(water) && YayaFishingHook.isSurface(level, water, rig)
                            && clearCast(level, bank, water)) return water;
                }
            }
        }
        return null;
    }

    private boolean validSpot(ServerLevel level, YayaEntity.WorkArea area) {
        return area != null && area.contains(spot.bank()) && area.contains(spot.water()) && dryBank(level, spot.bank())
                && YayaFishingHook.isSurface(level, spot.water(), rig) && clearCast(level, spot.bank(), spot.water());
    }

    private boolean clearCast(ServerLevel level, BlockPos bank, BlockPos water) {
        Vec3 start = Vec3.atBottomCenterOf(bank).add(0, pet.getEyeHeight(), 0);
        Vec3 end = floatPosition(water);
        Vec3 middle = start.lerp(end, .5).add(0, YayaFishingHook.CAST_ARC, 0);
        return clearSegment(level, start, middle) && clearSegment(level, middle, end);
    }

    private boolean clearSegment(ServerLevel level, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pet))
                .getType() == HitResult.Type.MISS;
    }

    private boolean dryBank(ServerLevel level, BlockPos bank) {
        if (!level.hasChunkAt(bank) || !level.getWorldBorder().isWithinBounds(bank) || level.isOutsideBuildHeight(bank)
                || !level.getFluidState(bank).isEmpty()) return false;
        BlockPos floor = bank.below();
        var ground = level.getBlockState(floor);
        return ground.isFaceSturdy(level, floor, Direction.UP) && !ground.is(Blocks.MAGMA_BLOCK)
                && !ground.is(Blocks.CAMPFIRE) && !ground.is(Blocks.SOUL_CAMPFIRE)
                && level.noCollision(pet, pet.getDimensions(pet.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(bank)));
    }

    static Vec3 floatPosition(BlockPos water) { return Vec3.atBottomCenterOf(water).add(0, .86, 0); }

    private static List<BlockPos> bankOffsets() {
        var result = new ArrayList<BlockPos>();
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = -4; y <= 4; y++) {
            if (x * x + y * y + z * z <= 144) result.add(new BlockPos(x, y, z));
        }
        result.sort(Comparator.comparingInt(pos -> pos.getX() * pos.getX() + pos.getZ() * pos.getZ() + 4 * pos.getY() * pos.getY()));
        return List.copyOf(result);
    }
}
