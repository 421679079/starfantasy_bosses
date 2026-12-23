package com.starfantasy.mirrorboss.item;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossOrbitalCannonEntity;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class ShiningFinalityBowStrikeManager {
    private static final double DAMAGE_RADIUS = 60.0D;
    private static final int DAMAGE_SEGMENTS = 15;
    private static final List<PendingStrike> PENDING_STRIKES = new ArrayList<>();
    private static int runtimeRevision;

    public static void clearRuntimeState() {
        runtimeRevision++;
        PENDING_STRIKES.clear();
    }

    private ShiningFinalityBowStrikeManager() {
    }

    public static void launch(ServerPlayer player, Vec3 impactPosition, double damage) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        Vec3 sourcePosition = impactPosition.add(0.0D, tuning.sourceYOffset(), 0.0D);
        MirrorBossOrbitalCannonEntity effect = new MirrorBossOrbitalCannonEntity(
                level,
                sourcePosition,
                new Vec3(0.0D, -1.0D, 0.0D),
                level.random.nextInt()
        );
        level.addFreshEntity(effect);
        PENDING_STRIKES.add(new PendingStrike(level.dimension(), player.getUUID(), impactPosition, damage));
    }

    public static void tick(MinecraftServer server) {
        if (PENDING_STRIKES.isEmpty()) {
            return;
        }

        int explosionTick = MirrorBossOrbitalCannonTuning.current().explosionStartTick();
        int revision = runtimeRevision;
        List<PendingStrike> due = new ArrayList<>();
        Iterator<PendingStrike> iterator = PENDING_STRIKES.iterator();
        while (iterator.hasNext()) {
            PendingStrike strike = iterator.next();
            strike.ageTicks++;
            if (strike.ageTicks < explosionTick) {
                continue;
            }

            iterator.remove();
            due.add(strike);
        }
        for (PendingStrike strike : due) {
            if (revision != runtimeRevision) return;
            ServerLevel level = server.getLevel(strike.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(strike.ownerUuid);
            if (level != null && owner != null && owner.level() == level) {
                applyDamage(level, owner, strike.impactPosition, strike.damage);
            }
        }
    }

    private static void applyDamage(ServerLevel level, ServerPlayer owner, Vec3 center, double totalDamage) {
        int revision = runtimeRevision;
        if (totalDamage <= 0.0D) {
            return;
        }

        AABB bounds = new AABB(center, center).inflate(DAMAGE_RADIUS);
        float segmentDamage = (float) (totalDamage / DAMAGE_SEGMENTS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds,
                target -> PlayerAreaTargeting.canTarget(owner, target) && intersectsSphere(target.getBoundingBox(), center, DAMAGE_RADIUS))) {
            for (int i = 0; i < DAMAGE_SEGMENTS && target.isAlive(); i++) {
                target.invulnerableTime = 0;
                target.hurt(owner.damageSources().indirectMagic(owner, owner), segmentDamage);
                if (revision != runtimeRevision) return;
            }
        }
    }

    private static boolean intersectsSphere(AABB box, Vec3 center, double radius) {
        double closestX = Math.max(box.minX, Math.min(center.x, box.maxX));
        double closestY = Math.max(box.minY, Math.min(center.y, box.maxY));
        double closestZ = Math.max(box.minZ, Math.min(center.z, box.maxZ));
        double dx = closestX - center.x;
        double dy = closestY - center.y;
        double dz = closestZ - center.z;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    private static final class PendingStrike {
        private final ResourceKey<Level> dimension;
        private final UUID ownerUuid;
        private final Vec3 impactPosition;
        private final double damage;
        private int ageTicks;

        private PendingStrike(ResourceKey<Level> dimension, UUID ownerUuid, Vec3 impactPosition, double damage) {
            this.dimension = dimension;
            this.ownerUuid = ownerUuid;
            this.impactPosition = impactPosition;
            this.damage = damage;
        }
    }
}
