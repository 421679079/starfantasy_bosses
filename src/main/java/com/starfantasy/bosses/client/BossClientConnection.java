package com.starfantasy.bosses.client;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import net.minecraft.client.Minecraft;

public final class BossClientConnection {
    private BossClientConnection() {}

    public static boolean isPlaying(Minecraft mc) {
        var listener = mc.getConnection();
        return mc.player != null && mc.level != null && listener != null && listener.getConnection().isConnected();
    }

    public static void send(Object message) {
        if (isPlaying(Minecraft.getInstance())) {
            StarFantasyBossNetwork.INSTANCE.sendToServer(message);
        }
    }
}
