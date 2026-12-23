package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.polearm.PolearmClientInput;
import com.starfantasy.bosses.combat.polearm.PolearmCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class WeaponUseRestrictions {
    private WeaponUseRestrictions() {}

    private static boolean restrictsOffhand(Player player) {
        var main = player.getMainHandItem();
        return PolearmItems.hasMoveset(main) || WeaponProfiles.allowsGuard(main);
    }

    private static boolean offhandItem(PlayerInteractEvent event) {
        return event.getHand() == InteractionHand.OFF_HAND && !event.getItemStack().isEmpty()
                && restrictsOffhand(event.getEntity());
    }

    private static boolean attackLocksUse(Player player) {
        if (player instanceof ServerPlayer server) return PolearmCombat.blocksWeaponUse(server);
        return player.level().isClientSide && PolearmClientInput.blocksWeaponUse(player);
    }

    private static void deny(PlayerInteractEvent event) {
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void useItem(PlayerInteractEvent.RightClickItem event) {
        if (offhandItem(event) || event.getHand() == InteractionHand.MAIN_HAND && attackLocksUse(event.getEntity()))
            deny(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void useOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (offhandItem(event)) deny(event);
        else if (event.getHand() == InteractionHand.MAIN_HAND && attackLocksUse(event.getEntity()))
            event.setUseItem(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void useOnEntity(PlayerInteractEvent.EntityInteract event) {
        if (offhandItem(event)) deny(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void useAtEntity(PlayerInteractEvent.EntityInteractSpecific event) {
        if (offhandItem(event)) deny(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beginUse(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getItem() == player.getOffhandItem() && restrictsOffhand(player)
                || event.getItem() == player.getMainHandItem() && attackLocksUse(player))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void checkUsingHand(TickEvent.PlayerTickEvent event) {
        var player = event.player;
        if (event.phase == TickEvent.Phase.START && player.isUsingItem()
                && player.getUsedItemHand() == InteractionHand.OFF_HAND && restrictsOffhand(player))
            player.stopUsingItem();
    }
}
