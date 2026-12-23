package com.starfantasy.bosses.combat;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.library.vfx.api.DimensionalTide;
import com.starfantasy.library.vfx.entity.DimensionalTideEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DreamMakerBubbles {
    private static final double PULL_RADIUS = 20.0;
    private static final double PULL_SHARE = 0.20;
    private static final List<DreamMakerBubbles> ACTIVE = new ArrayList<>();

    private final ServerPlayer owner;
    private final DimensionalTideEntity tide;
    private final int lastDamagePulse;
    private final float pulseDamage;
    private final float burstDamage;
    private long lastAge = -1;

    private DreamMakerBubbles(ServerPlayer owner, DimensionalTideEntity tide, int pullTicks, double totalDamage) {
        this.owner = owner;
        this.tide = tide;
        this.lastDamagePulse = pullTicks - DimensionalTide.MIN_CHARGE_TICKS;
        this.pulseDamage = (float)(totalDamage * PULL_SHARE / (1 + lastDamagePulse / 2));
        this.burstDamage = (float)(totalDamage * (1 - PULL_SHARE));
    }

    public static void cast(ServerLevel level, ServerPlayer owner, Vec3 floor) {
        int pullTicks = StarsteelSettings.bubblePullDuration();
        double damage = owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * StarsteelSettings.bubbleTotalDamage();
        var tide = DimensionalTide.play(level, floor, pullTicks, (float)(PULL_RADIUS * 0.25));
        if (tide == null) return;
        owner.getCooldowns().addCooldown(StarFantasyBossItemRegistry.DREAM_MAKER.get(), StarsteelSettings.staffCastCooldown());
        var cast = new DreamMakerBubbles(owner, tide, pullTicks, damage);
        ACTIVE.add(cast);
        tide.playChargeSound(3.0F);
        cast.tick(level);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || ACTIVE.isEmpty()) return;
        for (var cast : List.copyOf(ACTIVE)) {
            if (cast.tide.level() == level) cast.tick(level);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) ACTIVE.removeIf(cast -> cast.tide.level() == level);
    }

    private void tick(ServerLevel level) {
        if (!owner.isAlive() || owner.isRemoved() || owner.level() != level || tide.isRemoved()) {
            ACTIVE.remove(this);
            return;
        }
        long age = tide.elapsedTicks();
        if (age == lastAge) return;
        lastAge = age;
        if (age >= tide.burstTick()) {
            ACTIVE.remove(this);
            affectTargets(level, PULL_RADIUS * 0.60, burstDamage, true);
        } else if (age % 2 == 0) {
            affectTargets(level, PULL_RADIUS, age <= lastDamagePulse ? pulseDamage : 0, false);
        }
    }

    private void affectTargets(ServerLevel level, double radius, float damage, boolean burst) {
        Vec3 core = tide.corePosition();
        var targets = new LinkedHashSet<LivingEntity>();
        for (Entity entity : level.getEntities(owner, new AABB(core, core).inflate(radius),
                e -> e instanceof LivingEntity || e instanceof PartEntity<?>)) {
            Entity parent = entity instanceof PartEntity<?> part ? part.getParent() : entity;
            if (parent instanceof LivingEntity target && entity.getBoundingBox().distanceToSqr(core) <= radius * radius
                    && PlayerAreaTargeting.canTarget(owner, target)) targets.add(target);
        }
        DamageSource source = level.damageSources().indirectMagic(tide, owner);
        for (var target : targets) {
            if (!target.isAlive() || target.level() != level) continue;
            if (!burst && PlayerAreaTargeting.canBePulled(target)) {
                target.teleportTo(core.x, core.y - target.getBbHeight() * 0.5, core.z);
                target.setDeltaMovement(Vec3.ZERO);
                target.fallDistance = 0;
                target.hurtMarked = true;
            }
            if (damage <= 0) continue;
            Vec3 motion = target.getDeltaMovement();
            int immunity = target.invulnerableTime;
            target.invulnerableTime = 0;
            try {
                if (target.hurt(source, damage) && !burst) target.setDeltaMovement(motion);
            } finally {
                target.invulnerableTime = immunity;
            }
        }
    }
}
