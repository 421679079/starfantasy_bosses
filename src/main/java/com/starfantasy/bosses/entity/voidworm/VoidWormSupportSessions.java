package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormSupportSessions {
    private static final Map<UUID,VoidWormSupport> ACTIVE=new HashMap<>();
    static void add(VoidWormSupport scene){ACTIVE.put(scene.id(),scene);}
    static void remove(VoidWormSupport scene){ACTIVE.remove(scene.id(),scene);}
    static boolean contains(ServerLevel level,UUID id){var scene=ACTIVE.get(id);return scene!=null&&scene.level()==level;}
    static boolean active(ServerLevel level){return ACTIVE.values().stream().anyMatch(scene->scene.level()==level);}
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.START||!(event.level instanceof ServerLevel level))return;
        for(var scene:List.copyOf(ACTIVE.values()))if(scene.level()==level)scene.tick();
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        for(var scene:List.copyOf(ACTIVE.values()))if(scene.level()==event.getLevel())scene.close();
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){ACTIVE.clear();}
    private VoidWormSupportSessions(){}
}
