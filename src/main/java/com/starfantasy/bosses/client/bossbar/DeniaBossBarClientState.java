package com.starfantasy.bosses.client.bossbar;

import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.network.DeniaBossBarMessage;
import java.util.*;
import net.minecraft.util.Mth;

public final class DeniaBossBarClientState {
    static final Map<UUID, Bar> BARS = new LinkedHashMap<>();
    public static void accept(DeniaBossBarMessage m) {
        if (m.remove()) BARS.remove(m.bossEventId());
        else BARS.computeIfAbsent(m.bossEventId(), id -> new Bar(m.entityId()));
    }
    public static boolean contains(UUID id) { return BARS.containsKey(id); }
    public static void clear() { BARS.clear(); }
    static final class Bar {
        final int entityId;
        boolean active, postureVisible = true;
        double exit = -1, tick, exitOpening, exitCrack;
        float health = 1;
        int posture = 6, max = 6;
        float postureRatio = 1;
        String name = "";
        Bar(int entityId) { this.entityId = entityId; }
        void sample(DeniaEntity boss, double now) {
            boolean next = boss.isAlive() && boss.isArenaActive();
            if (next) {
                exit = -1; tick = Math.max(0, now - boss.combatStartTick());
                health = Mth.clamp(boss.getHealth() / Math.max(1, boss.getMaxHealth()), 0, 1);
                posture = boss.hudPosture(); max = boss.hudPostureMax(); name = boss.getDisplayName().getString();
                postureVisible = boss.hudPostureVisible(); postureRatio = boss.hudPostureRatio();
            } else if (active) {
                exit = now; exitOpening = Mth.clamp((tick - 40) / 10, 0, 1); exitCrack = Mth.clamp(tick / 40, 0, 1);
            }
            active = next;
        }
        boolean visible(double now) { return active || exit >= 0 && now - exit < 10; }
        double animationTick(double now) { return active ? tick : 40 + 10 * exitOpening * (1 - Mth.clamp((now - exit) / 10, 0, 1)); }
    }
    private DeniaBossBarClientState() {}
}
