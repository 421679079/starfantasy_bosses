package com.starfantasy.bosses.entity.voidworm;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "starfantasy_bosses")
public final class VoidWormDepartureNotice extends SavedData {
    private final Set<UUID> pending = new HashSet<>();
    private static VoidWormDepartureNotice get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VoidWormDepartureNotice::load,
                VoidWormDepartureNotice::new, "void_worm_departure_notices");
    }
    private static VoidWormDepartureNotice load(CompoundTag tag) {
        var data = new VoidWormDepartureNotice();
        for (Tag entry : tag.getList("players", Tag.TAG_STRING)) data.pending.add(UUID.fromString(entry.getAsString()));
        return data;
    }
    public static void notify(MinecraftServer server, UUID target) {
        if (target == null) return;
        ServerPlayer player = server.getPlayerList().getPlayer(target);
        if (player != null) send(player);
        else { var data = get(server); data.pending.add(target); data.setDirty(); }
    }
    private static void send(ServerPlayer player) {
        Component text = Component.translatable("message.starfantasy_bosses.void_worm.departed",
                Component.translatable("entity.starfantasy_bosses.void_worm")).withStyle(ChatFormatting.GREEN);
        player.displayClientMessage(text, true);
        player.displayClientMessage(text, false);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var data = get(player.server);
            if (data.pending.remove(player.getUUID())) { data.setDirty(); send(player); }
        }
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var players = new ListTag();
        pending.forEach(id -> players.add(StringTag.valueOf(id.toString())));
        tag.put("players", players);
        return tag;
    }
}
