package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormHopeBlessing {
    public static void grant(ServerLevel level) {
        if(!OutWorlds.isOutWorld(level))return;
        var effect=StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get();
        for(var player:level.players())if(player.isAlive()&&!player.hasEffect(effect))
            player.addEffect(new MobEffectInstance(effect,-1,0,false,false,true));
    }
    public static void removeOutside(ServerPlayer player) {
        if(!OutWorlds.isOutWorld(player.level()))player.removeEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get());
    }
    static void removeWhenCinematicInactive(ServerLevel level) {
        if(VoidWormSupportSessions.active(level))return;
        var effect=StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get();
        if(level.players().stream().noneMatch(player->player.hasEffect(effect)))return;
        for(var entity:level.getAllEntities())if(entity instanceof VoidWormEntity head&&head.isHead()&&head.isAlive()&&!head.isRemoved()
                &&(head.isHopeRewardStage()||head.phase()==VoidWormEntity.Phase.FINAL_IDLE&&(head.finalCinematicStage()==3||head.finalCinematicStage()==4)))return;
        for(var player:level.players())player.removeEffect(effect);
    }
    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var level=event.getServer().getLevel(OutWorlds.OUT_WORLD);
        if(level!=null)removeWhenCinematicInactive(level);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)removeOutside(player);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase==TickEvent.Phase.END&&event.player instanceof ServerPlayer player)removeOutside(player);
    }
    private VoidWormHopeBlessing(){}
}
