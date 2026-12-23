package com.starfantasy.bosses.config;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.FleurdelysSwordSettingsMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class FleurdelysSwordSettings {
    public record Values(double attackDamage, double attackSpeed, double entityReach) {}
    private static volatile Values client;
    public static Values server() { return new Values(ItemConfig.fleurdelysAttackDamage(), ItemConfig.fleurdelysAttackSpeed(), ItemConfig.fleurdelysEntityReach()); }
    public static Values current() { return EffectiveSide.get().isClient() && client != null ? client : server(); }
    public static void receive(Values values) { client = values; }
    public static void clearClient() { client = null; }
    @SubscribeEvent public static void sync(OnDatapackSyncEvent event) {
        var message = new FleurdelysSwordSettingsMessage(server());
        if (event.getPlayer() != null) StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(event::getPlayer), message);
        else StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.ALL.noArg(), message);
    }
}
