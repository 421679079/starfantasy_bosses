package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossComboSwordFormationEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MirrorBossA5ExCrossSwords {
    private static final double ANCHOR_FORWARD_DISTANCE = 3.0D;
    private static final double SPAWN_SIDE_DISTANCE = 2.0D;
    private static final double TARGET_SIDE_DISTANCE = 0.5D;
    private static final double SPAWN_Y_OFFSET = 8.0D;
    private static final double WARNING_RADIUS = 3.0D;
    private static final double SLAM_VISUAL_RADIUS_SCALE = 2.0D;
    private static final double HIT_HEIGHT_TOLERANCE = 5.0D;
    private static final double DAMAGE = 20.0D;
    private static final double SCREEN_SHAKE_RADIUS = 18.0D;
    private static final int WARNING_TICKS = 30;
    private static final int SECOND_SWORD_DELAY_TICKS = 10;
    private static final int FADE_IN_TICKS = 10;
    private static final int TRAVEL_TICKS = 5;
    private static final int SCREEN_SHAKE_TICKS = 5;
    private static final int SOLID_LINGER_TICKS = 20;
    private static final int FADE_OUT_TICKS = 10;
    private static final int MAX_VISUAL_LIFETIME_TICKS = 80;
    private static final int RED_WARNING_COLOR = 0xFF2020;
    private static final float VISUAL_SCALE = 3.0F;
    private static final float SWORD_ROLL_OFFSET_DEGREES = 90.0F;
    private static final float SLAM_SOUND_VOLUME = 1.0F;
    private static final float SLAM_SOUND_PITCH = 1.0F;

    private static final SwordAttack[] NO_ATTACKS = new SwordAttack[0];
    private static final List<MirrorBossA5ExCrossSwords> ACTIVE = new ArrayList<>();
    private static int runtimeRevision;

    private final MirrorBossEntity boss;
    private boolean active;
    private int age;
    private UUID targetUuid;
    private SwordAttack[] attacks = NO_ATTACKS;

    public static void clearRuntimeState() {
        runtimeRevision++;
        ACTIVE.clear();
    }

    private MirrorBossA5ExCrossSwords(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public static boolean spawn(MirrorBossEntity boss, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target, String label) {
        return spawn(boss, settings, target, label, ANCHOR_FORWARD_DISTANCE, 2);
    }

    public static boolean spawn(MirrorBossEntity boss, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target, String label, double anchorForwardDistance, int minPhase) {
        MirrorBossA5ExCrossSwords crossSwords = new MirrorBossA5ExCrossSwords(boss);
        if (!crossSwords.start(settings, target, label, anchorForwardDistance, minPhase)) {
            return false;
        }
        ACTIVE.add(crossSwords);
        return true;
    }

    public static void tickActive(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        int revision = runtimeRevision;
        for (MirrorBossA5ExCrossSwords crossSwords : List.copyOf(ACTIVE)) {
            if (revision != runtimeRevision) return;
            crossSwords.tick(settings, server);
            if (revision != runtimeRevision) return;
            if (!crossSwords.active) {
                ACTIVE.remove(crossSwords);
            }
        }
    }

    private boolean start(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String label,
                          double anchorForwardDistance, int minPhase) {
        if (this.active || this.boss == null || !this.boss.isAlive()
                || this.boss.getMirrorPhase() < Math.max(1, minPhase) || !this.isValidTarget(target)
                || !(this.boss.level() instanceof ServerLevel)) {
            return false;
        }

        this.clearState();
        this.targetUuid = target.getUUID();
        Vec3 front = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        if (front.lengthSqr() < 1.0E-6D) {
            front = new Vec3(0.0D, 0.0D, 1.0D);
        }
        front = front.normalize();
        Vec3 side = new Vec3(-front.z, 0.0D, front.x).normalize();
        Vec3 rawAnchor = this.boss.position().add(front.scale(Math.max(0.0D, anchorForwardDistance)));
        Vec3 anchor = MirrorBossMovementHelper.groundedPositionAt(this.boss, rawAnchor.x,
                this.boss.getY() + 2.0D, rawAnchor.z);

        this.attacks = new SwordAttack[]{
                this.createAttack(anchor, side, -1.0D, 1.0D, 0, label + "_1"),
                this.createAttack(anchor, side, 1.0D, -1.0D, SECOND_SWORD_DELAY_TICKS, label + "_2")
        };
        this.active = true;
        this.age = 0;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started a5ex cross swords label={} anchor={}.",
                    this.boss.getUUID(), label, anchor);
        }
        return true;
    }

    private void tick(MirrorBossSkillConfig.Settings settings, MinecraftServer server) {
        int revision = runtimeRevision;
        if (!this.active) {
            return;
        }
        if (this.boss == null || !this.boss.isAlive() || this.boss.isRemoved()
                || !(this.boss.level() instanceof ServerLevel)) {
            this.discardVisualsAndClear();
            return;
        }

        ServerPlayer target = this.targetPlayer(server);
        for (SwordAttack attack : this.attacks) {
            this.tickAttack(attack, settings, target);
            if (revision != runtimeRevision) return;
        }
        if (this.age > SECOND_SWORD_DELAY_TICKS + WARNING_TICKS + SOLID_LINGER_TICKS + FADE_OUT_TICKS + 1) {
            this.clearState();
            return;
        }
        this.age++;
    }

    private void discardVisualsAndClear() {
        if (this.active) {
            for (SwordAttack attack : this.attacks) {
                if (attack.sword != null && attack.sword.isAlive()) {
                    attack.sword.discard();
                }
            }
        }
        this.clearState();
    }

    private void clearState() {
        this.active = false;
        this.age = 0;
        this.targetUuid = null;
        this.attacks = NO_ATTACKS;
    }

    private SwordAttack createAttack(Vec3 anchor, Vec3 side, double spawnSign, double targetSign,
                                     int spawnDelay, String label) {
        Vec3 rawTarget = anchor.add(side.scale(targetSign * TARGET_SIDE_DISTANCE));
        Vec3 targetPosition = MirrorBossMovementHelper.groundedPositionAt(this.boss, rawTarget.x,
                anchor.y + 2.0D, rawTarget.z);
        Vec3 spawnPosition = new Vec3(
                anchor.x + side.x * spawnSign * SPAWN_SIDE_DISTANCE,
                anchor.y + SPAWN_Y_OFFSET,
                anchor.z + side.z * spawnSign * SPAWN_SIDE_DISTANCE
        );
        return new SwordAttack(spawnDelay, spawnPosition, targetPosition, label);
    }

    private void tickAttack(SwordAttack attack, MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        int localAge = this.age - attack.spawnDelay;
        if (localAge < 0) {
            return;
        }
        if (!attack.spawned) {
            this.spawnSword(attack, settings);
        }
        if (!attack.launched && localAge >= WARNING_TICKS - TRAVEL_TICKS) {
            attack.launched = true;
            if (attack.sword != null && attack.sword.isAlive()) {
                attack.sword.startFall();
            }
        }
        if (!attack.impacted && localAge >= WARNING_TICKS) {
            attack.impacted = true;
            this.impact(attack, settings, target);
        }
        if (!attack.fadeStarted && localAge >= WARNING_TICKS + SOLID_LINGER_TICKS) {
            attack.fadeStarted = true;
            if (attack.sword != null && attack.sword.isAlive()) {
                attack.sword.startFade(FADE_OUT_TICKS);
            }
        }
    }

    private void spawnSword(SwordAttack attack, MirrorBossSkillConfig.Settings settings) {
        attack.spawned = true;
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 startOffset = attack.spawnPosition.subtract(attack.targetPosition);
        MirrorBossComboSwordFormationEntity sword = new MirrorBossComboSwordFormationEntity(this.boss.level())
                .configureGiant(
                        1,
                        startOffset.x,
                        Math.max(0.1D, startOffset.y),
                        startOffset.z,
                        0.0D,
                        0.0D,
                        1,
                        TRAVEL_TICKS,
                        VISUAL_SCALE,
                        VISUAL_SCALE,
                        this.randomSwordColor(),
                        MAX_VISUAL_LIFETIME_TICKS,
                        FADE_IN_TICKS,
                        SWORD_ROLL_OFFSET_DEGREES
                );
        sword.moveAnchor(attack.targetPosition);
        if (level.addFreshEntity(sword)) {
            attack.sword = sword;
        }
        MirrorBossAerialSmash.spawnTelegraph(this.boss, attack.targetPosition, WARNING_TICKS,
                RED_WARNING_COLOR, WARNING_RADIUS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} spawned a5ex cross sword label={} start={} target={}.",
                    this.boss.getUUID(), attack.label, attack.spawnPosition, attack.targetPosition);
        }
    }

    private void impact(SwordAttack attack, MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (attack.sword != null && attack.sword.isAlive()) {
            attack.sword.moveAnchor(attack.targetPosition);
        }
        boolean damaged = false;
        if (this.isValidTarget(target) && MirrorBossAerialSmash.isInsideCircle(target.position(), attack.targetPosition,
                WARNING_RADIUS, HIT_HEIGHT_TOLERANCE)) {
            damaged = SlashBladeCompat.applyMirrorRearDamage(
                    this.boss,
                    target,
                    DAMAGE,
                    0.0D,
                    0.0D,
                    settings,
                    settings.debugLog,
                    attack.label + "_impact"
            );
        }
        MirrorBossLandingEffects.playGroundSlamShockwave(this.boss, attack.targetPosition,
                WARNING_RADIUS, SCREEN_SHAKE_TICKS, SLAM_VISUAL_RADIUS_SCALE);
        StarFantasyVfx.stomp(this.boss, attack.targetPosition, SLAM_SOUND_VOLUME, SLAM_SOUND_PITCH);
        StarFantasyVfx.areaShake(this.boss, attack.targetPosition, SCREEN_SHAKE_RADIUS,
                SCREEN_SHAKE_TICKS, 1.0F);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} resolved a5ex cross sword label={} target={} damaged={}.",
                    this.boss.getUUID(), attack.label, attack.targetPosition, damaged);
        }
    }

    private ServerPlayer targetPlayer(MinecraftServer server) {
        if (server == null || this.targetUuid == null) {
            return null;
        }
        ServerPlayer target = server.getPlayerList().getPlayer(this.targetUuid);
        return this.isValidTarget(target) ? target : null;
    }

    private boolean isValidTarget(ServerPlayer target) {
        return target != null && target.isAlive() && target.level() == this.boss.level();
    }

    private int randomSwordColor() {
        RandomSource random = this.boss.getRandom();
        float hue = random.nextFloat();
        float saturation = 0.68F + random.nextFloat() * 0.26F;
        float value = 0.86F + random.nextFloat() * 0.14F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private static final class SwordAttack {
        private final int spawnDelay;
        private final Vec3 spawnPosition;
        private final Vec3 targetPosition;
        private final String label;
        private MirrorBossComboSwordFormationEntity sword;
        private boolean spawned;
        private boolean launched;
        private boolean impacted;
        private boolean fadeStarted;

        private SwordAttack(int spawnDelay, Vec3 spawnPosition, Vec3 targetPosition, String label) {
            this.spawnDelay = Math.max(0, spawnDelay);
            this.spawnPosition = spawnPosition;
            this.targetPosition = targetPosition;
            this.label = label;
        }
    }
}
