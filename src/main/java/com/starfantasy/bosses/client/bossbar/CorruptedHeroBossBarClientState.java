package com.starfantasy.bosses.client.bossbar;

import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.network.CorruptedHeroBossBarMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class CorruptedHeroBossBarClientState {
    private static final Map<UUID, Integer> BOSS_BARS = new HashMap<>();

    private CorruptedHeroBossBarClientState() {
    }

    public static void accept(CorruptedHeroBossBarMessage message) {
        if (message.remove()) {
            BOSS_BARS.remove(message.bossEventId());
            return;
        }
        BOSS_BARS.put(message.bossEventId(), message.entityId());
    }

    public static CorruptedHeroEntity get(UUID bossEventId) {
        Integer entityId = BOSS_BARS.get(bossEventId);
        if (entityId == null) {
            return null;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            BOSS_BARS.remove(bossEventId);
            return null;
        }

        Entity entity = level.getEntity(entityId);
        if (entity instanceof CorruptedHeroEntity corruptedHero) {
            return corruptedHero;
        }

        BOSS_BARS.remove(bossEventId);
        return null;
    }

    public static void clear() {
        BOSS_BARS.clear();
    }
}
