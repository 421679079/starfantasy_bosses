package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.PacketDistributor;

final class VoidWormHopeReward {
    private final ServerLevel level;
    private final UUID session;
    private final long start;
    private final Set<UUID> recipients;
    VoidWormHopeReward(VoidWormEntity head,UUID session,long start,Set<UUID> recipients) {
        this.level=(ServerLevel)head.level();this.session=session;this.start=start;this.recipients=new HashSet<>(recipients);
    }
    void tick(boolean entering) {
        VoidWormSkyLease.setHope(level,true);VoidWormHopeBlessing.grant(level);
        for(var player:level.players())if(recipients.add(player.getUUID())||entering||level.getGameTime()%20==0)
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                    new VoidWormExecutionMessage(session,level.dimension().location(),VoidWormExecutionMessage.HOPE_MUSIC,start));
    }
    void close(){close(false);}
    void close(boolean completed) {
        for(var id:recipients) {
            var player=level.getServer().getPlayerList().getPlayer(id);
            if(player!=null)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                    new VoidWormExecutionMessage(session,level.dimension().location(),
                            completed?VoidWormExecutionMessage.HOPE_FINISH:VoidWormExecutionMessage.CLEAR,0));
        }
        recipients.clear();
        if(completed)VoidWormSkyLease.releaseAfterHopeDeath(level);else VoidWormSkyLease.setHope(level,false);
    }
}
