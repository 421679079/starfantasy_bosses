package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.item.CreationHaloItem;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class CreationHaloControl {
    private static final Map<ServerPlayer, Integer> BLESSINGS = new IdentityHashMap<>();
    private CreationHaloControl() {}
    public static boolean equipped(LivingEntity player) {
        return CuriosApi.getCuriosInventory(player).map(inv -> inv.findCurios(MirrorBossItemRegistry.HALO_OF_CREATION.get())
                .stream().anyMatch(result -> CreationHaloItem.functional(result.slotContext()))).orElse(false);
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerPlayer player : List.copyOf(event.getServer().getPlayerList().getPlayers())) tickPlayer(player);
    }
    public static void tickPlayer(ServerPlayer player) {
        com.starfantasy.bosses.entity.voidworm.ThreeRealmsFlight.sync(player);
        if (!player.isAlive() || !equipped(player)) { BLESSINGS.remove(player); return; }
        int remaining = BLESSINGS.getOrDefault(player, 0);
        if (remaining <= 0) { grantBlessings(player); remaining = ItemConfig.creationHaloBlessingInterval(); }
        BLESSINGS.put(player, remaining - 1);
    }
    public static void grantBlessings(ServerPlayer player) {
        for (var effect : List.of(StarFantasyBossMobEffectRegistry.BLUE_MOON_BLESSING,
                StarFantasyBossMobEffectRegistry.YELLOW_MOON_GUARD, StarFantasyBossMobEffectRegistry.RED_MOON_WITNESS))
            player.addEffect(new MobEffectInstance(effect.get(), -1, 0, false, false, true));
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { BLESSINGS.remove(event.getEntity()); }
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) { BLESSINGS.remove(event.getOriginal()); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { BLESSINGS.clear(); }
}
