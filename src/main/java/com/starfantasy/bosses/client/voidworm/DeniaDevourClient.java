package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaDevourEntity;
import com.starfantasy.bosses.entity.denia.DeniaDevourPath;
import com.starfantasy.library.network.ScreenEffectMessage;
import com.starfantasy.library.vfx.ImpactAlgorithm;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.client.ScreenEffectHandler;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class DeniaDevourClient {
    private static ClientLevel owner;
    private static final Set<UUID> flashed=new HashSet<>();
    private static float strength;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(owner!=mc.level){owner=mc.level;flashed.clear();strength=0;}
        if(owner==null||mc.player==null||mc.isPaused())return;
        strength=0;Set<UUID> visible=new HashSet<>();
        for(var entity:owner.entitiesForRendering()) {
            if(!(entity instanceof DeniaDevourEntity scene)||scene.isRemoved())continue;
            visible.add(scene.getUUID());
            float age=scene.age(0);
            if(age<DeniaDevourPath.WAIT||age>=DeniaDevourPath.WORM_END||scene.distanceToSqr(mc.player)>128*128)continue;
            strength=Math.max(strength,.6F);
            if(flashed.add(scene.getUUID())&&age<DeniaDevourPath.WAIT+10)
                ScreenEffectHandler.receive(new ScreenEffectMessage(owner.dimension().location(),scene.getUUID(),
                        StarFantasyScreenEffects.IMPACT,owner.getGameTime()-(long)age+DeniaDevourPath.WAIT,10,1,ImpactAlgorithm.HIGHLIGHT));
        }
        flashed.retainAll(visible);
    }

    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if(strength<=0||owner==null||owner!=Minecraft.getInstance().level)return;
        double t=owner.getGameTime()+event.getPartialTick();
        event.setYaw(event.getYaw()+(float)Math.sin(t*3.4)*strength);
        event.setPitch(event.getPitch()+(float)Math.cos(t*4.2)*strength*.75F);
        event.setRoll(event.getRoll()+(float)Math.sin(t*5.1)*strength*.65F);
    }

    private DeniaDevourClient() {}
}
