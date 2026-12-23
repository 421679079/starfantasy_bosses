package com.starfantasy.bosses.entity.yaya;

import com.mojang.authlib.GameProfile;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class YayaMiningGoal extends Goal {
    private static final int HEIGHT = 3, SCAN_BUDGET = 96, PATH_BUDGET = 2;
    private static final double REACH_SQR = 9;
    private static final double PREFERRED_HORIZONTAL_REACH_SQR = .8 * .8;
    private static final List<BlockPos> OFFSETS = offsets();
    private static final List<BlockPos> NEARBY_OFFSETS = BlockPos.withinManhattanStream(BlockPos.ZERO, 1, 1, 1)
            .filter(pos -> !pos.equals(BlockPos.ZERO)).map(BlockPos::immutable).toList();

    private final YayaEntity pet;
    private final Map<BlockPos, Long> rejected = new HashMap<>();
    private YayaEntity.WorkArea scanArea;
    private int cursor;
    private boolean ores = true, searching;
    private long nextSearch, arriveBy;
    private BlockPos target, lastMined;
    private BlockState expected;
    private Path path;
    private float progress;
    private int crack = -1;
    private ItemStack tool = ItemStack.EMPTY;
    private MiningPlayer miner;

    YayaMiningGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    static boolean isPick(ItemStack stack) {
        return stack.canPerformAction(ToolActions.PICKAXE_DIG);
    }

    boolean isWorking() { return target != null; }

    YayaEntity.WorkPhase workPhase() {
        if (isWorking()) return YayaEntity.WorkPhase.WORKING;
        return searching && pet.canMine() && pet.canPrepareWorkTool(ToolActions.PICKAXE_DIG)
                && pet.miningWorkArea() != null ? YayaEntity.WorkPhase.SEARCHING : YayaEntity.WorkPhase.STOPPED;
    }

    @Override public boolean canUse() {
        if (!(pet.level() instanceof ServerLevel level) || !pet.canMine() || level.getGameTime() < nextSearch)
            return false;
        var area = pet.miningWorkArea();
        if (area == null || !pet.prepareWorkTool(ToolActions.PICKAXE_DIG)) return false;
        searching = true;
        if (lastMined != null && !inside(area, lastMined)) {
            lastMined = null;
            cursor = 0;
            ores = true;
        }
        if (scanArea == null || scanArea.radius() != area.radius() || scanArea.center().getY() != area.center().getY()
                || scanArea.center().distSqr(area.center()) > 4) {
            scanArea = area;
            cursor = 0;
            ores = true;
        }
        long now = level.getGameTime();
        rejected.values().removeIf(until -> now >= until);
        var offsets = lastMined == null ? OFFSETS : NEARBY_OFFSETS;
        BlockPos center = lastMined == null ? scanArea.center() : lastMined;
        int paths = 0;
        for (int checked = 0; checked < SCAN_BUDGET && cursor < offsets.size(); checked++) {
            BlockPos pos = center.offset(offsets.get(cursor++));
            if (!inside(area, pos) || !level.hasChunkAt(pos) || rejected.containsKey(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(Tags.Blocks.ORES) != ores || !validBlock(level, pos, state)) continue;
            Vec3 feet = pet.position();
            Vec3 hit = pet.onGround() ? face(level, feet, pos) : null;
            if (nearFace(feet, hit)) return target(pos, state, null);
            if (hit == null && !exposed(level, pos)) continue;
            Path approach = approach(level, pos, area, hit != null);
            if (approach != null || hit != null) return target(pos, state, approach);
            rejected.put(pos, now + 40);
            if (++paths >= PATH_BUDGET) break;
        }
        if (cursor >= offsets.size()) {
            cursor = 0;
            if (!ores) {
                if (lastMined != null) lastMined = null;
                else {
                    scanArea = area;
                    nextSearch = now + 40;
                    searching = false;
                }
            }
            ores = !ores;
        }
        return false;
    }

    private boolean target(BlockPos pos, BlockState state, Path approach) {
        searching = false;
        target = pos;
        expected = state;
        path = approach;
        tool = pet.getMainHandItem().copy();
        return true;
    }

    @Override public void start() {
        arriveBy = pet.level().getGameTime() + 140;
        if (path != null) pet.getNavigation().moveTo(path, 1);
    }

    @Override public boolean canContinueToUse() {
        return target != null && pet.canMine() && pet.hasUsableWorkTool(ToolActions.PICKAXE_DIG)
                && YayaEntity.sameWorkTool(tool, pet.getMainHandItem())
                && inside(pet.miningWorkArea(), target) && pet.level().hasChunkAt(target)
                && pet.level().getBlockState(target) == expected;
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (target == null) return;
        ServerLevel level = (ServerLevel)pet.level();
        if (!canContinueToUse() || !safelyExposed(level, target, expected)) {
            stop();
            return;
        }
        Vec3 hit = pet.onGround() ? face(level, pet.position(), target) : null;
        if (path != null) {
            var navigation = (YayaNavigation)pet.getNavigation();
            if (!nearFace(pet.position(), hit) && level.getGameTime() < arriveBy
                    && (!navigation.isDone() || navigation.finishInteractionApproach(path))) return;
            path = null;
        }
        if (hit == null) {
            reject(level);
            return;
        }
        pet.stopMovement();
        float yaw = (float)(Math.toDegrees(Math.atan2(hit.z - pet.getZ(), hit.x - pet.getX())) - 90);
        pet.setYRot(yaw);
        pet.setYBodyRot(yaw);
        pet.getLookControl().setLookAt(hit.x, hit.y, hit.z);

        float step = digProgress(level);
        if (!Float.isFinite(step) || step <= 0) {
            reject(level);
            return;
        }
        pet.setMining(true);
        progress += step;
        if (progress >= 1) {
            if (!harvest(level)) {
                reject(level);
                return;
            }
            lastMined = target;
            stop();
            cursor = 0;
            ores = true;
            rejected.clear();
            return;
        }
        int stage = Mth.clamp((int)(progress * 10), 0, 9);
        if (stage != crack) {
            crack = stage;
            level.destroyBlockProgress(pet.getId(), target, crack);
        }
    }

    @Override public void stop() {
        if (target == null) return;
        searching = true;
        if (crack >= 0 && pet.level() instanceof ServerLevel level)
            level.destroyBlockProgress(pet.getId(), target, -1);
        pet.setMining(false);
        pet.getNavigation().stop();
        target = null;
        expected = null;
        path = null;
        tool = ItemStack.EMPTY;
        progress = 0;
        crack = -1;
    }

    void reset() {
        stop();
        scanArea = null;
        lastMined = null;
        cursor = 0;
        ores = true;
        nextSearch = 0;
        searching = false;
        rejected.clear();
    }

    private void reject(ServerLevel level) {
        rejected.put(target, level.getGameTime() + 100);
        stop();
    }

    private boolean validBlock(ServerLevel level, BlockPos pos, BlockState state) {
        return pet.canMineBlock(state) && level.getWorldBorder().isWithinBounds(pos)
                && state.getDestroySpeed(level, pos) >= 0
                && (!state.requiresCorrectToolForDrops() || pet.getMainHandItem().isCorrectToolForDrops(state))
                && safelyExposed(level, pos, state);
    }

    private static boolean inside(YayaEntity.WorkArea area, BlockPos pos) {
        if (area == null || pos.getY() < area.center().getY() || pos.getY() >= area.center().getY() + HEIGHT) return false;
        return insideHorizontal(area, pos);
    }

    private static boolean insideHorizontal(YayaEntity.WorkArea area, BlockPos pos) {
        long x = (long)pos.getX() - area.center().getX(), z = (long)pos.getZ() - area.center().getZ();
        return x * x + z * z <= (long)area.radius() * area.radius();
    }

    static boolean safelyExposed(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos above = pos.above();
        if (!state.getFluidState().isEmpty() || !level.hasChunkAt(above) || level.isOutsideBuildHeight(above)
                || !level.getFluidState(above).isEmpty() || level.getBlockState(above).getBlock() instanceof FallingBlock)
            return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(side);
            if (!level.hasChunkAt(neighbor) || !level.getFluidState(neighbor).isEmpty()) return false;
        }
        return true;
    }

    private static boolean exposed(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (level.hasChunkAt(neighbor) && level.getBlockState(neighbor).getCollisionShape(level, neighbor).isEmpty())
                return true;
        }
        return false;
    }

    private Vec3 face(ServerLevel level, Vec3 feet, BlockPos pos) {
        int y = Mth.floor(feet.y + 1.0e-5);
        if (pos.getY() < y || pos.getY() >= y + HEIGHT) return null;
        Vec3 eyes = feet.add(0, pet.getEyeHeight(), 0);
        Vec3 center = Vec3.atCenterOf(pos);
        if (eyes.distanceToSqr(center) > 16) return null;
        var hit = level.clip(new ClipContext(eyes, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pet));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
                && eyes.distanceToSqr(hit.getLocation()) <= REACH_SQR ? hit.getLocation() : null;
    }

    private static boolean nearFace(Vec3 feet, Vec3 hit) {
        return hit != null && hit.subtract(feet).horizontalDistanceSqr() <= PREFERRED_HORIZONTAL_REACH_SQR;
    }

    private Path approach(ServerLevel level, BlockPos pos, YayaEntity.WorkArea area, boolean alreadyInReach) {
        var nearby = new HashSet<BlockPos>();
        var farther = new HashSet<BlockPos>();
        for (BlockPos cursor : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 0, 2))) {
            if (cursor.equals(pos) || !insideHorizontal(area, cursor) || !level.hasChunkAt(cursor)) continue;
            BlockPos floor = cursor.below();
            if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) continue;
            Vec3 feet = Vec3.atBottomCenterOf(cursor);
            if (!level.noCollision(pet, pet.getDimensions(pet.getPose()).makeBoundingBox(feet))) continue;
            Vec3 hit = face(level, feet, pos);
            if (nearFace(feet, hit)) nearby.add(cursor.immutable());
            else if (hit != null && !alreadyInReach) farther.add(cursor.immutable());
        }
        Path closePath = reachablePath(nearby);
        return closePath != null ? closePath : reachablePath(farther);
    }

    private Path reachablePath(Set<BlockPos> endings) {
        if (endings.isEmpty()) return null;
        Path result = pet.getNavigation().createPath(endings, 0);
        return result != null && result.canReach() ? result : null;
    }

    private MiningPlayer miner(ServerLevel level) {
        if (miner == null || miner.level() != level || !miner.getUUID().equals(pet.getOwnerUUID())) {
            var owner = pet.getOwner();
            var profile = owner instanceof net.minecraft.world.entity.player.Player player
                    ? player.getGameProfile() : new GameProfile(pet.getOwnerUUID(), "[Yaya]");
            miner = new MiningPlayer(level, profile);
        }
        miner.setPos(pet.position());
        miner.setOnGround(pet.onGround());
        return miner;
    }

    private float digProgress(ServerLevel level) {
        ItemStack held = pet.getMainHandItem();
        if (tool.getDamageValue() != held.getDamageValue()) tool = held.copy();
        var proxy = miner(level);
        proxy.setItemSlot(EquipmentSlot.MAINHAND, tool);
        try {
            return expected.canHarvestBlock(level, target, proxy) ? expected.getDestroyProgress(proxy, level, target) : 0;
        } finally {
            proxy.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    private boolean canBreakNow(ServerLevel level) {
        return canContinueToUse() && validBlock(level, target, expected)
                && pet.onGround() && face(level, pet.position(), target) != null;
    }

    private boolean harvest(ServerLevel level) {
        if (!canBreakNow(level)) return false;
        var proxy = miner(level);
        proxy.setItemSlot(EquipmentSlot.MAINHAND, tool.copy());
        proxy.allowed = target;
        try {
            int xp = ForgeHooks.onBlockBreakEvent(level, GameType.SURVIVAL, proxy, target);
            if (xp < 0 || !canBreakNow(level)) return false;
            var drops = Block.getDrops(expected, level, target, null, proxy, tool);
            if (!canBreakNow(level) || !level.destroyBlock(target, false, pet)) return false;
            for (ItemStack drop : drops) {
                ItemStack excess = pet.backpack().addItem(drop);
                if (!excess.isEmpty()) Block.popResource(level, target, excess);
            }
            if (xp > 0) ExperienceOrb.award(level, Vec3.atCenterOf(target), xp);
            pet.getMainHandItem().hurtAndBreak(1, pet, yaya -> yaya.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            pet.spendWorkMood(1);
            return true;
        } finally {
            proxy.allowed = null;
            proxy.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void checkMiningBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof MiningPlayer proxy) {
            if (!event.getPos().equals(proxy.allowed)) event.setCanceled(true);
            proxy.allowed = null;
        }
    }

    private static final class MiningPlayer extends FakePlayer {
        private BlockPos allowed;

        private MiningPlayer(ServerLevel level, GameProfile profile) {
            super(level, profile);
        }
    }

    private static List<BlockPos> offsets() {
        var offsets = new ArrayList<BlockPos>();
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            if (x * x + z * z > 144) continue;
            for (int y = 0; y < HEIGHT; y++) offsets.add(new BlockPos(x, y, z));
        }
        offsets.sort(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.ZERO)));
        return List.copyOf(offsets);
    }
}
