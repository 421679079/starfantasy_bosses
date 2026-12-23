package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormBossBarMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class VoidWormBossEvent extends ServerBossEvent {
    public VoidWormBossEvent(Component name) {
        super(name, BossBarColor.BLUE, BossBarOverlay.PROGRESS);
    }

    @Override
    public void addPlayer(ServerPlayer player) {
        if (!getPlayers().contains(player)) {
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                    new VoidWormBossBarMessage(getId(), false));
        }
        super.addPlayer(player);
    }

    @Override
    public void removePlayer(ServerPlayer player) {
        boolean present = getPlayers().contains(player);
        super.removePlayer(player);
        if (present) {
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                    new VoidWormBossBarMessage(getId(), true));
        }
    }
}
