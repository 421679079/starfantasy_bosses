package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormHopeSceneMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

final class VoidWormHopeStage {
    private final VoidWormEntity head;
    private final UUID id;
    private final long start;
    private final Vec3 core;
    private final Vec3 shield;
    private final List<Vec3> columns=new ArrayList<>(VoidWormHopeTimeline.COLUMN_COUNT);
    VoidWormHopeStage(VoidWormEntity head,UUID id,long start,Vec3 core) {
        this.head=head;this.id=id;this.start=start;this.core=core;
        var level=(ServerLevel)head.level();
        Vec3 forward=VoidWormRoaming.horizontal(head.flightDirection(),head.getYRot());
        shield=VoidWormPlacement.ground(level,head.position().add(forward.scale(80))).add(0,.08,0);
        for(int ring=0;ring<4;ring++)for(int i=0;i<8;i++) {
            double angle=i*Math.PI/4+(ring%2)*Math.PI/8,radius=(ring+1)*10;
            columns.add(VoidWormPlacement.ground(level,shield.add(Math.cos(angle)*radius,0,Math.sin(angle)*radius)));
        }
    }
    void tick() {
        var level=(ServerLevel)head.level();long age=level.getGameTime()-start;
        for(var player:level.players())if(player.isAlive()&&!player.isSpectator()) {
            Vec3 position=VoidWormHopeControl.anchor(player,id);
            if(position==null) {
                if(age>=VoidWormHopeTimeline.MOVIE_START)continue;
                position=shield;
            }
            var state=VoidWormHopeControl.hold(player,head,id,start,position);
            if(age==5||age%10==0)
                StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                        new VoidWormHopeSceneMessage(id,level.dimension().location(),start,state.anchor,core,head.position(),List.copyOf(columns)));
        }
    }
    void close(){VoidWormHopeControl.clear(((ServerLevel)head.level()).getServer(),id);}
}
