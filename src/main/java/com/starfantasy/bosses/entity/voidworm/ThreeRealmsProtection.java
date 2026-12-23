package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.ThreeRealmsBlockMessage;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.event.TrueKillAttemptEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class ThreeRealmsProtection {
    private static final String LAST_BLOCK="ThreeRealmsLastBlock";
    public static boolean protectedPlayer(Player player){return player.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get());}
    public static void block(Player player) {
        if(!(player instanceof ServerPlayer server))return;
        long now=player.level().getGameTime();var data=player.getPersistentData();
        if(data.contains(LAST_BLOCK)&&data.getLong(LAST_BLOCK)==now)return;
        data.putLong(LAST_BLOCK,now);server.playNotifySound(SoundEvents.SHIELD_BLOCK,SoundSource.PLAYERS,2F,1);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->server),
                new ThreeRealmsBlockMessage(server.getUUID(),server.level().dimension().location()));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void attack(LivingAttackEvent event) {
        if(event.getEntity() instanceof Player player&&protectedPlayer(player)){event.setCanceled(true);block(player);return;}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void damage(LivingDamageEvent event) {
        if(event.getEntity() instanceof Player player&&protectedPlayer(player)){event.setCanceled(true);block(player);}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void execution(TrueKillAttemptEvent event) {
        if(protectedPlayer(event.player())){event.setCanceled(true);block(event.player());}
    }
    private ThreeRealmsProtection(){}
}
