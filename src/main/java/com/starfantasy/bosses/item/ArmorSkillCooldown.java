package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import static com.starfantasy.bosses.registry.StarFantasyBossItemRegistry.*;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public enum ArmorSkillCooldown {
    CHEST("revival_ready_at", List.of(STARSTEEL_CHESTPLATE, THRENODIAN_CHESTPLATE, EXOSTRIDER_CHESTPLATE)),
    BOOTS("boots_ready_at", List.of(STARSTEEL_BOOTS, THRENODIAN_BOOTS, EXOSTRIDER_BOOTS));

    private final String readyAt;
    private final List<RegistryObject<Item>> items;

    ArmorSkillCooldown(String key, List<RegistryObject<Item>> items) {
        this.readyAt = StarFantasyBossesMod.MODID + ":" + key;
        this.items = items;
    }

    boolean active(Player player) {
        for (var item : items) if (player.getCooldowns().isOnCooldown(item.get())) return true;
        return false;
    }

    void start(ServerPlayer player, int ticks) {
        var data = player.getPersistentData();
        var persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putLong(readyAt, player.serverLevel().getServer().overworld().getGameTime() + ticks);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        apply(player, ticks);
    }

    private void apply(ServerPlayer player, int ticks) {
        for (var item : items) {
            if (item.get() instanceof ConfiguredArmorItem armor && (armor.revival() != null || armor.bootSkill() != null))
                player.getCooldowns().addCooldown(armor, ticks);
        }
    }

    private static void restore(Player entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        var data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        for (var group : values()) {
            long remaining = data.getLong(group.readyAt) - now;
            if (remaining > 0) group.apply(player, (int) Math.min(Integer.MAX_VALUE, remaining));
            else data.remove(group.readyAt);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) { restore(event.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { restore(event.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { restore(event.getEntity()); }
}
