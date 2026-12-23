package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.FlyingCharmItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class ThreeRealmsFlight {
    private static final String OWNED="ThreeRealmsFlightGranted";
    public static void grant(ServerPlayer player) {
        if(!player.isAlive())return;
        if(player.isCreative()||player.isSpectator()) {
            player.getPersistentData().remove(OWNED);return;
        }
        var abilities=player.getAbilities();
        if(!abilities.mayfly) {
            player.getPersistentData().putBoolean(OWNED,true);
            abilities.mayfly=true;player.onUpdateAbilities();
        }
    }
    public static void revoke(ServerPlayer player) {
        if(player.isAlive()&&(FlyingCharmItem.isEquipped(player)||com.starfantasy.bosses.halo.CreationHaloControl.equipped(player))) { grant(player);return; }
        revokeOwned(player);
    }
    private static void revokeOwned(ServerPlayer player) {
        var data=player.getPersistentData();
        if(!data.getBoolean(OWNED))return;
        data.remove(OWNED);
        if(player.isCreative()||player.isSpectator())return;
        var abilities=player.getAbilities();
        if(abilities.mayfly||abilities.flying) {
            abilities.mayfly=false;abilities.flying=false;player.fallDistance=0;
            player.onUpdateAbilities();
        }
    }
    public static void sync(ServerPlayer player) {
        if(player.isAlive()&&(ThreeRealmsProtection.protectedPlayer(player)||(FlyingCharmItem.isEquipped(player)||com.starfantasy.bosses.halo.CreationHaloControl.equipped(player))))grant(player);
        else revoke(player);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase==TickEvent.Phase.END&&event.player instanceof ServerPlayer player)sync(player);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)sync(player);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)revokeOwned(player);
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if(event.getOriginal().getPersistentData().getBoolean(OWNED))
            event.getEntity().getPersistentData().putBoolean(OWNED,true);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)sync(player);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player){sync(player);player.onUpdateAbilities();}
    }
    private ThreeRealmsFlight(){}
}
