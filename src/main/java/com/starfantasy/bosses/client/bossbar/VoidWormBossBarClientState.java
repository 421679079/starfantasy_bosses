package com.starfantasy.bosses.client.bossbar;

import com.starfantasy.bosses.network.VoidWormBossBarMessage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class VoidWormBossBarClientState {
    private static final Set<UUID> BARS = new HashSet<>();

    private VoidWormBossBarClientState() {}

    public static void accept(VoidWormBossBarMessage message) {
        if (message.remove()) BARS.remove(message.bossEventId());
        else BARS.add(message.bossEventId());
    }

    public static boolean contains(UUID id) { return BARS.contains(id); }
    public static boolean hasVisibleBar() {
        var overlay = net.minecraft.client.Minecraft.getInstance().gui.getBossOverlay();
        return ((com.starfantasy.bosses.mixin.client.BossHealthOverlayAccessor) overlay)
                .starFantasyBosses$events().keySet().stream().anyMatch(BARS::contains);
    }
    public static void clear() {
        BARS.clear();
        com.starfantasy.bosses.client.music.VoidWormBossMusicClient.clear();
    }
}
