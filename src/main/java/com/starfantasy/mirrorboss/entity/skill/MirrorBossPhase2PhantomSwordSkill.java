package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossComboSwordFormationEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossPhantomSwordEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class MirrorBossPhase2PhantomSwordSkill {
    private static final int STORM_SWORD_COUNT = 8;
    private static final int STORM_TRACKING_TICKS = 37;
    private static final int STORM_WARNING_TICKS = 40;
    private static final double STORM_RADIUS = 4.0D;
    private static final double STORM_HEIGHT = 0.25D;
    private static final double STORM_DAMAGE = 40.0D;
    private static final double STORM_ROTATION_DEGREES_PER_TICK = 3.0D;
    private static final double STORM_Y_OFFSET = 1.2D;
    private static final double STORM_AIM_Y_OFFSET = 1.0D;
    private static final double STORM_LAUNCH_SPEED = 2.0D;
    private static final int STORM_LAUNCH_LIFETIME_TICKS = 20;
    private static final float STORM_VISUAL_SCALE = 1.5F;

    private static final int BLISTERING_SWORD_COUNT = 9;
    private static final int BLISTERING_REMOVED_SLOT_INDEX = 5;
    private static final int BLISTERING_BASE_WARMUP_TICKS = 30;
    private static final int BLISTERING_SEQUENTIAL_INTERVAL_TICKS = 1;
    private static final int BLISTERING_TRAVEL_LIFETIME_TICKS = 40;
    private static final double BLISTERING_SPEED = 2.0D;
    private static final double BLISTERING_DAMAGE = 10.0D;
    private static final double BLISTERING_HITBOX_SIZE = 0.5D;
    private static final double BLISTERING_TARGET_RANGE = 64.0D;
    private static final float BLISTERING_VISUAL_SCALE = 1.5F;
    private static final int BLISTERING_GROW_TICKS = 5;
    private static final float BLISTERING_ROLL = -90.0F;
    private static final FormationSlot[] BLISTERING_BASE_SLOTS = {
            new FormationSlot(0.0D, 3.75D),
            new FormationSlot(-2.0D, 2.0D),
            new FormationSlot(2.0D, 2.0D),
            new FormationSlot(-3.0D, 0.75D),
            new FormationSlot(3.0D, 0.75D)
    };

    private static final int HEAVY_RAIN_WARNING_TICKS = 30;
    private static final int HEAVY_RAIN_SWORD_COUNT = 20;
    private static final int HEAVY_RAIN_DAMAGE_TICKS = 20;
    private static final double HEAVY_RAIN_RADIUS = 5.0D;
    private static final double HEAVY_RAIN_HEIGHT = 0.25D;
    private static final double HEAVY_RAIN_DAMAGE = 10.0D;
    private static final double HEAVY_RAIN_SPAWN_HEIGHT = 8.0D;
    private static final double HEAVY_RAIN_MAX_OFFSET = 4.0D;
    private static final int HEAVY_RAIN_HOVER_TICKS = 28;
    private static final int HEAVY_RAIN_FALL_TICKS = 2;
    private static final int HEAVY_RAIN_FADE_TICKS = 10;
    private static final int HEAVY_RAIN_GROW_TICKS = 5;
    private static final float HEAVY_RAIN_VISUAL_SCALE = 1.5F;

    private final MirrorBossEntity boss;
    private final List<MirrorBossPhantomSwordEntity> spawnedSwords = new ArrayList<>();
    private final List<Attack> attackDeck = new ArrayList<>();
    private Attack attack = Attack.NONE;
    private Attack lastDrawnAttack = Attack.NONE;
    private UUID targetUuid;
    private int attackTick;
    private Vec3 heavyRainCenter = Vec3.ZERO;
    private Vec3 stormCenter = Vec3.ZERO;
    private MirrorBossComboSwordFormationEntity stormFormation;

    public MirrorBossPhase2PhantomSwordSkill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public void startRandom(ServerPlayer target) {
        if (this.boss.level().isClientSide || this.boss.getMirrorPhase() < 2
                || target == null || !target.isAlive() || target.level() != this.boss.level()) {
            return;
        }

        this.clearCurrentVisuals();
        this.targetUuid = target.getUUID();
        this.attackTick = 0;
        Attack selectedAttack = this.drawAttack();
        this.attack = selectedAttack;

        switch (this.attack) {
            case STORM -> this.startStorm(target);
            case BLISTERING -> this.startBlistering(target);
            case HEAVY_RAIN -> this.startHeavyRain(target);
            default -> {
            }
        }

        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info(
                    "Mirror boss {} started phase2 phantom sword skill={} target={}.",
                    this.boss.getUUID(), selectedAttack, target.getGameProfile().getName());
        }
    }

    public void tick() {
        this.spawnedSwords.removeIf(sword -> sword == null || !sword.isAlive());
        if (this.attack == Attack.NONE) {
            return;
        }
        if (!this.boss.isAlive()) {
            this.resetRuntime();
            return;
        }

        switch (this.attack) {
            case STORM -> this.tickStorm();
            case HEAVY_RAIN -> this.tickHeavyRain();
            case BLISTERING -> this.attack = Attack.NONE;
            default -> {
            }
        }
    }

    public void resetRuntime() {
        this.clearCurrentVisuals();
        this.attack = Attack.NONE;
        this.targetUuid = null;
        this.attackTick = 0;
        this.heavyRainCenter = Vec3.ZERO;
        this.stormCenter = Vec3.ZERO;
    }

    private void startStorm(ServerPlayer target) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            this.attack = Attack.NONE;
            return;
        }
        Vec3 center = this.groundedTargetPosition(target);
        this.stormCenter = center;
        this.stormFormation = new MirrorBossComboSwordFormationEntity(this.boss.level())
                .configureStormRing(
                        STORM_SWORD_COUNT,
                        STORM_RADIUS,
                        STORM_Y_OFFSET,
                        STORM_AIM_Y_OFFSET,
                        STORM_ROTATION_DEGREES_PER_TICK,
                        STORM_LAUNCH_SPEED,
                        STORM_LAUNCH_LIFETIME_TICKS,
                        STORM_VISUAL_SCALE,
                        this.boss.getRandom().nextInt(),
                        STORM_WARNING_TICKS + STORM_LAUNCH_LIFETIME_TICKS + 20
                );
        this.stormFormation.moveAnchor(center);
        this.stormFormation.bindVisualAnchor(target);
        if (!level.addFreshEntity(this.stormFormation)) {
            this.stormFormation = null;
            this.attack = Attack.NONE;
            return;
        }
        StarFantasyVfx.groundWarningCircleTrackingGroundThenFreeze(
                target, STORM_WARNING_TICKS, STORM_TRACKING_TICKS, STORM_RADIUS, true);
        this.playSwordSummonSound(center);
        SlashBladeCompat.playMirrorSummonedSwordSpawnEffect(
                this.boss, center.add(0.0D, STORM_Y_OFFSET, 0.0D), MirrorBossSkillConfig.settings().debugLog);
    }

    private void tickStorm() {
        ServerPlayer target = this.resolveTarget();
        if (target == null || this.stormFormation == null || !this.stormFormation.isAlive()) {
            this.cancelCurrentAttack();
            return;
        }

        this.attackTick++;
        if (this.attackTick <= STORM_TRACKING_TICKS) {
            this.stormCenter = this.groundedTargetPosition(target);
            this.stormFormation.moveAnchor(this.stormCenter);
        }
        if (this.attackTick == STORM_TRACKING_TICKS) {
            this.stormFormation.clearVisualAnchor();
        }
        if (this.attackTick < STORM_WARNING_TICKS) {
            return;
        }

        this.stormFormation.launchVisual();
        this.applyGroundCylinderDamage(this.stormCenter, STORM_RADIUS, STORM_HEIGHT, STORM_DAMAGE,
                "phase2_storm_swords");
        this.stormFormation = null;
        this.attack = Attack.NONE;
    }

    private void startBlistering(ServerPlayer target) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            this.attack = Attack.NONE;
            return;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        int count = BLISTERING_SWORD_COUNT;
        for (int index = 0; index < count; index++) {
            int slotIndex = index >= BLISTERING_REMOVED_SLOT_INDEX ? index + 1 : index;
            FormationSlot slot = this.blisteringSlot(slotIndex);
            float horizontalOffset = (float) slot.horizontalOffset();
            float verticalOffset = (float) slot.verticalOffset();
            Vec3 position = this.attachedPosition(horizontalOffset, verticalOffset, target);
            MirrorBossPhantomSwordEntity sword = new MirrorBossPhantomSwordEntity(this.boss.level());
            sword.setPos(position.x, position.y, position.z);
            sword.configureAttachedStandby(
                    this.boss,
                    BLISTERING_BASE_WARMUP_TICKS + index * BLISTERING_SEQUENTIAL_INTERVAL_TICKS,
                    BLISTERING_TRAVEL_LIFETIME_TICKS,
                    BLISTERING_SPEED,
                    BLISTERING_DAMAGE,
                    BLISTERING_HITBOX_SIZE,
                    BLISTERING_TARGET_RANGE,
                    horizontalOffset,
                    verticalOffset,
                    BLISTERING_VISUAL_SCALE,
                    BLISTERING_GROW_TICKS,
                    this.randomSwordColor(index, count),
                    BLISTERING_ROLL,
                    "phase2_blistering_swords"
            );
            if (level.addFreshEntity(sword)) {
                this.spawnedSwords.add(sword);
            }
        }
        SlashBladeCompat.playMirrorSummonedSwordSpawnEffect(
                this.boss, this.boss.position().add(0.0D, 2.0D, 0.0D), settings.debugLog);
        this.playSwordSummonSound(this.boss.position());
        this.attack = Attack.NONE;
    }

    private void startHeavyRain(ServerPlayer target) {
        this.heavyRainCenter = this.groundedTargetPosition(target);
        StarFantasyVfx.redGroundWarningCircle(
                this.boss,
                this.heavyRainCenter,
                HEAVY_RAIN_WARNING_TICKS,
                HEAVY_RAIN_RADIUS
        );
        SlashBladeCompat.playMirrorSummonedSwordSpawnEffect(
                this.boss,
                this.heavyRainCenter.add(0.0D, HEAVY_RAIN_SPAWN_HEIGHT, 0.0D),
                MirrorBossSkillConfig.settings().debugLog
        );
        this.playSwordSummonSound(this.heavyRainCenter);
        this.spawnHeavyRainSword();
    }

    private void tickHeavyRain() {
        this.attackTick++;
        if (this.attackTick < HEAVY_RAIN_SWORD_COUNT) {
            this.spawnHeavyRainSword();
        }

        if (this.attackTick >= HEAVY_RAIN_WARNING_TICKS
                && this.attackTick < HEAVY_RAIN_WARNING_TICKS + HEAVY_RAIN_DAMAGE_TICKS) {
            this.applyGroundCylinderDamage(
                    this.heavyRainCenter,
                    HEAVY_RAIN_RADIUS,
                    HEAVY_RAIN_HEIGHT,
                    HEAVY_RAIN_DAMAGE,
                    "phase2_heavy_rain_swords"
            );
        }
        if (this.attackTick >= HEAVY_RAIN_WARNING_TICKS + HEAVY_RAIN_DAMAGE_TICKS) {
            this.attack = Attack.NONE;
        }
    }

    private void spawnHeavyRainSword() {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        double angle = this.boss.getRandom().nextDouble() * Math.PI * 2.0D;
        double radius = this.boss.getRandom().nextDouble() * HEAVY_RAIN_MAX_OFFSET;
        Vec3 position = this.heavyRainCenter.add(
                Math.cos(angle) * radius,
                HEAVY_RAIN_SPAWN_HEIGHT,
                Math.sin(angle) * radius
        );
        MirrorBossPhantomSwordEntity sword = new MirrorBossPhantomSwordEntity(this.boss.level());
        sword.setPos(position.x, position.y, position.z);
        sword.configureHeavyRain(
                this.boss,
                HEAVY_RAIN_HOVER_TICKS,
                HEAVY_RAIN_FALL_TICKS,
                HEAVY_RAIN_FADE_TICKS,
                HEAVY_RAIN_VISUAL_SCALE,
                HEAVY_RAIN_GROW_TICKS,
                this.randomSwordColor(this.attackTick, HEAVY_RAIN_WARNING_TICKS),
                this.boss.getRandom().nextFloat() * 360.0F,
                this.heavyRainCenter.y + 0.05D
        );
        if (level.addFreshEntity(sword)) {
            this.spawnedSwords.add(sword);
        }
    }

    private int applyGroundCylinderDamage(Vec3 center, double radius, double height, double damage, String label) {
        if (!(this.boss.level() instanceof ServerLevel level) || damage <= 0.0D || radius <= 0.0D) {
            return 0;
        }
        double clampedHeight = Math.max(0.05D, height);
        AABB bounds = new AABB(
                center.x - radius, center.y, center.z - radius,
                center.x + radius, center.y + clampedHeight, center.z + radius
        );
        int damaged = 0;
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative())) {
            if (!this.intersectsHorizontalCircle(player, center, radius)
                    || player.getBoundingBox().minY > center.y + clampedHeight
                    || player.getBoundingBox().maxY < center.y) {
                continue;
            }
            if (SlashBladeCompat.applyMirrorRearDamage(
                    this.boss, player, damage, 0.0D, 0.0D, settings, settings.debugLog, label)) {
                damaged++;
            }
        }
        return damaged;
    }

    private boolean intersectsHorizontalCircle(ServerPlayer player, Vec3 center, double radius) {
        AABB box = player.getBoundingBox();
        double closestX = Mth.clamp(center.x, box.minX, box.maxX);
        double closestZ = Mth.clamp(center.z, box.minZ, box.maxZ);
        double dx = closestX - center.x;
        double dz = closestZ - center.z;
        return dx * dx + dz * dz <= radius * radius;
    }

    private Vec3 groundedTargetPosition(ServerPlayer target) {
        return MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss,
                target.getX(),
                target.getY() + 4.0D,
                target.getZ()
        );
    }

    private FormationSlot blisteringSlot(int index) {
        FormationSlot base = BLISTERING_BASE_SLOTS[Math.floorMod(index, BLISTERING_BASE_SLOTS.length)];
        int ring = index / BLISTERING_BASE_SLOTS.length;
        double multiplier = ring <= 0 ? 1.0D : ring + 1.0D;
        return new FormationSlot(base.horizontalOffset() * multiplier, base.verticalOffset() * multiplier);
    }

    private Vec3 attachedPosition(float horizontalOffset, float verticalOffset, ServerPlayer target) {
        Vec3 forward = target.position().subtract(this.boss.position());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() < 1.0E-6D) {
            Vec3 look = this.boss.getLookAngle();
            forward = new Vec3(look.x, 0.0D, look.z);
        }
        if (forward.lengthSqr() < 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return this.boss.position().add(right.scale(horizontalOffset)).add(0.0D, verticalOffset, 0.0D);
    }

    private ServerPlayer resolveTarget() {
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        return target != null && target.isAlive() && target.getUUID().equals(this.targetUuid)
                && target.level() == this.boss.level()
                ? target
                : null;
    }

    private int randomSwordColor(int index, int count) {
        float hue = (index / (float) Math.max(1, count) + this.boss.getRandom().nextFloat() * 0.06F) % 1.0F;
        float saturation = 0.72F + this.boss.getRandom().nextFloat() * 0.2F;
        float value = 0.88F + this.boss.getRandom().nextFloat() * 0.12F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private void playSwordSummonSound(Vec3 position) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, position.x, position.y, position.z,
                StarFantasyBossSoundRegistry.SWORD_SUMMON.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private Attack drawAttack() {
        if (this.attackDeck.isEmpty()) {
            this.refillAttackDeck();
        }
        Attack drawn = this.attackDeck.remove(this.attackDeck.size() - 1);
        this.lastDrawnAttack = drawn;
        return drawn;
    }

    private void refillAttackDeck() {
        this.attackDeck.add(Attack.STORM);
        this.attackDeck.add(Attack.BLISTERING);
        this.attackDeck.add(Attack.HEAVY_RAIN);
        for (int index = this.attackDeck.size() - 1; index > 0; index--) {
            Collections.swap(this.attackDeck, index, this.boss.getRandom().nextInt(index + 1));
        }
        int drawIndex = this.attackDeck.size() - 1;
        if (this.lastDrawnAttack != Attack.NONE
                && this.attackDeck.get(drawIndex) == this.lastDrawnAttack) {
            Collections.swap(this.attackDeck, drawIndex, 0);
        }
    }

    private void cancelCurrentAttack() {
        if (this.stormFormation != null && this.stormFormation.isAlive()) {
            this.stormFormation.discard();
        }
        this.stormFormation = null;
        this.attack = Attack.NONE;
    }

    private void clearCurrentVisuals() {
        this.cancelCurrentAttack();
        for (MirrorBossPhantomSwordEntity sword : List.copyOf(this.spawnedSwords)) {
            if (sword != null && sword.isAlive()) {
                sword.discard();
            }
        }
        this.spawnedSwords.clear();
    }

    private enum Attack {
        NONE,
        STORM,
        BLISTERING,
        HEAVY_RAIN
    }

    private record FormationSlot(double horizontalOffset, double verticalOffset) {
    }
}
