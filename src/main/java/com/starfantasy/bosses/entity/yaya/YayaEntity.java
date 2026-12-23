package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class YayaEntity extends TamableAnimal implements GeoEntity {
    public enum Mode {
        FOLLOW, ROAM, STAY;

        public Mode next() {
            return switch (this) {
                case FOLLOW -> ROAM;
                case ROAM -> STAY;
                case STAY -> FOLLOW;
            };
        }

        static Mode byId(int id) {
            return id == ROAM.ordinal() ? ROAM : id == STAY.ordinal() ? STAY : FOLLOW;
        }
    }

    public enum Job {
        NONE, FARM, FISH, MINE;

        static Job byId(int id) {
            return switch (id) {
                case 1 -> FARM;
                case 2 -> FISH;
                case 3 -> MINE;
                default -> NONE;
            };
        }
    }

    public enum WorkStatus {
        STRIKE, RESTING, IDLE, WORKING, STOPPED, OVERTIME;

        private static final WorkStatus[] VALUES = values();
    }

    enum WorkPhase { STOPPED, SEARCHING, WORKING }

    record WorkArea(BlockPos center, int radius) {
        boolean contains(BlockPos pos) { return center.distSqr(pos) <= radius * radius; }

        Stream<LevelChunk> loadedChunks(ServerLevel level) {
            var min = new ChunkPos(center.offset(-radius, 0, -radius));
            var max = new ChunkPos(center.offset(radius, 0, radius));
            return ChunkPos.rangeClosed(min, max)
                    .map(pos -> level.getChunkSource().getChunkNow(pos.x, pos.z))
                    .filter(Objects::nonNull);
        }
    }

    static final int WILD_LIFE = 1200, FADE = 20, DRINK = 90, EAT = 32, HUG = 96;
    private static final float MAX_MOOD = 100;
    private static final EntityDataAccessor<Boolean> BEGGING = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> CONSUME_END = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CHEST_END = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> WILD_END = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<ItemStack> MEAL = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> MOOD = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> FISH_PHASE = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> MINING = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> WORK_STATUS = SynchedEntityData.defineId(YayaEntity.class, EntityDataSerializers.BYTE);
    private static final RawAnimation IDLE = loop("idle"), WALK = loop("walk"), SAD_IDLE = loop("sad_idle"),
            SAD_WALK = loop("sad_walk"), BEG = loop("tea_beg"),
            SLEEP = loop("sleep"), SLEEP_SAD_FACE = loop("sleep_sad_face"), OPEN_CHEST = RawAnimation.begin().thenPlayAndHold("open_chest"),
            SIP = RawAnimation.begin().thenPlayAndHold("tea_drink"), BITE = RawAnimation.begin().thenPlayAndHold("eat"),
            HUG_DOLL = RawAnimation.begin().thenPlayAndHold("hug_denia_doll"),
            CAST = RawAnimation.begin().thenPlayAndHold("fish_cast"), FISH_IDLE = loop("fish_wait"),
            REEL = RawAnimation.begin().thenPlayAndHold("fish_reel"),
            CAST_LEFT = RawAnimation.begin().thenPlayAndHold("fish_cast_left"), FISH_IDLE_LEFT = loop("fish_wait_left"),
            REEL_LEFT = RawAnimation.begin().thenPlayAndHold("fish_reel_left"), MINE = loop("mine"), MINE_LEFT = loop("mine_left");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final SimpleContainer backpack = new SimpleContainer(27);
    private final SimpleContainer snack = new SimpleContainer(1);
    private final SimpleContainer miningBlocks = new SimpleContainer(YayaMenu.MINING_COUNT);
    private boolean pickupItems, pickupXp, searchChests, openDoors, allowSleep, replaceTools;
    private long collectedXp;
    private long sleepRetryAt;
    private GlobalPos roamAnchor, miningHome;
    private long animatedConsumeEnd, animatedChestEnd;
    private YayaSleepGoal sleepGoal;
    private YayaChestGoal chestGoal;
    private YayaFarmGoal farmGoal;
    private YayaFishingGoal fishingGoal;
    private YayaMiningGoal miningGoal;
    private Vec3 clientRodTip;
    private PendingChestMeal pendingChestMeal;

    private record PendingChestMeal(ItemStack stack, float recovery) {}

    public YayaEntity(EntityType<? extends YayaEntity> type, Level level) {
        super(type, level);
        defaultMiningBlocks();
    }

    public static void spawnWild(ServerLevel level, Vec3 position, float yaw) {
        YayaEntity yaya = StarFantasyBossEntityRegistry.YAYA.get().create(level);
        if (yaya == null) return;
        yaya.moveTo(position.x, position.y, position.z, yaw, 0);
        level.addFreshEntity(yaya);
    }

    private void defaultMiningBlocks() {
        miningBlocks.clearContent();
        miningBlocks.setItem(0, new ItemStack(Blocks.STONE));
        miningBlocks.setItem(1, new ItemStack(Blocks.DEEPSLATE));
        miningBlocks.setItem(2, new ItemStack(Blocks.TUFF));
    }
    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 521).add(Attributes.MOVEMENT_SPEED, .26)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.LUCK);
    }
    private static RawAnimation loop(String name) { return RawAnimation.begin().thenLoop(name); }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BEGGING, false);
        entityData.define(CONSUME_END, 0L); entityData.define(WILD_END, -1L);
        entityData.define(CHEST_END, 0L);
        entityData.define(MEAL, ItemStack.EMPTY);
        entityData.define(MODE, Mode.FOLLOW.ordinal());
        entityData.define(JOB, Job.NONE.ordinal());
        entityData.define(MOOD, 0F);
        entityData.define(FISH_PHASE, (byte)0);
        entityData.define(MINING, false);
        entityData.define(WORK_STATUS, (byte)WorkStatus.STRIKE.ordinal());
    }
    public boolean isSad() { return mood() == 0; }
    public boolean isBegging() { return entityData.get(BEGGING); }
    public boolean isHuggingDoll() { return entityData.get(MEAL).is(StarFantasyBossItemRegistry.DENIA_DOLL.get()); }
    public float hugAge(float partial) { return Mth.clamp(HUG - (entityData.get(CONSUME_END) - level().getGameTime()) + partial, 0, HUG); }
    public boolean isConsuming() { return entityData.get(CONSUME_END) > level().getGameTime() || isHuggingDoll(); }
    public boolean isDrinking() { return isConsuming() && entityData.get(MEAL).isEmpty(); }
    public boolean isOpeningChest() { return entityData.get(CHEST_END) != 0; }
    public ItemStack eatingStack() { return isConsuming() ? entityData.get(MEAL) : ItemStack.EMPTY; }
    public Mode mode() { return Mode.byId(entityData.get(MODE)); }
    public Job job() { return Job.byId(entityData.get(JOB)); }
    public WorkStatus workStatus() { return WorkStatus.VALUES[entityData.get(WORK_STATUS)]; }
    public float mood() { return entityData.get(MOOD); }
    public boolean isMining() { return entityData.get(MINING); }
    void setMining(boolean active) { entityData.set(MINING, active); }
    public byte fishingPhase() { return entityData.get(FISH_PHASE); }
    void setFishingPhase(byte phase) { entityData.set(FISH_PHASE, phase); }
    public Vec3 clientRodTip() { return clientRodTip; }
    public void setClientRodTip(Vec3 tip) { clientRodTip = tip; }
    boolean keepsFishingHook(YayaFishingHook hook) { return isAlive() && fishingGoal.keeps(hook); }
    void finishFishingHook(YayaFishingHook hook, List<ItemStack> loot) { fishingGoal.onCatch(hook, loot); }

    public int displayedMood() { return Mth.ceil(mood()); }
    public SimpleContainer backpack() { return backpack; }
    SimpleContainer snack() { return snack; }
    long collectedExperience() { return collectedXp; }

    void transferExperience(ServerPlayer player, boolean deposit) {
        long balance = YayaExperience.playerPoints(player);
        if (balance < 0) return;
        long source = deposit ? balance : collectedXp;
        long room = deposit ? Long.MAX_VALUE - collectedXp : Integer.MAX_VALUE - balance;
        long amount = Math.min(9_999L, Math.min(source, room));
        if (amount <= 0) return;
        long change = deposit ? amount : -amount;
        YayaExperience.setPlayerPoints(player, balance - change);
        collectedXp += change;
    }

    static boolean isSnack(ItemStack stack, YayaEntity pet) {
        return !stack.isEmpty() && (stack.is(StarFantasyBossItemRegistry.MILK_TEA.get())
                || stack.getFoodProperties(pet) != null);
    }

    boolean eatSnack(ServerLevel level) {
        ItemStack stack = snack.getItem(0);
        if (stack.isEmpty()) return false;
        boolean tea = stack.is(StarFantasyBossItemRegistry.MILK_TEA.get());
        FoodProperties food = tea ? null : stack.getFoodProperties(this);
        if (!tea && food == null) return false;
        beginMeal(level, snack.removeItem(0, 1), tea, mealRecovery(tea, food));
        return true;
    }

    static boolean sameWorkTool(ItemStack saved, ItemStack held) {
        if (ItemStack.matches(saved, held)) return true;
        if (!saved.isDamageableItem() || !held.isDamageableItem() || saved.getItem() != held.getItem()
                || saved.getCount() != held.getCount() || !saved.areCapsCompatible(held)) return false;
        CompoundTag savedTag = saved.getTag(), heldTag = held.getTag();
        int savedSize = savedTag == null ? 0 : savedTag.size() - (savedTag.contains("Damage") ? 1 : 0);
        int heldSize = heldTag == null ? 0 : heldTag.size() - (heldTag.contains("Damage") ? 1 : 0);
        if (savedSize != heldSize) return false;
        if (savedSize == 0) return true;
        for (String key : savedTag.getAllKeys()) {
            if (!key.equals("Damage") && !savedTag.get(key).equals(heldTag.get(key))) return false;
        }
        return true;
    }
    SimpleContainer miningBlocks() { return miningBlocks; }
    boolean canMineBlock(BlockState state) {
        return canMineState(state) && (state.is(Tags.Blocks.ORES) || hasMiningBlock(miningBlocks, state.getBlock()));
    }
    static boolean canMineState(BlockState state) {
        return !state.isAir() && !state.hasBlockEntity();
    }
    static boolean hasMiningBlock(Container whitelist, Block block) {
        for (int i = 0; i < whitelist.getContainerSize(); i++) {
            if (whitelist.getItem(i).getItem() instanceof BlockItem item && item.getBlock() == block) return true;
        }
        return false;
    }
    int menuFlags() {
        return (pickupItems ? YayaMenu.ITEMS_FLAG : 0) | (pickupXp ? YayaMenu.XP_FLAG : 0)
                | (searchChests ? YayaMenu.CHESTS_FLAG : 0) | (openDoors ? YayaMenu.DOORS_FLAG : 0)
                | (allowSleep ? YayaMenu.SLEEP_FLAG : 0) | (replaceTools ? YayaMenu.REPLACE_TOOLS_FLAG : 0);
    }
    void setJob(Job job) {
        if (job == job() && job != Job.MINE) return;
        if (job == Job.MINE && mode() != Mode.FOLLOW) {
            localActivityCenter();
            miningHome = roamAnchor;
        } else {
            miningHome = null;
        }
        entityData.set(JOB, job.ordinal());
        if (farmGoal != null) farmGoal.resetSearch();
        if (fishingGoal != null) fishingGoal.reset();
        if (miningGoal != null) miningGoal.reset();
        if (chestGoal != null) {
            chestGoal.clearCatchMealRequest();
            if (job == Job.FISH && isSad()) chestGoal.retryMealSearch();
        }
    }
    void togglePickupItems() { pickupItems = !pickupItems; }
    void togglePickupXp() { pickupXp = !pickupXp; }
    void toggleSearchChests() {
        searchChests = !searchChests;
        if (!searchChests && snack.isEmpty()) chestGoal.clearCatchMealRequest();
    }
    void toggleOpenDoors() {
        openDoors = !openDoors;
        updateDoorNavigation();
        getNavigation().stop();
    }
    void toggleSleep() { allowSleep = !allowSleep; }
    void toggleReplaceTools() { replaceTools = !replaceTools; }
    private boolean hasOwner() { return isTame() && getOwnerUUID() != null; }
    private void updateDoorNavigation() { ((YayaNavigation)getNavigation()).setCanOpenDoors(openDoors && hasOwner()); }
    boolean canDoAutonomousTask() {
        return hasOwner() && !isSleeping() && !isConsuming() && !isBeingManaged()
                && !isOrderedToSit() && !isPassenger() && !isLeashed() && !isInWater();
    }
    boolean canSearchChests() {
        return searchChests && canLookForMeal();
    }
    boolean canLookForMeal() {
        return canDoAutonomousTask() && switch (job()) {
            case NONE, FARM, MINE -> true;
            case FISH -> fishingPhase() == 0 && (isSad() || canWorkNow());
        };
    }
    boolean canMine() {
        return job() == Job.MINE && !isSad() && canWorkNow() && canDoAutonomousTask()
                && hasFreeBackpackSlot();
    }
    boolean hasUsableWorkTool(ToolAction action) {
        var held = getMainHandItem();
        return held.canPerformAction(action) && (!replaceTools || compareToTenPercent(held) >= 0);
    }
    boolean prepareWorkTool(ToolAction action) {
        var held = getMainHandItem();
        if (!held.canPerformAction(action)) return false;
        if (!replaceTools || compareToTenPercent(held) >= 0) return true;
        int slot = findSpareToolSlot(action);
        if (slot < 0) return false;
        setItemInHand(InteractionHand.MAIN_HAND, backpack.getItem(slot));
        backpack.setItem(slot, held);
        return true;
    }
    boolean canPrepareWorkTool(ToolAction action) {
        return hasUsableWorkTool(action)
                || (getMainHandItem().canPerformAction(action) && findSpareToolSlot(action) >= 0);
    }
    private int findSpareToolSlot(ToolAction action) {
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            ItemStack spare = backpack.getItem(slot);
            if (spare.canPerformAction(action) && compareToTenPercent(spare) > 0) return slot;
        }
        return -1;
    }
    private static int compareToTenPercent(ItemStack stack) {
        return stack.isDamageableItem()
                ? Long.compare((stack.getMaxDamage() - (long)stack.getDamageValue()) * 10, stack.getMaxDamage())
                : 1;
    }
    boolean canFarm() { return job() == Job.FARM && !isSad() && canWorkNow() && canDoAutonomousTask(); }
    boolean needsFarmStorage(ServerLevel level) { return canFarm() && farmGoal.needsStorage(level); }
    boolean canFish() {
        return job() == Job.FISH && (!isSad() || fishingPhase() == YayaFishingGoal.REELING)
                && canWorkNow() && canDoAutonomousTask();
    }
    boolean hasCatchMealRequest() { return chestGoal.hasCatchMealRequest(); }
    boolean hasFreeBackpackSlot() {
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            if (backpack.getItem(slot).isEmpty()) return true;
        }
        return false;
    }
    boolean canWorkNow() { return !allowSleep || !isRestTime(); }
    void onChestStorageChanged() { farmGoal.retryHarvest(); }
    boolean canSeekBed() { return allowSleep && isRestTime() && level().getGameTime() >= sleepRetryAt && canDoAutonomousTask(); }
    boolean isRestTime() { return Math.floorMod(level().getDayTime(), 24000L) >= 16000L; }
    private WorkStatus currentWorkStatus() {
        if (isSad()) return WorkStatus.STRIKE;
        boolean night = isRestTime();
        if (allowSleep && night) return WorkStatus.RESTING;
        Job job = job();
        if (job == Job.NONE) return WorkStatus.IDLE;
        if (isNoAi() || !canDoAutonomousTask() || isBegging() || chestGoal.isSeeking()) return WorkStatus.STOPPED;
        WorkPhase phase = switch (job) {
            case FARM -> farmGoal.workPhase();
            case FISH -> fishingGoal.workPhase();
            case MINE -> miningGoal.workPhase();
            case NONE -> WorkPhase.STOPPED;
        };
        if (phase == WorkPhase.STOPPED) return WorkStatus.STOPPED;
        return night ? WorkStatus.OVERTIME : WorkStatus.WORKING;
    }
    void setMood(float value) {
        float newMood = Mth.clamp(value, 0, MAX_MOOD);
        if (newMood == 0 && !isSad() && job() == Job.FISH && chestGoal != null) chestGoal.retryMealSearch();
        entityData.set(MOOD, newMood);
    }
    void spendWorkMood(int normalCost) { setMood(mood() - normalCost * (isRestTime() ? 2 : 1)); }
    void finishFishingCatch() {
        spendWorkMood(2);
        float chance = mealSearchChance(mood());
        if ((searchChests || !snack.isEmpty()) && chance > 0 && getRandom().nextFloat() < chance)
            chestGoal.requestMealAfterCatch();
    }
    static float mealSearchChance(float mood) { return Mth.clamp((50F - mood) / 50F, 0F, 1F); }

    void beginOpeningChest(BlockPos chest, long end) {
        float yaw = (float)(Mth.atan2(getX() - chest.getX() - .5, chest.getZ() + .5 - getZ()) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        entityData.set(CHEST_END, end);
        entityData.set(BEGGING, false);
        stopMovement();
    }
    void finishOpeningChest() { entityData.set(CHEST_END, 0L); }
    boolean openingChestAt(BlockPos pos) { return chestGoal.openingAt(pos); }
    boolean hasPendingChestMeal() { return pendingChestMeal != null; }

    void queueChestMeal(ItemStack taken, boolean tea, FoodProperties food, BlockPos chest) {
        pendingChestMeal = new PendingChestMeal(taken, mealRecovery(tea, food));
        StarFantasyBossNetwork.showYayaChestPickup(this, chest, taken);
    }

    void eatChestMeal(ServerLevel world) {
        if (pendingChestMeal == null) return;
        PendingChestMeal pending = pendingChestMeal;
        pendingChestMeal = null;
        beginMeal(world, pending.stack, pending.stack.is(StarFantasyBossItemRegistry.MILK_TEA.get()), pending.recovery);
    }

    void dropChestMeal(ServerLevel world, Vec3 position) {
        if (pendingChestMeal == null) return;
        Vec3 velocity = position().subtract(position).multiply(1, 0, 1).normalize().scale(.1);
        ItemEntity item = new ItemEntity(world, position.x, position.y, position.z, pendingChestMeal.stack.copy(),
                velocity.x, 0, velocity.z);
        item.setDefaultPickUpDelay();
        if (world.addFreshEntity(item)) pendingChestMeal = null;
    }
    boolean canReachFromHere(BlockPos target, BlockPos otherHalf) {
        var hit = level().clip(new ClipContext(getEyePosition(), Vec3.atCenterOf(target),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target)
                || hit.getBlockPos().equals(otherHalf);
    }
    boolean canManage(Player player) {
        return isTame() && isAlive() && !player.isSpectator() && player.level() == level()
                && player.getUUID().equals(getOwnerUUID()) && distanceToSqr(player) <= 64;
    }
    boolean isBeingManaged() {
        return isTame() && getOwner() instanceof ServerPlayer owner
                && owner.containerMenu instanceof YayaMenu menu && menu.pet() == this && menu.stillValid(owner);
    }
    void stopMovement() {
        getNavigation().stop();
        setXxa(0);
        setZza(0);
        setJumping(false);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }
    boolean setMode(Mode mode) {
        boolean pausedMining = mode != mode() && job() == Job.MINE;
        if (pausedMining) setJob(Job.NONE);
        entityData.set(MODE, mode.ordinal());
        roamAnchor = mode == Mode.FOLLOW ? null : GlobalPos.of(level().dimension(), blockPosition());
        miningHome = null;
        if (miningGoal != null) miningGoal.reset();
        if (farmGoal != null) farmGoal.resetSearch();
        if (fishingGoal != null) fishingGoal.reset();
        getNavigation().stop();
        return pausedMining;
    }
    BlockPos localActivityCenter() {
        if (roamAnchor == null || !roamAnchor.dimension().equals(level().dimension()))
            roamAnchor = GlobalPos.of(level().dimension(), blockPosition());
        return roamAnchor.pos();
    }
    WorkArea workArea() {
        if (mode() != Mode.FOLLOW) return new WorkArea(localActivityCenter(), 12);
        var owner = getOwner();
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == level()
                ? new WorkArea(owner.blockPosition(), 8) : null;
    }
    WorkArea miningWorkArea() {
        if (mode() == Mode.FOLLOW) {
            var owner = getOwner();
            return owner != null && YayaMiningGoal.isPick(owner.getMainHandItem()) ? workArea() : null;
        }
        return isCurrentMiningHome(miningHome) ? new WorkArea(miningHome.pos(), 12) : null;
    }
    private boolean isCurrentMiningHome(GlobalPos home) {
        return home != null && home.equals(roamAnchor) && home.dimension().equals(level().dimension());
    }
    void moveForFollow(Vec3 landing) {
        moveTo(landing.x, landing.y, landing.z, getYRot(), getXRot());
        stopMovement();
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }
    YayaEntity recallTo(ServerLevel target, Vec3 landing) {
        if (isSleeping()) wake(false);
        chestGoal.stop();
        fishingGoal.reset();
        if (miningGoal != null) miningGoal.reset();
        if (level() == target) {
            unRide();
            dropLeash(true, true);
            moveForFollow(landing);
            return this;
        }
        if (!ForgeHooks.onTravelToDimension(this, target.dimension())
                || !(getType().create(target) instanceof YayaEntity arriving)) return null;
        CompoundTag data = saveWithoutId(new CompoundTag());
        data.remove("Leash");
        arriving.load(data);
        arriving.moveForFollow(landing);
        if (!target.addWithUUID(arriving)) return null;
        unRide();
        dropLeash(true, true);
        removeAfterChangingDimensions();
        return arriving;
    }

    @Override public void onRemovedFromWorld() {
        if (!level().isClientSide) {
            if (chestGoal != null) chestGoal.clearAttempt();
            if (fishingGoal != null) fishingGoal.reset();
            if (miningGoal != null) miningGoal.reset();
        }
        super.onRemovedFromWorld();
    }
    public float opacity(float partial) {
        long end = entityData.get(WILD_END);
        return isTame() || isHuggingDoll() || end < 0 ? 1 : net.minecraft.util.Mth.clamp((end - level().getGameTime() - partial) / FADE, 0, 1);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            public boolean canUse() { return isConsuming() || isSleeping() || isBeingManaged(); }
            public void start() { stopMovement(); }
        });
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, sleepGoal = new YayaSleepGoal(this));
        goalSelector.addGoal(3, chestGoal = new YayaChestGoal(this));
        var gifts = Ingredient.of(StarFantasyBossItemRegistry.MILK_TEA.get(), StarFantasyBossItemRegistry.DENIA_DOLL.get());
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, gifts, false) {
            private final TargetingConditions holders = TargetingConditions.forNonCombat().range(10)
                    .ignoreLineOfSight().selector(holder ->
                            gifts.test(holder.getMainHandItem()) || gifts.test(holder.getOffhandItem()));

            @Override public boolean canUse() {
                if (isConsuming() || isSleeping() || isBeingManaged() || (isTame() && mode() == Mode.STAY)) return false;
                player = level().getNearestPlayer(holders, YayaEntity.this);
                return player != null;
            }
            @Override public void start() { super.start(); entityData.set(BEGGING, true); }
            @Override public void stop() { super.stop(); entityData.set(BEGGING, false); }
        });
        goalSelector.addGoal(5, farmGoal = new YayaFarmGoal(this));
        goalSelector.addGoal(5, fishingGoal = new YayaFishingGoal(this));
        goalSelector.addGoal(5, miningGoal = new YayaMiningGoal(this));
        goalSelector.addGoal(6, new YayaFollowGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, .85) {
            @Override public boolean canUse() {
                return (!isTame() || (mode() == Mode.ROAM && !isBeingManaged())) && super.canUse();
            }

            @Override public boolean canContinueToUse() {
                return (!isTame() || (mode() == Mode.ROAM && !isBeingManaged())) && super.canContinueToUse();
            }

            @Override protected Vec3 getPosition() {
                if (!isTame()) return super.getPosition();
                Vec3 center = Vec3.atBottomCenterOf(localActivityCenter());
                double distance = position().subtract(center).horizontalDistanceSqr();
                Vec3 target = distance > 144
                        ? DefaultRandomPos.getPosTowards(YayaEntity.this, 10, 5, center, Math.PI / 2)
                        : super.getPosition();
                return target != null && target.subtract(center).horizontalDistanceSqr() <= 144 ? target : null;
            }
        });
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }
    @Override protected PathNavigation createNavigation(Level level) { return new YayaNavigation(this, level); }
    @Override public boolean onClimbable() { return false; }
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isSleeping()) return InteractionResult.PASS;
        ItemStack offered = player.getItemInHand(hand);
        var milkTea = StarFantasyBossItemRegistry.MILK_TEA.get();
        boolean tea = offered.is(milkTea);
        boolean doll = offered.is(StarFantasyBossItemRegistry.DENIA_DOLL.get());
        FoodProperties food = null;
        if (!tea && !offered.isEmpty() && hasOwner()) {
            food = offered.getFoodProperties(this);
        }
        if (!tea && !doll && food == null) {
            if (hand != InteractionHand.MAIN_HAND || !canManage(player)) return super.mobInteract(player, hand);
            ItemStack offhand = player.getOffhandItem();
            if (offhand.is(milkTea) || offhand.is(StarFantasyBossItemRegistry.DENIA_DOLL.get())
                    || (!offhand.isEmpty() && offhand.getFoodProperties(this) != null))
                return InteractionResult.PASS;
            if (isConsuming()) return InteractionResult.sidedSuccess(level().isClientSide);
            if (player instanceof ServerPlayer owner) {
                NetworkHooks.openScreen(owner, new SimpleMenuProvider((id, inventory, ignored) ->
                        new YayaMenu(id, inventory, this), getDisplayName()), data -> data.writeVarInt(getId()));
                if (isBeingManaged()) {
                    entityData.set(BEGGING, false);
                    stopMovement();
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (level() instanceof ServerLevel world && !isConsuming() && !isOpeningChest() && !isBeingManaged() && !player.isSpectator()) {
            if (doll) {
                var gift = offered.split(1);
                setMood(MAX_MOOD);
                beginHeldAction(world, gift, HUG);
                if (!isTame() && entityData.get(WILD_END) >= 0)
                    entityData.set(WILD_END, Math.max(entityData.get(WILD_END), world.getGameTime() + HUG + FADE));
                return InteractionResult.CONSUME;
            }
            beginMeal(world, offered.split(1), tea, mealRecovery(tea, food));
            if (tea && !isTame() && YayaHomes.get(world.getServer()).claim(player.getUUID(), this)) {
                tame(player);
                pickupItems = true;
                pickupXp = true;
                searchChests = true;
                openDoors = true;
                allowSleep = true;
                replaceTools = true;
                updateDoorNavigation();
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private static float mealRecovery(boolean tea, FoodProperties food) {
        return tea ? MAX_MOOD : food.getNutrition() * (1 + 2 * food.getSaturationModifier());
    }

    private void beginMeal(ServerLevel world, ItemStack meal, boolean tea, float recovery) {
        setMood(mood() + recovery);
        beginHeldAction(world, tea ? ItemStack.EMPTY : meal, tea ? DRINK : EAT);
    }

    private void beginHeldAction(ServerLevel world, ItemStack held, int ticks) {
        entityData.set(MEAL, held);
        entityData.set(BEGGING, false);
        entityData.set(CONSUME_END, world.getGameTime() + ticks);
        stopMovement();
        world.broadcastEntityEvent(this, (byte)7);
    }

    @Override public void startSleeping(BlockPos bed) {
        super.startSleeping(bed);
        entityData.set(BEGGING, false);
        stopMovement();
    }

    @Override public void stopSleeping() { wake(true); }

    private void wake(boolean startled) {
        boolean wasSleeping = isSleeping();
        super.stopSleeping();
        if (wasSleeping && level() instanceof ServerLevel world) {
            stopMovement();
            if (startled) {
                sleepRetryAt = world.getGameTime() + 100;
                setMood(mood() - 5);
            }
        }
    }
    @Override public void tick() {
        if (!level().isClientSide && !isTame()) {
            long now = level().getGameTime();
            if (entityData.get(WILD_END) < 0) entityData.set(WILD_END, now + WILD_LIFE - 1);
            else if (now >= entityData.get(WILD_END) && !isHuggingDoll()) { discard(); return; }
        }
        if (level() instanceof ServerLevel world) {
            if (pendingChestMeal != null && !isOpeningChest()) dropChestMeal(world, position().add(0, .45, 0));
            if (isSleeping()) {
                if (getSleepingPos().filter(pos -> YayaSleepGoal.isBed(world, pos)).isEmpty()) stopSleeping();
                else if (!allowSleep) wake(false);
                else if (!isRestTime()) {
                    wake(false);
                    setMood(mood() + 50);
                    world.broadcastEntityEvent(this, (byte)7);
                }
            }
            long end = entityData.get(CONSUME_END);
            long remaining = end - world.getGameTime();
            if (remaining > 0) {
                if (!isHuggingDoll()) playConsumptionSound((int)remaining);
            } else if (end != 0 && (!isHuggingDoll() || dropDreamMaker(world))) {
                entityData.set(CONSUME_END, 0L);
                entityData.set(MEAL, ItemStack.EMPTY);
            }
        }
        if (level().isClientSide && isMining()) {
            Vec3 tracked = getPositionCodec().decode(0, 0, 0);
            if (lerpX != tracked.x || lerpY != tracked.y || lerpZ != tracked.z) {
                lerpX = tracked.x;
                lerpY = tracked.y;
                lerpZ = tracked.z;
                lerpSteps = 3;
            }
        }
        super.tick();
        if (level().isClientSide && isMining()) setYBodyRot(getYRot());
        if (!level().isClientSide && hasOwner()) entityData.set(WORK_STATUS, (byte)currentWorkStatus().ordinal());
        if (!level().isClientSide && hasOwner() && (pickupItems || pickupXp) && !isSleeping() && !isBeingManaged()) {
            long gained = YayaPickup.collect(this, pickupItems, pickupXp);
            collectedXp += Math.min(gained, Long.MAX_VALUE - collectedXp);
        }
    }

    private boolean dropDreamMaker(ServerLevel world) {
        Vec3 forward = Vec3.directionFromRotation(0, yBodyRot);
        var reward = new ItemEntity(world, getX(), getY() + .4, getZ(),
                new ItemStack(StarFantasyBossItemRegistry.DREAM_MAKER.get()), forward.x * .12, .16, forward.z * .12);
        reward.getPersistentData().putBoolean(YayaPickup.DOLL_REWARD, true);
        reward.setDefaultPickUpDelay();
        return world.addFreshEntity(reward);
    }

    private void playConsumptionSound(int remaining) {
        if (entityData.get(MEAL).isEmpty()) {
            int age = DRINK - remaining;
            if (age == 34 || age == 53)
                playSound(SoundEvents.GENERIC_DRINK, .5F, .9F + random.nextFloat() * .1F);
        } else {
            int age = EAT - remaining;
            if (age == 11 || age == 16 || age == 22)
                playSound(SoundEvents.GENERIC_EAT, .5F, .9F + random.nextFloat() * .2F);
        }
    }

    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public void travel(Vec3 movement) {
        if (isConsuming() || isSleeping() || isOpeningChest() || (!level().isClientSide && isTame()
                && (isBeingManaged() || (mode() == Mode.STAY && !sleepGoal.isSeeking() && !chestGoal.isSeeking()
                        && !farmGoal.isWorking() && !fishingGoal.isWorking() && !miningGoal.isWorking())))) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.travel(Vec3.ZERO);
        } else super.travel(movement);
    }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public void die(DamageSource source) { setHealth(getMaxHealth()); deathTime = 0; }
    @Override public void kill() { setHealth(getMaxHealth()); }
    @Override public void setHealth(float amount) { super.setHealth(getMaxHealth()); }
    @Override public boolean shouldBeSaved() { return (isTame() || isHuggingDoll()) && super.shouldBeSaved(); }
    @Override public boolean saveAsPassenger(CompoundTag tag) { return (isTame() || isHuggingDoll()) && super.saveAsPassenger(tag); }
    @Override public boolean isFood(ItemStack stack) { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel world, AgeableMob mate) { return null; }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        long remaining = entityData.get(CONSUME_END) - level().getGameTime();
        if (isHuggingDoll()) {
            tag.putInt("HugTicks", (int)Math.max(1, remaining));
            tag.put("DollGift", entityData.get(MEAL).save(new CompoundTag()));
        } else if (remaining > 0) {
            tag.putBoolean("ConsumeMoodApplied", true);
            ItemStack meal = entityData.get(MEAL);
            if (meal.isEmpty()) {
                tag.putInt("DrinkTicks", (int)remaining);
            } else {
                tag.putInt("EatTicks", (int)remaining);
                tag.put("EatingItem", meal.save(new CompoundTag()));
            }
        }
        if (!isTame()) tag.putLong("WildEnd", entityData.get(WILD_END));
        if (pendingChestMeal != null) {
            tag.put("PendingChestMeal", pendingChestMeal.stack.save(new CompoundTag()));
            tag.putFloat("PendingChestMood", pendingChestMeal.recovery);
        }
        tag.putInt("CompanionMode", mode().ordinal());
        tag.putInt("CompanionJob", job().ordinal());
        tag.putFloat("Mood", mood());
        tag.putBoolean("PickupItems", pickupItems);
        tag.putBoolean("PickupExperience", pickupXp);
        tag.putLong("CollectedExperience", collectedXp);
        if (!snack.isEmpty()) tag.put("Snack", snack.getItem(0).save(new CompoundTag()));
        tag.putBoolean("SearchFoodChests", searchChests);
        tag.putBoolean("OpenDoors", openDoors);
        tag.putBoolean("AllowSleep", allowSleep);
        tag.putBoolean("ReplaceTools", replaceTools);
        if (sleepRetryAt > level().getGameTime()) tag.putLong("SleepRetryAt", sleepRetryAt);
        if (roamAnchor != null) tag.put("RoamAnchor", writePosition(roamAnchor));
        if (miningHome != null) tag.put("MiningHome", writePosition(miningHome));
        CompoundTag allowed = new CompoundTag();
        for (int i = 0; i < miningBlocks.getContainerSize(); i++) {
            if (miningBlocks.getItem(i).getItem() instanceof BlockItem item) {
                var id = ForgeRegistries.BLOCKS.getKey(item.getBlock());
                if (id != null) allowed.putString(Integer.toString(i), id.toString());
            }
        }
        tag.put("MiningBlocks", allowed);
        ListTag items = new ListTag();
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            ItemStack stack = backpack.getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = stack.save(new CompoundTag());
                entry.putByte("Slot", (byte)slot);
                items.add(entry);
            }
        }
        tag.put("Backpack", items);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int drinkTicks = Mth.clamp(tag.getInt("DrinkTicks"), 0, DRINK);
        int eatTicks = Mth.clamp(tag.getInt("EatTicks"), 0, EAT);
        ItemStack meal = drinkTicks == 0 && eatTicks > 0 ? ItemStack.of(tag.getCompound("EatingItem")) : ItemStack.EMPTY;
        int remaining = meal.isEmpty() ? drinkTicks : eatTicks;
        ItemStack gift = ItemStack.of(tag.getCompound("DollGift"));
        if (tag.getInt("HugTicks") > 0 && gift.is(StarFantasyBossItemRegistry.DENIA_DOLL.get())) {
            meal = gift;
            remaining = Mth.clamp(tag.getInt("HugTicks"), 1, HUG);
        }
        entityData.set(MEAL, meal);
        entityData.set(CONSUME_END, remaining == 0 ? 0L : level().getGameTime() + remaining);
        ItemStack pending = ItemStack.of(tag.getCompound("PendingChestMeal"));
        pendingChestMeal = pending.isEmpty() ? null : new PendingChestMeal(pending, tag.getFloat("PendingChestMood"));
        if (tag.contains("WildEnd")) entityData.set(WILD_END, tag.getLong("WildEnd"));
        entityData.set(MODE, Mode.byId(tag.getInt("CompanionMode")).ordinal());
        roamAnchor = readPosition(tag.getCompound("RoamAnchor"));
        GlobalPos savedMiningHome = readPosition(tag.getCompound("MiningHome"));
        Job savedJob = Job.byId(tag.getInt("CompanionJob"));
        if (savedJob == Job.MINE && (!tag.contains("MiningBlocks", Tag.TAG_COMPOUND)
                || (mode() != Mode.FOLLOW && !isCurrentMiningHome(savedMiningHome)))) {
            savedJob = Job.NONE;
        }
        setJob(savedJob);
        float savedMood = tag.contains("Mood", Tag.TAG_ANY_NUMERIC) ? tag.getFloat("Mood") : (isTame() ? MAX_MOOD : 0F);
        if (remaining > 0 && !isHuggingDoll() && !tag.getBoolean("ConsumeMoodApplied")) {
            savedMood += meal.isEmpty() ? MAX_MOOD : tag.getFloat("MealMood");
        }
        setMood(savedMood);
        pickupItems = tag.getBoolean("PickupItems");
        pickupXp = tag.getBoolean("PickupExperience");
        collectedXp = Math.max(0L, tag.getLong("CollectedExperience"));
        snack.setItem(0, ItemStack.of(tag.getCompound("Snack")));
        searchChests = tag.getBoolean("SearchFoodChests");
        openDoors = tag.getBoolean("OpenDoors");
        allowSleep = tag.getBoolean("AllowSleep");
        replaceTools = tag.getBoolean("ReplaceTools");
        sleepRetryAt = tag.getLong("SleepRetryAt");
        updateDoorNavigation();
        miningHome = savedJob == Job.MINE ? savedMiningHome : null;
        if (tag.contains("MiningBlocks", Tag.TAG_COMPOUND)) {
            miningBlocks.clearContent();
            CompoundTag allowed = tag.getCompound("MiningBlocks");
            for (int i = 0; i < miningBlocks.getContainerSize(); i++) {
                var id = ResourceLocation.tryParse(allowed.getString(Integer.toString(i)));
                var block = id == null ? null : ForgeRegistries.BLOCKS.getValue(id);
                if (block != null && block.asItem() instanceof BlockItem && canMineState(block.defaultBlockState())
                        && !hasMiningBlock(miningBlocks, block))
                    miningBlocks.setItem(i, new ItemStack(block));
            }
        } else {
            defaultMiningBlocks();
        }
        backpack.clearContent();
        ListTag items = tag.getList("Backpack", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            int slot = entry.getByte("Slot");
            if (slot >= 0 && slot < backpack.getContainerSize()) backpack.setItem(slot, ItemStack.of(entry));
        }
    }
    private static CompoundTag writePosition(GlobalPos position) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", position.dimension().location().toString());
        tag.putLong("Pos", position.pos().asLong());
        return tag;
    }
    private static GlobalPos readPosition(CompoundTag tag) {
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
        return dimension != null && tag.contains("Pos", Tag.TAG_LONG)
                ? GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("Pos"))) : null;
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, state -> {
            if (isConsuming()) {
                long end = entityData.get(CONSUME_END);
                if (animatedConsumeEnd != end) {
                    state.getController().forceAnimationReset();
                    animatedConsumeEnd = end;
                }
                if (isHuggingDoll()) return state.setAndContinue(HUG_DOLL);
                return state.setAndContinue(isDrinking() ? SIP : BITE);
            }
            if (isSleeping()) return state.setAndContinue(SLEEP);
            if (isOpeningChest()) {
                long end = entityData.get(CHEST_END);
                if (animatedChestEnd != end) {
                    state.getController().forceAnimationReset();
                    animatedChestEnd = end;
                }
                return state.setAndContinue(OPEN_CHEST);
            }
            switch (fishingPhase()) {
                case YayaFishingGoal.CASTING: return state.setAndContinue(getMainArm() == HumanoidArm.LEFT ? CAST_LEFT : CAST);
                case YayaFishingGoal.WAITING: return state.setAndContinue(getMainArm() == HumanoidArm.LEFT ? FISH_IDLE_LEFT : FISH_IDLE);
                case YayaFishingGoal.REELING: return state.setAndContinue(getMainArm() == HumanoidArm.LEFT ? REEL_LEFT : REEL);
                default: break;
            }
            if (isMining()) return state.setAndContinue(getMainArm() == HumanoidArm.LEFT ? MINE_LEFT : MINE);
            if (isBegging()) return state.setAndContinue(BEG);
            return state.setAndContinue(state.isMoving() ? (isSad() ? SAD_WALK : WALK) : (isSad() ? SAD_IDLE : IDLE));
        }) {
            @Override protected double adjustTick(double seekTime) {
                double elapsed = super.adjustTick(seekTime);
                if (getAnimationState() == State.RUNNING && getCurrentRawAnimation() == HUG_DOLL && isHuggingDoll())
                    return hugAge((float)(seekTime - Math.floor(seekTime)));
                return elapsed;
            }
        });
        controllers.add(new AnimationController<>(this, "resting_expression", 0,
                state -> (isSleeping() || fishingPhase() != 0) && isSad()
                        ? state.setAndContinue(SLEEP_SAD_FACE) : PlayState.STOP));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
