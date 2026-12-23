package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.network.PolearmNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.HashSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class StaffRain {
    public static final float RADIUS = 3.0f;
    private static final int FLOOR_DEPTH = 3;
    public static final int ROUND_TICKS = 8;
    public static final int FIRST_HIT = 5;
    public static final int PULSE_INTERVAL = 2;
    public static final int FINISH_HIT = 4;
    private static final double PULSE_DAMAGE = .55, FINISH_DAMAGE = 1.6;

    private final Vec3 center;
    private final Entity manualTarget;
    private final double attack;
    private final StaffForm form;
    private final int color;
    private final boolean dreamMaker;
    private long firstLoop, lastPulse = Long.MIN_VALUE;

    StaffRain(ServerPlayer player, ItemStack weapon, StaffView view) {
        form = StaffForm.current(weapon);
        var location = StaffFieldTarget.locate(player, view, form.reach, FLOOR_DEPTH);
        center = location.center();
        manualTarget = location.manualTarget();
        attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        color = PolearmItems.effectColor(weapon);
        dreamMaker = weapon.is(StarFantasyBossItemRegistry.DREAM_MAKER.get());
    }

    void beginLoop(long tick) { firstLoop = tick; }

    PolearmNetwork.RainField field() { return new PolearmNetwork.RainField(center, color, firstLoop, form); }

    public static int finishTick(int rounds) { return rounds * ROUND_TICKS + FINISH_HIT; }

    void tick(ServerPlayer player, PolearmMove move, ItemStack weapon, long now, int rounds) {
        if (move == PolearmMove.STAFF_B_START || now <= lastPulse) return;
        long age = now - firstLoop;
        int finish = finishTick(rounds);
        boolean finisher = move == PolearmMove.STAFF_B_END && age == finish;
        if (!finisher && (age < FIRST_HIT || age >= finish || (age - FIRST_HIT) % PULSE_INTERVAL != 0)) return;
        lastPulse = now;
        float damage = (float) (attack * (finisher ? FINISH_DAMAGE : PULSE_DAMAGE) * form.rangedScale * StaffBeam.speedScale(player));
        var source = player.level().damageSources().indirectMagic(player, player);
        var struck = new HashSet<Integer>();
        for (Entity part : player.level().getEntities(player, new AABB(center, center).inflate(RADIUS + 1e-6))) {
            if (part.getBoundingBox().distanceToSqr(center) > RADIUS * RADIUS) continue;
            var target = StaffBeam.attackTarget(player, part);
            if (target == null || struck.contains(target.getId())
                    || part != manualTarget && !PlayerAreaTargeting.canTarget(player, target)) continue;
            if (PolearmKnockback.hurtWithoutKnockback(part, target, source, damage)) {
                struck.add(target.getId());
                player.setLastHurtMob(target);
                if (dreamMaker) DreamMakerClaw.onStaffHit(player, target, attack);
            }
            if (!PolearmCombat.isCurrent(player, move, weapon)) return;
        }
    }
}
