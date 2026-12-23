package com.starfantasy.bosses.entity.yaya;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public final class YayaMenu extends AbstractContainerMenu {
    static final String MINING_PAUSED = "gui.starfantasy_bosses.yaya.mining_paused";
    public static final int WIDTH = 176, HEIGHT = 238;
    public static final int BAG_Y = 96, PLAYER_Y = 161, HOTBAR_Y = 217;
    public static final int MINING_COUNT = 9, MINING_Y = 118;
    public static final int HAND_X = 152, MAIN_Y = 36, OFF_Y = 64;
    public static final int SNACK_X = 65, SNACK_Y = 54;
    public static final int CYCLE_MODE = 0, PICKUP_ITEMS = 1, PICKUP_XP = 2, SEARCH_CHESTS = 3, FIRST_JOB = 4;
    public static final int BAG_TAB = 8, WORK_TAB = 9, OPEN_DOORS = 10, SLEEP = 11, REPLACE_TOOLS = 12, TAKE_XP = 13;
    public static final int STORE_XP = 14;
    static final int ITEMS_FLAG = 1, XP_FLAG = 2, CHESTS_FLAG = 4, DOORS_FLAG = 8, SLEEP_FLAG = 16;
    static final int REPLACE_TOOLS_FLAG = 32;
    private static final int HAND_COUNT = 2, BAG_COUNT = 27, PET_SLOTS = HAND_COUNT + BAG_COUNT;

    private final Player player;
    private final YayaEntity serverPet;
    private final int petId, snackSlot, miningStart;
    private int displayedMood, mode, job, options;
    private long syncedExperience;
    private boolean workTab;

    public YayaMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, null, data.readVarInt());
    }

    public YayaMenu(int id, Inventory inventory, YayaEntity pet) {
        this(id, inventory, pet, pet.getId());
    }

    private YayaMenu(int id, Inventory inventory, YayaEntity pet, int entityId) {
        super(YayaMenuType.MENU.get(), id);
        player = inventory.player;
        serverPet = pet;
        petId = entityId;

        Container hands = pet == null ? new SimpleContainer(HAND_COUNT) : new Hands(pet);
        Container bag = pet == null ? new SimpleContainer(BAG_COUNT) : pet.backpack();
        addPetSlot(hands, 0, HAND_X, MAIN_Y);
        addPetSlot(hands, 1, HAND_X, OFF_Y);
        for (int index = 0; index < BAG_COUNT; index++)
            addPetSlot(bag, index, 8 + index % 9 * 18, BAG_Y + index / 9 * 18);
        for (int index = 0; index < 27; index++)
            addSlot(new Slot(inventory, 9 + index, 8 + index % 9 * 18, PLAYER_Y + index / 9 * 18));
        for (int index = 0; index < 9; index++)
            addSlot(new Slot(inventory, index, 8 + index * 18, HOTBAR_Y));

        snackSlot = slots.size();
        var snack = pet == null ? new SimpleContainer(1) : pet.snack();
        addSlot(new Slot(snack, 0, SNACK_X, SNACK_Y) {
            @Override public boolean isActive() { return !workTab; }
            @Override public boolean mayPickup(Player player) { return !workTab; }
            @Override public boolean mayPlace(ItemStack stack) {
                return !workTab && YayaEntity.isSnack(stack, pet());
            }
        });

        miningStart = slots.size();
        var mining = pet == null ? new SimpleContainer(MINING_COUNT) : pet.miningBlocks();
        for (int index = 0; index < MINING_COUNT; index++)
            addSlot(new MiningSlot(mining, index, 8 + index * 18, MINING_Y));

        sync(() -> pet == null ? displayedMood : pet.displayedMood(), value -> displayedMood = value);
        sync(() -> pet == null ? mode : pet.mode().ordinal(), value -> mode = value);
        sync(() -> pet == null ? job : pet.job().ordinal(), value -> job = value);
        sync(() -> pet == null ? options : pet.menuFlags(), value -> options = value);
        for (int offset = 0; offset < Long.SIZE; offset += Short.SIZE) {
            int shift = offset;
            long mask = 0xFFFFL << shift;
            sync(() -> (short)(experiencePoints() >>> shift),
                    value -> syncedExperience = (syncedExperience & ~mask) | ((value & 0xFFFFL) << shift));
        }
    }

    private void addPetSlot(Container inventory, int index, int x, int y) {
        addSlot(new Slot(inventory, index, x, y) {
            @Override public boolean isActive() { return !workTab; }
            @Override public boolean mayPlace(ItemStack stack) { return !workTab; }
            @Override public boolean mayPickup(Player player) { return !workTab; }
        });
    }

    private void sync(IntSupplier read, IntConsumer write) {
        addDataSlot(new DataSlot() {
            @Override public int get() { return read.getAsInt(); }
            @Override public void set(int value) { write.accept(value); }
        });
    }

    public YayaEntity pet() {
        return serverPet != null ? serverPet
                : player.level().getEntity(petId) instanceof YayaEntity pet ? pet : null;
    }
    public int displayedMood() { return displayedMood; }
    public long experiencePoints() { return serverPet == null ? syncedExperience : serverPet.collectedExperience(); }
    public YayaExperience experience() { return YayaExperience.fromPoints(experiencePoints()); }
    public boolean canStoreExperience() { return YayaExperience.playerPoints(player) > 0; }
    public YayaEntity.Mode mode() { return YayaEntity.Mode.byId(mode); }
    public YayaEntity.Job job() { return serverPet == null ? YayaEntity.Job.byId(job) : serverPet.job(); }
    public boolean pickupItems() { return (options & ITEMS_FLAG) != 0; }
    public boolean pickupXp() { return (options & XP_FLAG) != 0; }
    public boolean searchChests() { return (options & CHESTS_FLAG) != 0; }
    public boolean openDoors() { return (options & DOORS_FLAG) != 0; }
    public boolean sleep() { return (options & SLEEP_FLAG) != 0; }
    public boolean replaceTools() { return (options & REPLACE_TOOLS_FLAG) != 0; }
    public boolean workTab() { return workTab; }
    public void showWork(boolean active) { workTab = active; }

    @Override public boolean stillValid(Player player) {
        return serverPet == null || serverPet.canManage(player);
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (serverPet == null || !serverPet.canManage(player)) return false;
        switch (action) {
            case CYCLE_MODE -> {
                if (serverPet.setMode(serverPet.mode().next())) {
                    player.displayClientMessage(Component.translatable(MINING_PAUSED), true);
                }
            }
            case PICKUP_ITEMS -> serverPet.togglePickupItems();
            case PICKUP_XP -> serverPet.togglePickupXp();
            case SEARCH_CHESTS -> serverPet.toggleSearchChests();
            case OPEN_DOORS -> serverPet.toggleOpenDoors();
            case SLEEP -> serverPet.toggleSleep();
            case REPLACE_TOOLS -> serverPet.toggleReplaceTools();
            case TAKE_XP, STORE_XP -> {
                if (workTab || !(player instanceof ServerPlayer owner)) return false;
                serverPet.transferExperience(owner, action == STORE_XP);
            }
            case BAG_TAB, WORK_TAB -> showWork(action == WORK_TAB);
            default -> {
                if (action < FIRST_JOB || action >= FIRST_JOB + YayaEntity.Job.values().length) return false;
                serverPet.setJob(YayaEntity.Job.byId(action - FIRST_JOB));
            }
        }
        return true;
    }

    public boolean showsMiningBlocks() { return workTab && job() == YayaEntity.Job.MINE; }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (index >= miningStart && index < slots.size()) {
            if (type != ClickType.PICKUP || !showsMiningBlocks() || !stillValid(player)) return;
            Slot slot = getSlot(index);
            if (button == 1) slot.set(ItemStack.EMPTY);
            else if (button == 0 && getCarried().getItem() instanceof BlockItem item) {
                var block = item.getBlock();
                if (YayaEntity.canMineState(block.defaultBlockState()) && !YayaEntity.hasMiningBlock(slot.container, block))
                    slot.set(new ItemStack(block));
            }
            broadcastChanges();
            return;
        }
        super.clicked(index, button, type, player);
    }

    @Override public boolean canDragTo(Slot slot) { return !(slot instanceof MiningSlot) && super.canDragTo(slot); }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof MiningSlot) && super.canTakeItemForPickAll(stack, slot);
    }

    private final class MiningSlot extends Slot {
        MiningSlot(Container container, int index, int x, int y) { super(container, index, x, y); }
        @Override public boolean isActive() { return showsMiningBlocks(); }
        @Override public boolean mayPickup(Player player) { return false; }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player) || workTab) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PET_SLOTS || index == snackSlot) {
            if (!moveItemStackTo(stack, PET_SLOTS, snackSlot, true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, HAND_COUNT, PET_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    private record Hands(YayaEntity pet) implements Container {
        private EquipmentSlot key(int slot) { return slot == 0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND; }
        @Override public int getContainerSize() { return HAND_COUNT; }
        @Override public boolean isEmpty() { return getItem(0).isEmpty() && getItem(1).isEmpty(); }
        @Override public ItemStack getItem(int slot) { return pet.getItemBySlot(key(slot)); }
        @Override public ItemStack removeItem(int slot, int amount) {
            ItemStack item = getItem(slot);
            ItemStack removed = item.split(amount);
            if (item.isEmpty()) setItem(slot, ItemStack.EMPTY);
            return removed;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) {
            ItemStack item = getItem(slot);
            setItem(slot, ItemStack.EMPTY);
            return item;
        }
        @Override public void setItem(int slot, ItemStack item) { pet.setItemSlot(key(slot), item); }
        @Override public boolean stillValid(Player player) { return pet.canManage(player); }
        @Override public void setChanged() {}
        @Override public void clearContent() {
            setItem(0, ItemStack.EMPTY);
            setItem(1, ItemStack.EMPTY);
        }
    }
}
