package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.outworld.OutWorlds;
import net.minecraft.server.MinecraftServer;

final class VoidWormAdvancements {
    private static final String[] HOPE_PREREQUISITES={"kill_denia","come_home_often","false_sky","courage_shield_of_hope"};
    static void rewardHope(MinecraftServer server) {
        var level=server.getLevel(OutWorlds.OUT_WORLD);if(level==null)return;
        var reward=server.getAdvancements().getAdvancement(StarFantasyBossesMod.id("kill_aleph_one"));
        if(reward==null)return;
        for(var player:level.players()) {
            boolean eligible=true;
            for(String id:HOPE_PREREQUISITES) {
                var prerequisite=server.getAdvancements().getAdvancement(StarFantasyBossesMod.id(id));
                if(prerequisite==null||!player.getAdvancements().getOrStartProgress(prerequisite).isDone()){eligible=false;break;}
            }
            if(eligible)
            player.getAdvancements().award(reward,"aleph_one");
        }
    }
    private VoidWormAdvancements(){}
}
