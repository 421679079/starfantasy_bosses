package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.world.entity.player.Player;

final class SpearAirDashes {
    private static final String USED = "StarFantasySpearAirDashesUsed";
    private static final String PROGRESS = USED + "Progress", LAST = USED + "LastTick";
    private static final int LIMIT = 3, REFILL_TICKS = 40;

    private SpearAirDashes() {}

    static int used(Player player) {
        return player.getPersistentData().getInt(USED);
    }

    static void tick(Player player, long now) {
        var data = player.getPersistentData();
        if (!data.contains(USED) || data.getLong(LAST) == now || !PolearmItems.inSustainedFlightOrWater(player)) return;
        int elapsed = data.getInt(PROGRESS) + 1;
        if (elapsed >= REFILL_TICKS) {
            reset(player);
            return;
        }
        data.putInt(PROGRESS, elapsed);
        data.putLong(LAST, now);
    }

    static boolean available(Player player, long now) {
        tick(player, now);
        return used(player) < LIMIT;
    }

    static void spend(Player player, long now) {
        int used = used(player);
        var data = player.getPersistentData();
        if (used == 0) data.putLong(LAST, now);
        data.putInt(USED, used + 1);
    }

    static void reset(Player player) {
        var data = player.getPersistentData();
        data.remove(USED);
        data.remove(PROGRESS);
        data.remove(LAST);
    }
}
