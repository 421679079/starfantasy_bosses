package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class IdealCityNecklaceReturns extends SavedData {
    private final Map<UUID, Delivery> pending = new HashMap<>();
    private final Set<UUID> received = new HashSet<>();

    static IdealCityNecklaceReturns get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(IdealCityNecklaceReturns::load,
                IdealCityNecklaceReturns::new, "ideal_city_necklace_returns");
    }

    static IdealCityNecklaceReturns load(CompoundTag tag) {
        var data = new IdealCityNecklaceReturns();
        for (Tag value : tag.getList("received", Tag.TAG_STRING)) {
            try { data.received.add(UUID.fromString(value.getAsString())); }
            catch (IllegalArgumentException ignored) { }
        }
        for (Tag value : tag.getList("pending", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            if (!entry.hasUUID("source") || !entry.hasUUID("owner")) continue;
            ItemStack stack = ItemStack.of(entry.getCompound("item"));
            if (stack.isEmpty()) continue;
            UUID source = entry.getUUID("source");
            data.received.add(source);
            data.pending.put(source, new Delivery(entry.getUUID("owner"), stack));
        }
        return data;
    }

    void accept(MinecraftServer server, UUID source, UUID owner, ItemStack stack) {
        if (stack.isEmpty() || !received.add(source)) return;
        pending.put(source, new Delivery(owner, stack.copy()));
        setDirty();
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) deliverTo(player);
    }

    void deliverTo(ServerPlayer player) {
        if (!player.isAlive() || player.isRemoved()) return;
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            Delivery delivery = iterator.next().getValue();
            if (!delivery.owner.equals(player.getUUID())) continue;
            ItemStack stack = delivery.stack.copy();
            DistantIdealCityNecklaceItem.bindOwnerIfAbsent(stack, player);
            if (player.getInventory().getFreeSlot() >= 0) player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                if (player.getY() < player.level().getMinBuildHeight()) continue;
                var drop = new IdealCityNecklaceItemEntity(StarFantasyBossEntityRegistry.IDEAL_CITY_NECKLACE_ITEM.get(), player.level());
                drop.setItem(stack);
                drop.setPos(player.getX(), player.getY() + .25, player.getZ());
                drop.setDeltaMovement(Vec3.ZERO);
                drop.setNoPickUpDelay();
                drop.setTarget(player.getUUID());
                if (!player.serverLevel().addFreshEntity(drop)) continue;
            }
            iterator.remove();
            setDirty();
            player.containerMenu.broadcastChanges();
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) get(player.server).deliverTo(player);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0)
            get(player.server).deliverTo(player);
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var receipts = new ListTag();
        received.forEach(id -> receipts.add(StringTag.valueOf(id.toString())));
        tag.put("received", receipts);
        var deliveries = new ListTag();
        pending.forEach((source, delivery) -> {
            var entry = new CompoundTag();
            entry.putUUID("source", source);
            entry.putUUID("owner", delivery.owner);
            entry.put("item", delivery.stack.save(new CompoundTag()));
            deliveries.add(entry);
        });
        tag.put("pending", deliveries);
        return tag;
    }
    private record Delivery(UUID owner, ItemStack stack) { }
}
