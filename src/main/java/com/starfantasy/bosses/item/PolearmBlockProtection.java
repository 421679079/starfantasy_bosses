package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.polearm.PolearmCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class PolearmBlockProtection {
    private PolearmBlockProtection() {}

    private static boolean protectedBlock(Player player) {
        return StarFantasyMeleeWeaponItem.blocksBlockAttack(player.getMainHandItem())
                || player instanceof ServerPlayer actor && (PolearmCombat.isDescending(actor) || PolearmCombat.isDashing(actor));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attackBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.ABORT && protectedBlock(event.getEntity())) {
            event.setCanceled(true);
            event.setUseItem(Event.Result.DENY);
            event.setUseBlock(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        var player = event.getPlayer();
        if (protectedBlock(player))
            event.setCanceled(true);
    }
}
