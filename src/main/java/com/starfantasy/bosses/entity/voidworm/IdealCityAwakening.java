package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.DistantIdealCityNecklaceItem;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class IdealCityAwakening {
    public static final ResourceLocation ADVANCEMENT=StarFantasyBossesMod.id("courage_shield_of_hope");
    public enum Result { NONE, AWAKENED, READY }

    public static Result prompt(ServerPlayer player) {
        if(!player.isAlive()||player.isSpectator())return Result.NONE;
        boolean awakened=awaken(player);
        if(!awakened&&!hasUsableNecklace(player))return Result.NONE;
        player.getCooldowns().removeCooldown(StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get());
        var item=awakened?StarFantasyBossItemRegistry.FRAGILE_DREAM_CITY_NECKLACE.get()
                :StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get();
        var text=Component.translatable(awakened?"message.starfantasy_bosses.ideal_city_awakened"
                :"message.starfantasy_bosses.ideal_city_use_now",Component.translatable(item.getDescriptionId()))
                .withStyle(ChatFormatting.GREEN);
        player.sendSystemMessage(text);player.displayClientMessage(text,true);
        return awakened?Result.AWAKENED:Result.READY;
    }

    public static boolean awaken(ServerPlayer player) {
        var advancement=player.server.getAdvancements().getAdvancement(ADVANCEMENT);
        if(advancement==null||player.getAdvancements().getOrStartProgress(advancement).isDone())return false;
        var inventory=player.getInventory();
        for(int slot=0;slot<inventory.getContainerSize();slot++) {
            var dormant=inventory.getItem(slot);
            if(!dormant.is(StarFantasyBossItemRegistry.FRAGILE_DREAM_CITY_NECKLACE.get())||!canBelongTo(dormant,player))continue;
            var awakened=new ItemStack(StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get());
            DistantIdealCityNecklaceItem.bindOwnerIfAbsent(awakened,player);
            var remainder=dormant.copy();remainder.shrink(1);
            inventory.setItem(slot,awakened);
            if(!remainder.isEmpty()&&!inventory.add(remainder))player.drop(remainder,false);
            inventory.setChanged();player.containerMenu.broadcastChanges();
            for(var criterion:player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria())
                player.getAdvancements().award(advancement,criterion);
            return true;
        }
        return false;
    }

    private static boolean hasUsableNecklace(ServerPlayer player) {
        var inventory=player.getInventory();
        for(int slot=0;slot<inventory.getContainerSize();slot++) {
            var stack=inventory.getItem(slot);
            if(stack.is(StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get())&&canBelongTo(stack,player))return true;
        }
        return false;
    }

    private static boolean canBelongTo(ItemStack stack,ServerPlayer player) {
        var owner=DistantIdealCityNecklaceItem.ownerId(stack);
        return owner==null||owner.equals(player.getUUID());
    }

    private IdealCityAwakening(){}
}
