package com.starfantasy.bosses.client.fleurdelys;

import com.starfantasy.bosses.entity.fleurdelys.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class FleurdelysBladeRain {
    private static ClientLevel owner;
    private static final List<FleurdelysBladeEntity> CASTS=new ArrayList<>();
    private static void refresh() {
        var mc=Minecraft.getInstance();owner=mc.level;CASTS.clear();
        if(owner==null||mc.player==null)return;
        for(var e:owner.entitiesForRendering())if(e instanceof FleurdelysBladeEntity blade&&!blade.isRemoved()&&blade.belongsTo(mc.player.getUUID()))CASTS.add(blade);
    }
    public static boolean activeFor(Level level,float partial) {
        if(level!=owner||!level.isClientSide)return false;
        for(var e:CASTS)if(!e.isRemoved()&&e.startTick()>=0&&e.seconds(partial)<FleurdelysBladeRenderer.BURST)return true;
        return false;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) { if(e.phase==TickEvent.Phase.START)refresh(); }
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) { if(e.phase==TickEvent.Phase.START)refresh(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CASTS.clear();owner=null;com.starfantasy.bosses.config.FleurdelysSwordSettings.clearClient(); }
}
