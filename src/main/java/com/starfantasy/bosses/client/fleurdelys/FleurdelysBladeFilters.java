package com.starfantasy.bosses.client.fleurdelys;

import com.starfantasy.bosses.entity.fleurdelys.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.network.ScreenEffectMessage;
import com.starfantasy.library.sky.StarFantasySkyMode;
import com.starfantasy.library.sky.client.StarFantasySkySettings;
import com.starfantasy.library.vfx.*;
import com.starfantasy.library.vfx.client.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class FleurdelysBladeFilters {
    private static final ScreenPostEffect BLUR=new ScreenPostEffect(StarFantasyBossesMod.id("fleurdelys/blade_radial_blur"));
    private static final Set<UUID> fired=new HashSet<>();
    private static ClientLevel owner;
    private static long lanceBlurEnd;
    private static boolean sky,blur;
    public static final int FLASH_TICKS=10,SHAKE_TICKS=40;
    public static void startLanceBlur(ResourceLocation dimension, long endTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(dimension)) return;
        bindLevel(level);
        lanceBlurEnd = Math.max(lanceBlurEnd, endTick);
    }
    private static void bindLevel(ClientLevel level) {
        if (owner != level) {
            owner = level;
            fired.clear();
            lanceBlurEnd = 0;
        }
    }
    @SubscribeEvent public static void frame(WorldScreenEffectEvent event) {
        var mc=Minecraft.getInstance();
        bindLevel(mc.level);
        boolean wantSky=false,wantBlur=owner!=null && owner.getGameTime()<lanceBlurEnd;Set<UUID> live=new HashSet<>();
        if(owner!=null)for(var entity:owner.entitiesForRendering())if(entity instanceof FleurdelysBladeEntity e&&!e.isRemoved()&&mc.player!=null&&e.distanceToSqr(mc.player)<256*256) {
            live.add(e.getUUID());double t=e.seconds(event.partialTick());
            wantSky|=t<FleurdelysBladeRenderer.BURST;
            wantBlur|=t>=0&&t<FleurdelysBladeRenderer.BURST;
            if(t>=FleurdelysBladeRenderer.BURST&&fired.add(e.getUUID())) {
                long at=e.startTick()+93;int elapsed=(int)Math.max(0,owner.getGameTime()-at);
                if(elapsed<FLASH_TICKS) ScreenEffectHandler.receive(new ScreenEffectMessage(owner.dimension().location(),e.getUUID(),StarFantasyScreenEffects.IMPACT,at,FLASH_TICKS,1,ImpactAlgorithm.HIGHLIGHT));
                if(elapsed<SHAKE_TICKS){
                    int hold=Math.max(0,20-elapsed),fade=Math.min(20,SHAKE_TICKS-elapsed);
                    ScreenShakeHandler.trigger(0,hold,fade,3f);
                    ScreenShakeHandler.trigger(0,hold,fade,.45f,true);
                }
            }
        }
        fired.retainAll(live);
        if(wantSky) {StarFantasySkySettings.setTemporaryOverride(StarFantasySkyMode.AURORA,4);sky=true;}
        else if(sky){StarFantasySkySettings.clearTemporaryOverride();sky=false;}
        if(wantBlur) {
            blur=BLUR.render(event.partialTick(),s->s.safeGetUniform("Strength").set(.14f));
        }else if(blur){BLUR.close();blur=false;}
    }
}
