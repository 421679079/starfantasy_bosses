package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.item.CreationHaloItem;
import top.theillusivec4.curios.api.SlotContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

@Mod.EventBusSubscriber(modid = "starfantasy_bosses", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CreationHaloDeathKeep {
    private static final String ESCROW = "starfantasy_bosses:creation_halo_death_escrow";
    private static final String DEATH_SLOTS = "starfantasy_bosses:creation_halo_death_slots";

    private CreationHaloDeathKeep() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberDeathSlots(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag slots = new CompoundTag();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!(stack.getItem() instanceof CreationHaloItem)) continue;
            slots.putInt(ensureIdentity(stack).toString(), slot);
            if (EnchantmentHelper.hasVanishingCurse(stack)) {
                escrow(player, stack, slot, false);
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
        player.getPersistentData().put(DEATH_SLOTS, slots);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void keepCurios(DropRulesEvent event) {
        if (event.getEntity() instanceof ServerPlayer) {
            event.addOverride(stack -> stack.getItem() instanceof CreationHaloItem, ICurio.DropRule.ALWAYS_KEEP);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void captureDeathDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof CreationHaloItem) {
                escrow(player, stack, slot, false);
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }

        CuriosApi.getCuriosInventory(player).ifPresent(curios -> curios.getCurios().forEach((name, handler) -> {
            captureCurios(player, handler.getStacks(), CreationHaloItem.SLOT.equals(name));
            captureCurios(player, handler.getCosmeticStacks(), false);
        }));

        var drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            var entity = drops.next();
            if (entity.getItem().getItem() instanceof CreationHaloItem) {
                String identity = ensureIdentity(entity.getItem()).toString();
                CompoundTag slots = player.getPersistentData().getCompound(DEATH_SLOTS);
                int slot = slots.contains(identity, Tag.TAG_INT) ? slots.getInt(identity) : -1;
                escrow(player, entity.getItem(), slot, false);
                drops.remove();
                entity.setItem(ItemStack.EMPTY);
                entity.discard();
            }
        }
        player.getPersistentData().remove(DEATH_SLOTS);
    }

    private static void captureCurios(ServerPlayer player, IDynamicStackHandler slots, boolean functional) {
        for (int slot = 0; slot < slots.getSlots(); slot++) {
            ItemStack stack = slots.getStackInSlot(slot);
            if (stack.getItem() instanceof CreationHaloItem) {
                escrow(player, stack, -1, functional);
                slots.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    private static void escrow(ServerPlayer player, ItemStack stack, int inventorySlot, boolean equipped) {
        ensureIdentity(stack);
        CompoundTag entry = new CompoundTag();
        entry.put("Stack", stack.save(new CompoundTag()));
        entry.putInt("InventorySlot", inventorySlot);
        entry.putBoolean("Equipped", equipped);
        CompoundTag persisted = persisted(player);
        ListTag entries = persisted.getList(ESCROW, Tag.TAG_COMPOUND);
        entries.add(entry);
        persisted.put(ESCROW, entries);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void clonePlayer(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag original = persisted(event.getOriginal());
        if (original.contains(ESCROW, Tag.TAG_LIST)) {
            CompoundTag replacement = persisted(player).copy();
            replacement.put(ESCROW, original.getList(ESCROW, Tag.TAG_COMPOUND).copy());
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, replacement);
            original.remove(ESCROW);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recover(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            recover(player);
        }
    }

    @SubscribeEvent
    public static void retryRecovery(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.tickCount % 20 == 0) recover(player);
    }

    private static void recover(ServerPlayer player) {
        if (!player.isAlive()) return;
        player.getPersistentData().remove(DEATH_SLOTS);
        CompoundTag persisted = persisted(player);
        if (!persisted.contains(ESCROW, Tag.TAG_LIST)) return;
        ListTag entries = persisted.getList(ESCROW, Tag.TAG_COMPOUND);
        for (int index = 0; index < entries.size();) {
            CompoundTag entry = entries.getCompound(index);
            ItemStack stack = ItemStack.of(entry.getCompound("Stack"));
            if (!(stack.getItem() instanceof CreationHaloItem)) {
                index++;
                continue;
            }
            if (entry.getBoolean("Equipped")) restoreEquipped(player, stack);
            int slot = entry.getInt("InventorySlot");
            var inventory = player.getInventory();
            if (!stack.isEmpty() && slot >= 0 && slot < inventory.getContainerSize()
                    && inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
            }
            for (int mainSlot = 0; !stack.isEmpty() && mainSlot < inventory.items.size(); mainSlot++) {
                if (inventory.getItem(mainSlot).isEmpty()) {
                    inventory.setItem(mainSlot, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
                }
            }
            if (stack.isEmpty()) {
                entries.remove(index);
            } else {
                entry.put("Stack", stack.save(new CompoundTag()));
                index++;
            }
        }
        if (entries.isEmpty()) persisted.remove(ESCROW);
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    private static java.util.UUID ensureIdentity(ItemStack stack) {
        var tag = stack.getOrCreateTag();
        String key = "StarFantasyCreationHaloIdentity";
        if (!tag.hasUUID(key)) tag.putUUID(key, java.util.UUID.randomUUID());
        return tag.getUUID(key);
    }

    private static void restoreEquipped(ServerPlayer player, ItemStack stack) {
        CuriosApi.getCuriosInventory(player).resolve().flatMap(inv -> inv.getStacksHandler(CreationHaloItem.SLOT)).ifPresent(handler -> {
            var slots = handler.getStacks();
            for (int slot = 0; slot < slots.getSlots() && !stack.isEmpty(); slot++) {
                var context = new SlotContext(CreationHaloItem.SLOT, player, slot, false, true);
                if (slots.getStackInSlot(slot).isEmpty() && CuriosApi.isStackValid(context, stack)
                        && ((CreationHaloItem)stack.getItem()).canEquip(context, stack)) {
                    ItemStack remainder = slots.insertItem(slot, stack.copy(), false);
                    stack.setCount(remainder.getCount());
                }
            }
        });
    }

    private static CompoundTag persisted(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }
}
