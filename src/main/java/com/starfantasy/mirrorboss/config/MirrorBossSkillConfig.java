package com.starfantasy.mirrorboss.config;

import com.google.gson.annotations.SerializedName;
import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MirrorBossSkillConfig {
    private static final int DEFAULT_SLASH_COLOR = 21503;
    private static final List<String> DEFAULT_DEATH_DROPS = List.of(
            "starfantasy_bosses:shining_finality_bow"
    );
    public static final ForgeConfigSpec SPEC;
    private static final SettingsSpec SETTINGS_SPEC;

    private static final Afterimage AFTERIMAGE = Afterimage.defaults();
    private static final HitEvents HIT_EVENTS = HitEvents.defaults();
    private static final Combo1 COMBO1 = sanitize(Combo1.defaults());
    private static final Combo2 COMBO2 = sanitize(Combo2.defaults());
    private static final Combo3 COMBO3 = sanitize(Combo3.defaults());
    private static final Combo4 COMBO4 = sanitize(Combo4.defaults());
    private static final Combo5 COMBO5 = sanitize(Combo5.defaults());
    private static final ComboSword COMBO_SWORD = sanitize(ComboSword.defaults());
    private static final ComboFly COMBO_FLY = sanitize(ComboFly.defaults());
    private static final ComboFuture COMBO_FUTURE = sanitize(ComboFuture.defaults());

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        SETTINGS_SPEC = new SettingsSpec(builder, Settings.defaults());
        SPEC = builder.build();
    }

    private MirrorBossSkillConfig() {
    }

    public static Settings settings() {
        return SETTINGS_SPEC.toSettings();
    }

    public static Afterimage afterimage() {
        return AFTERIMAGE;
    }

    public static Combo1 combo1() {
        return COMBO1;
    }

    public static HitEvents hitEvents() {
        return HIT_EVENTS;
    }

    public static Combo2 combo2() {
        return COMBO2;
    }

    public static Combo3 combo3() {
        return COMBO3;
    }

    public static Combo4 combo4() {
        return COMBO4;
    }

    public static Combo5 combo5() {
        return COMBO5;
    }

    public static ComboSword comboSword() {
        return COMBO_SWORD;
    }

    public static ComboFly comboFly() {
        return COMBO_FLY;
    }

    public static ComboFuture comboFuture() {
        return COMBO_FUTURE;
    }

    private static Settings sanitize(Settings config) {
        Settings defaults = Settings.defaults();
        config.movingTriggerMinTicks = nonNegative(config.movingTriggerMinTicks, defaults.movingTriggerMinTicks);
        config.movingTriggerMaxTicks = nonNegative(config.movingTriggerMaxTicks, defaults.movingTriggerMaxTicks);
        if (config.movingTriggerMaxTicks < config.movingTriggerMinTicks) {
            config.movingTriggerMaxTicks = config.movingTriggerMinTicks;
        }
        config.movingGuardChanceIncrement = normalizedDouble(config.movingGuardChanceIncrement,
                defaults.movingGuardChanceIncrement);
        if (config.skillSelectionOrder == null || config.skillSelectionOrder.isEmpty()) {
            config.skillSelectionOrder = defaults.skillSelectionOrder;
        }
        config.skillSelectionOrder.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.skillSelectionOrder.isEmpty()) {
            config.skillSelectionOrder = defaults.skillSelectionOrder;
        }
        config.maxHealth = boundedDouble(config.maxHealth, defaults.maxHealth, 1.0D, 100000.0D);
        config.armor = boundedDouble(config.armor, defaults.armor, 0.0D, 1000.0D);
        config.armorToughness = config.armor;
        config.damageMultiplier = boundedDouble(config.damageMultiplier, defaults.damageMultiplier, 0.0D, 1000.0D);
        config.damageTakenMultiplier = boundedDouble(config.damageTakenMultiplier, defaults.damageTakenMultiplier,
                0.0D, 1000.0D);
        config.magicDamageReduction = normalizedDouble(config.magicDamageReduction, defaults.magicDamageReduction);
        config.fixedDamageReduction = normalizedDouble(config.fixedDamageReduction, defaults.fixedDamageReduction);
        config.damageCap = boundedDouble(config.damageCap, defaults.damageCap, 0.0D, 100000.0D);
        config.hitInvulnerabilityTicks = nonNegative(config.hitInvulnerabilityTicks, defaults.hitInvulnerabilityTicks);
        config.worldWillHealth = boundedDouble(config.worldWillHealth, defaults.worldWillHealth, 1.0D, 1000000.0D);
        config.deathExperience = nonNegative(config.deathExperience, defaults.deathExperience);
        if (config.deathDrops == null) {
            config.deathDrops = defaultDeathDrops();
        }
        config.deathDrops.removeIf(MirrorBossSkillConfig::isBlank);
        config.comboFutureJumpEvadeWindowTicks = boundedInt(config.comboFutureJumpEvadeWindowTicks,
                defaults.comboFutureJumpEvadeWindowTicks, 0, 10);
        config.warningRadius = positiveDouble(config.warningRadius, defaults.warningRadius);
        config.warningHeight = nonNegativeDouble(config.warningHeight, defaults.warningHeight);
        config.actionLockRefreshTicks = positive(config.actionLockRefreshTicks, defaults.actionLockRefreshTicks);
        config.sheatheFallbackTicks = positive(config.sheatheFallbackTicks, defaults.sheatheFallbackTicks);
        config.recoveryHurtKnockbackResistance = normalizedDouble(config.recoveryHurtKnockbackResistance, defaults.recoveryHurtKnockbackResistance);
        config.recoveryHurtDamageThresholdRatio = normalizedDouble(config.recoveryHurtDamageThresholdRatio, defaults.recoveryHurtDamageThresholdRatio);
        config.recoveryHurtMaxTicks = positive(config.recoveryHurtMaxTicks, defaults.recoveryHurtMaxTicks);
        config.recoveryHurtIdleTimeoutTicks = nonNegative(config.recoveryHurtIdleTimeoutTicks, defaults.recoveryHurtIdleTimeoutTicks);
        config.recoveryHurtAnimationReplayIntervalTicks = nonNegative(config.recoveryHurtAnimationReplayIntervalTicks, defaults.recoveryHurtAnimationReplayIntervalTicks);
        config.stepTargetDistance = positiveDouble(config.stepTargetDistance, defaults.stepTargetDistance);
        config.stepTicks = positive(config.stepTicks, defaults.stepTicks);
        config.stepMaxPerTick = positiveDouble(config.stepMaxPerTick, defaults.stepMaxPerTick);
        config.slashSize = positiveDouble(config.slashSize, defaults.slashSize);
        config.hitRange = positiveDouble(config.hitRange, defaults.hitRange);
        config.hitAngleDegrees = positiveDouble(config.hitAngleDegrees, defaults.hitAngleDegrees);
        config.hitHeightTolerance = positiveDouble(config.hitHeightTolerance, defaults.hitHeightTolerance);
        config.damageDelayTicks = nonNegative(config.damageDelayTicks, defaults.damageDelayTicks);
        config.knockbackHorizontal = nonNegativeDouble(config.knockbackHorizontal, defaults.knockbackHorizontal);
        config.knockbackVertical = nonNegativeDouble(config.knockbackVertical, defaults.knockbackVertical);
        return config;
    }

    private static Combo1 sanitize(Combo1 config) {
        Combo1 defaults = Combo1.defaults();
        config.behindTargetDistance = positiveDouble(config.behindTargetDistance, defaults.behindTargetDistance);
        config.retreatDistance = positiveDouble(config.retreatDistance, defaults.retreatDistance);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks, defaults.preSheatheVulnerableTicks);
        config.prepareTicks = nonNegative(config.prepareTicks, defaults.prepareTicks);

        if (isBlank(config.prepareCombo)) {
            config.prepareCombo = defaults.prepareCombo;
        }
        if (config.comboEvents == null || config.comboEvents.isEmpty()) {
            config.comboEvents = defaults.comboEvents;
        }
        config.comboEvents.removeIf(event -> event == null || event.tick < 0 || isBlank(event.combo));
        config.comboEvents.sort(Comparator.comparingInt(event -> event.tick));
        if (config.hitEventOverrides == null) {
            config.hitEventOverrides = new LinkedHashMap<>();
        }
        config.hitEventOverrides.entrySet().removeIf(entry -> isBlank(entry.getKey()));
        config.hitEventOverrides.replaceAll((key, events) -> sanitizeHitTemplates(events));
        config.hitEventOverrides.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        if (config.sheatheComboIds == null || config.sheatheComboIds.isEmpty()) {
            config.sheatheComboIds = defaults.sheatheComboIds;
        }
        config.sheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        return config;
    }

    private static Combo3 sanitize(Combo3 config) {
        Combo3 defaults = Combo3.defaults();
        config.initialChargeTicks = positive(config.initialChargeTicks, defaults.initialChargeTicks);
        config.followupChargeTicks = positive(config.followupChargeTicks, defaults.followupChargeTicks);
        config.judgementCutCount = positive(config.judgementCutCount, defaults.judgementCutCount);
        config.judgementPredictionSampleTicks = positive(config.judgementPredictionSampleTicks, defaults.judgementPredictionSampleTicks);
        config.judgementPredictionReleaseDelayTicks = positive(config.judgementPredictionReleaseDelayTicks, defaults.judgementPredictionReleaseDelayTicks);
        config.judgementPredictionTicks = positive(config.judgementPredictionTicks, defaults.judgementPredictionTicks);
        config.judgementPredictionMaxDistance = nonNegativeDouble(config.judgementPredictionMaxDistance, defaults.judgementPredictionMaxDistance);
        config.judgementPredictionMinSpeed = nonNegativeDouble(config.judgementPredictionMinSpeed, defaults.judgementPredictionMinSpeed);
        config.waitAfterJudgementTicks = nonNegative(config.waitAfterJudgementTicks, defaults.waitAfterJudgementTicks);
        config.judgementDamage = nonNegativeDouble(config.judgementDamage, defaults.judgementDamage);
        config.judgementHitRadius = positiveDouble(config.judgementHitRadius, defaults.judgementHitRadius);
        config.judgementHeightTolerance = positiveDouble(config.judgementHeightTolerance, defaults.judgementHeightTolerance);
        config.judgementCutLifetime = positive(config.judgementCutLifetime, defaults.judgementCutLifetime);
        config.judgementCutColor = rgbColor(config.judgementCutColor, defaults.judgementCutColor);
        config.judgementCutYOffset = nonNegativeDouble(config.judgementCutYOffset, defaults.judgementCutYOffset);
        config.judgementCutScale = positiveDouble(config.judgementCutScale, defaults.judgementCutScale);
        config.judgementCutVisualBaseSize = positiveDouble(config.judgementCutVisualBaseSize,
                defaults.judgementCutVisualBaseSize);
        config.judgementCutVisualFadeStart = normalizedDouble(config.judgementCutVisualFadeStart,
                defaults.judgementCutVisualFadeStart);
        config.judgementCutVisualChromaticRgbAlpha = normalizedDouble(config.judgementCutVisualChromaticRgbAlpha,
                defaults.judgementCutVisualChromaticRgbAlpha);
        config.judgementCutVisualChromaticRgbHalfSize = positiveDouble(config.judgementCutVisualChromaticRgbHalfSize,
                defaults.judgementCutVisualChromaticRgbHalfSize);
        config.judgementCutVisualChromaticRgbOffset = nonNegativeDouble(config.judgementCutVisualChromaticRgbOffset,
                defaults.judgementCutVisualChromaticRgbOffset);
        config.judgementCutVisualAutoShockDistance = nonNegativeDouble(config.judgementCutVisualAutoShockDistance,
                defaults.judgementCutVisualAutoShockDistance);
        config.judgementCutVisualShockDurationTicks = positive(config.judgementCutVisualShockDurationTicks,
                defaults.judgementCutVisualShockDurationTicks);
        config.judgementCutVisualShockScale = positiveDouble(config.judgementCutVisualShockScale,
                defaults.judgementCutVisualShockScale);
        config.judgementCutVisualShockStrength = nonNegativeDouble(config.judgementCutVisualShockStrength,
                defaults.judgementCutVisualShockStrength);
        config.initialBackstepDistance = nonNegativeDouble(config.initialBackstepDistance, defaults.initialBackstepDistance);
        config.initialBackstepMinDistance = nonNegativeDouble(config.initialBackstepMinDistance, defaults.initialBackstepMinDistance);
        config.initialBackstepAfterimageCount = nonNegative(config.initialBackstepAfterimageCount, defaults.initialBackstepAfterimageCount);
        if (config.legacyBehindTargetDistance != null) {
            config.risingTeleportDistance = config.legacyBehindTargetDistance;
        }
        if (config.legacyBehindAfterimageCount != null) {
            config.risingTeleportAfterimageCount = config.legacyBehindAfterimageCount;
        }
        config.risingTeleportDistance = positiveDouble(config.risingTeleportDistance, defaults.risingTeleportDistance);
        config.risingTeleportAfterimageCount = nonNegative(config.risingTeleportAfterimageCount, defaults.risingTeleportAfterimageCount);
        config.risingChargeTicks = positive(config.risingChargeTicks, defaults.risingChargeTicks);
        config.risingSecondHitTick = nonNegative(config.risingSecondHitTick, defaults.risingSecondHitTick);
        config.risingStarDamage = nonNegativeDouble(config.risingStarDamage, defaults.risingStarDamage);
        config.risingStarHitRange = positiveDouble(config.risingStarHitRange, defaults.risingStarHitRange);
        config.risingStarHitAngleDegrees = positiveDouble(config.risingStarHitAngleDegrees, defaults.risingStarHitAngleDegrees);
        config.risingStarHeightTolerance = positiveDouble(config.risingStarHeightTolerance, defaults.risingStarHeightTolerance);
        config.risingSlashSize = positiveDouble(config.risingSlashSize, defaults.risingSlashSize);
        config.risingStarVerticalMotion = nonNegativeDouble(config.risingStarVerticalMotion, defaults.risingStarVerticalMotion);
        config.risingToAirPrepareDelayTicks = positive(config.risingToAirPrepareDelayTicks, defaults.risingToAirPrepareDelayTicks);
        config.airHeight = positiveDouble(config.airHeight, defaults.airHeight);
        config.finalAirPrepareTicks = positive(config.finalAirPrepareTicks, defaults.finalAirPrepareTicks);
        config.finalLandingRadius = positiveDouble(config.finalLandingRadius, defaults.finalLandingRadius);
        config.finalLandingDamage = nonNegativeDouble(config.finalLandingDamage, defaults.finalLandingDamage);
        config.finalTelegraphColor = rgbColor(config.finalTelegraphColor, defaults.finalTelegraphColor);
        config.finalShockwaveRadius = positiveDouble(config.finalShockwaveRadius, defaults.finalShockwaveRadius);
        config.finalFallingBlockCount = nonNegative(config.finalFallingBlockCount, defaults.finalFallingBlockCount);
        config.finalFallingBlockLifetime = positive(config.finalFallingBlockLifetime, defaults.finalFallingBlockLifetime);
        config.finalScreenShakeRadius = positiveDouble(config.finalScreenShakeRadius, defaults.finalScreenShakeRadius);
        config.finalScreenShakeTicks = nonNegative(config.finalScreenShakeTicks, defaults.finalScreenShakeTicks);
        config.finishDelayTicks = nonNegative(config.finishDelayTicks, defaults.finishDelayTicks);
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);
        config.sheatheFallbackTicks = positive(config.sheatheFallbackTicks, defaults.sheatheFallbackTicks);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks, defaults.preSheatheVulnerableTicks);

        if (isBlank(config.judgementChargeCombo)) {
            config.judgementChargeCombo = defaults.judgementChargeCombo;
        }
        if (isBlank(config.risingChargeCombo)) {
            config.risingChargeCombo = defaults.risingChargeCombo;
        }
        if (isBlank(config.risingStarCombo)) {
            config.risingStarCombo = defaults.risingStarCombo;
        }
        if (isBlank(config.finalPrepareCombo)) {
            config.finalPrepareCombo = defaults.finalPrepareCombo;
        }
        if (config.sheatheComboIds == null || config.sheatheComboIds.isEmpty()) {
            config.sheatheComboIds = defaults.sheatheComboIds;
        }
        config.sheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        return config;
    }

    private static Combo4 sanitize(Combo4 config) {
        Combo4 defaults = Combo4.defaults();
        config.frontTeleportDistance = positiveDouble(config.frontTeleportDistance, defaults.frontTeleportDistance);
        config.frontTeleportAfterimageCount = nonNegative(config.frontTeleportAfterimageCount, defaults.frontTeleportAfterimageCount);
        config.chargeTicks = positive(config.chargeTicks, defaults.chargeTicks);
        config.rapidSlashDashDistance = positiveDouble(config.rapidSlashDashDistance, defaults.rapidSlashDashDistance);
        config.rapidSlashDashTicks = positive(config.rapidSlashDashTicks, defaults.rapidSlashDashTicks);
        config.rapidSlashDamage = nonNegativeDouble(config.rapidSlashDamage, defaults.rapidSlashDamage);
        config.rapidSlashHitHeightTolerance = nonNegativeDouble(config.rapidSlashHitHeightTolerance, defaults.rapidSlashHitHeightTolerance);
        config.rapidSlashHitWidth = positiveDouble(config.rapidSlashHitWidth, defaults.rapidSlashHitWidth);
        config.rapidToRisingDelayTicks = positive(config.rapidToRisingDelayTicks, defaults.rapidToRisingDelayTicks);
        config.risingSecondHitTick = nonNegative(config.risingSecondHitTick, defaults.risingSecondHitTick);
        config.risingStarDamage = nonNegativeDouble(config.risingStarDamage, defaults.risingStarDamage);
        config.risingStarHitRange = positiveDouble(config.risingStarHitRange, defaults.risingStarHitRange);
        config.risingStarHitAngleDegrees = positiveDouble(config.risingStarHitAngleDegrees, defaults.risingStarHitAngleDegrees);
        config.risingStarHeightTolerance = positiveDouble(config.risingStarHeightTolerance, defaults.risingStarHeightTolerance);
        config.risingSlashSize = positiveDouble(config.risingSlashSize, defaults.risingSlashSize);
        config.risingStarVerticalMotion = nonNegativeDouble(config.risingStarVerticalMotion, defaults.risingStarVerticalMotion);
        config.risingToAerialRaveDelayTicks = positive(config.risingToAerialRaveDelayTicks, defaults.risingToAerialRaveDelayTicks);
        config.aerialRaveIntervalTicks = positive(config.aerialRaveIntervalTicks, defaults.aerialRaveIntervalTicks);
        config.aerialRaveHitTick = nonNegative(config.aerialRaveHitTick, defaults.aerialRaveHitTick);
        config.aerialRaveDamage = nonNegativeDouble(config.aerialRaveDamage, defaults.aerialRaveDamage);
        config.aerialRaveHitRange = positiveDouble(config.aerialRaveHitRange, defaults.aerialRaveHitRange);
        config.aerialRaveHitAngleDegrees = positiveDouble(config.aerialRaveHitAngleDegrees, defaults.aerialRaveHitAngleDegrees);
        config.aerialRaveHeightTolerance = positiveDouble(config.aerialRaveHeightTolerance, defaults.aerialRaveHeightTolerance);
        config.aerialRaveSlashSize = positiveDouble(config.aerialRaveSlashSize, defaults.aerialRaveSlashSize);
        config.aerialRaveDriveSize = positiveDouble(config.aerialRaveDriveSize, defaults.aerialRaveDriveSize);
        config.aerialRaveDriveHitboxSize = positiveDouble(config.aerialRaveDriveHitboxSize, defaults.aerialRaveDriveHitboxSize);
        config.aerialRaveDriveSpeed = positiveDouble(config.aerialRaveDriveSpeed, defaults.aerialRaveDriveSpeed);
        config.aerialRaveDriveLifetime = positive(config.aerialRaveDriveLifetime, defaults.aerialRaveDriveLifetime);
        config.aerialRaveDriveDamage = nonNegativeDouble(config.aerialRaveDriveDamage, defaults.aerialRaveDriveDamage);
        config.aerialRaveDriveYOffset = nonNegativeDouble(config.aerialRaveDriveYOffset, defaults.aerialRaveDriveYOffset);
        config.finalSmashStartAfterLastAerialTicks = positive(config.finalSmashStartAfterLastAerialTicks, defaults.finalSmashStartAfterLastAerialTicks);
        config.finalAirHeight = positiveDouble(config.finalAirHeight, defaults.finalAirHeight);
        config.finalTeleportAfterimageCount = nonNegative(config.finalTeleportAfterimageCount, defaults.finalTeleportAfterimageCount);
        config.finalPrepareTicks = positive(config.finalPrepareTicks, defaults.finalPrepareTicks);
        config.finalLandingRadius = positiveDouble(config.finalLandingRadius, defaults.finalLandingRadius);
        config.finalLandingDamage = nonNegativeDouble(config.finalLandingDamage, defaults.finalLandingDamage);
        config.finalTelegraphColor = rgbColor(config.finalTelegraphColor, defaults.finalTelegraphColor);
        config.finalShockwaveRadius = positiveDouble(config.finalShockwaveRadius, defaults.finalShockwaveRadius);
        config.finalFallingBlockCount = nonNegative(config.finalFallingBlockCount, defaults.finalFallingBlockCount);
        config.finalFallingBlockLifetime = positive(config.finalFallingBlockLifetime, defaults.finalFallingBlockLifetime);
        config.finalScreenShakeRadius = positiveDouble(config.finalScreenShakeRadius, defaults.finalScreenShakeRadius);
        config.finalScreenShakeTicks = nonNegative(config.finalScreenShakeTicks, defaults.finalScreenShakeTicks);
        config.postLandingWarningTicks = nonNegative(config.postLandingWarningTicks, defaults.postLandingWarningTicks);
        config.groundA2DelayTicks = positive(config.groundA2DelayTicks, defaults.groundA2DelayTicks);
        config.comboA2ToComboCDelayTicks = positive(config.comboA2ToComboCDelayTicks, defaults.comboA2ToComboCDelayTicks);
        config.comboCSheatheFallbackTicks = positive(config.comboCSheatheFallbackTicks, defaults.comboCSheatheFallbackTicks);
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks, defaults.preSheatheVulnerableTicks);

        if (isBlank(config.chargeCombo)) {
            config.chargeCombo = defaults.chargeCombo;
        }
        if (isBlank(config.rapidSlashCombo)) {
            config.rapidSlashCombo = defaults.rapidSlashCombo;
        }
        if (isBlank(config.risingStarCombo)) {
            config.risingStarCombo = defaults.risingStarCombo;
        }
        if (isBlank(config.aerialRaveA1Combo)) {
            config.aerialRaveA1Combo = defaults.aerialRaveA1Combo;
        }
        if (isBlank(config.aerialRaveA2Combo)) {
            config.aerialRaveA2Combo = defaults.aerialRaveA2Combo;
        }
        if (isBlank(config.finalPrepareCombo)) {
            config.finalPrepareCombo = defaults.finalPrepareCombo;
        }
        if (isBlank(config.groundA1Combo)) {
            config.groundA1Combo = defaults.groundA1Combo;
        }
        if (isBlank(config.groundA2Combo)) {
            config.groundA2Combo = defaults.groundA2Combo;
        }
        if (isBlank(config.comboCCombo)) {
            config.comboCCombo = defaults.comboCCombo;
        }
        if (config.comboCSheatheComboIds == null || config.comboCSheatheComboIds.isEmpty()) {
            config.comboCSheatheComboIds = defaults.comboCSheatheComboIds;
        }
        config.comboCSheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        return config;
    }

    private static Combo5 sanitize(Combo5 config) {
        Combo5 defaults = Combo5.defaults();
        config.backTeleportDistance = positiveDouble(config.backTeleportDistance, defaults.backTeleportDistance);
        config.backTeleportAfterimageCount = nonNegative(config.backTeleportAfterimageCount, defaults.backTeleportAfterimageCount);
        config.chargeTicks = positive(config.chargeTicks, defaults.chargeTicks);
        config.upperHitTick = nonNegative(config.upperHitTick, defaults.upperHitTick);
        config.upperMissToFollowupDelayTicks = nonNegative(config.upperMissToFollowupDelayTicks, defaults.upperMissToFollowupDelayTicks);
        config.upperDamage = nonNegativeDouble(config.upperDamage, defaults.upperDamage);
        config.upperSlashSize = positiveDouble(config.upperSlashSize, defaults.upperSlashSize);
        config.upperHitRange = positiveDouble(config.upperHitRange, defaults.upperHitRange);
        config.upperHitAngleDegrees = positiveDouble(config.upperHitAngleDegrees, defaults.upperHitAngleDegrees);
        config.upperHitHeightTolerance = positiveDouble(config.upperHitHeightTolerance, defaults.upperHitHeightTolerance);
        config.grabLiftHeight = positiveDouble(config.grabLiftHeight, defaults.grabLiftHeight);
        config.grabLiftTicks = positive(config.grabLiftTicks, defaults.grabLiftTicks);
        config.grabAnchorLifetimeTicks = positive(config.grabAnchorLifetimeTicks, defaults.grabAnchorLifetimeTicks);
        config.upperLaunchVertical = nonNegativeDouble(config.upperLaunchVertical, defaults.upperLaunchVertical);
        config.flurryStartDelayTicks = nonNegative(config.flurryStartDelayTicks, defaults.flurryStartDelayTicks);
        config.flurryDistance = positiveDouble(config.flurryDistance, defaults.flurryDistance);
        config.comboBAfterTeleportDelayTicks = nonNegative(config.comboBAfterTeleportDelayTicks, defaults.comboBAfterTeleportDelayTicks);
        config.comboBIntervalTicks = positive(config.comboBIntervalTicks, defaults.comboBIntervalTicks);
        config.comboBHitDelayTicks = nonNegative(config.comboBHitDelayTicks, defaults.comboBHitDelayTicks);
        config.comboBFinalHitDelayTicks = nonNegative(config.comboBFinalHitDelayTicks, defaults.comboBFinalHitDelayTicks);
        config.comboBIntervalTicks = Math.max(config.comboBHitDelayTicks + 1, config.comboBIntervalTicks);
        config.comboBDamage = nonNegativeDouble(config.comboBDamage, defaults.comboBDamage);
        config.comboBSlashSize = positiveDouble(config.comboBSlashSize, defaults.comboBSlashSize);
        config.comboBHitRange = positiveDouble(config.comboBHitRange, defaults.comboBHitRange);
        config.comboBHitAngleDegrees = positiveDouble(config.comboBHitAngleDegrees, defaults.comboBHitAngleDegrees);
        config.comboBHitHeightTolerance = positiveDouble(config.comboBHitHeightTolerance, defaults.comboBHitHeightTolerance);
        config.finalHitDamage = nonNegativeDouble(config.finalHitDamage, defaults.finalHitDamage);
        config.finalHitSlashSize = positiveDouble(config.finalHitSlashSize, defaults.finalHitSlashSize);
        config.finalLaunchHorizontal = nonNegativeDouble(config.finalLaunchHorizontal, defaults.finalLaunchHorizontal);
        config.finalLaunchDownward = nonNegativeDouble(config.finalLaunchDownward, defaults.finalLaunchDownward);
        config.slamStartDelayTicks = nonNegative(config.slamStartDelayTicks, defaults.slamStartDelayTicks);
        config.slamAirHeight = positiveDouble(config.slamAirHeight, defaults.slamAirHeight);
        config.slamTeleportAfterimageCount = nonNegative(config.slamTeleportAfterimageCount, defaults.slamTeleportAfterimageCount);
        config.slamPrepareTicks = positive(config.slamPrepareTicks, defaults.slamPrepareTicks);
        config.slamRadius = positiveDouble(config.slamRadius, defaults.slamRadius);
        config.slamDamage = nonNegativeDouble(config.slamDamage, defaults.slamDamage);
        config.slamTelegraphColor = rgbColor(config.slamTelegraphColor, defaults.slamTelegraphColor);
        config.slamShockwaveRadius = positiveDouble(config.slamShockwaveRadius, defaults.slamShockwaveRadius);
        config.slamFallingBlockCount = nonNegative(config.slamFallingBlockCount, defaults.slamFallingBlockCount);
        config.slamFallingBlockLifetime = positive(config.slamFallingBlockLifetime, defaults.slamFallingBlockLifetime);
        config.slamScreenShakeRadius = positiveDouble(config.slamScreenShakeRadius, defaults.slamScreenShakeRadius);
        config.slamScreenShakeTicks = nonNegative(config.slamScreenShakeTicks, defaults.slamScreenShakeTicks);
        config.slamToFollowupDelayTicks = nonNegative(config.slamToFollowupDelayTicks, defaults.slamToFollowupDelayTicks);
        config.followupPrepareTicks = nonNegative(config.followupPrepareTicks, defaults.followupPrepareTicks);
        config.followupA1Tick = nonNegative(config.followupA1Tick, defaults.followupA1Tick);
        config.followupA2Tick = nonNegative(config.followupA2Tick, defaults.followupA2Tick);
        config.followupA3Tick = nonNegative(config.followupA3Tick, defaults.followupA3Tick);
        config.followupA4Tick = nonNegative(config.followupA4Tick, defaults.followupA4Tick);
        config.circlePrepareDelayTicks = nonNegative(config.circlePrepareDelayTicks, defaults.circlePrepareDelayTicks);
        config.circlePrepareTicks = positive(config.circlePrepareTicks, defaults.circlePrepareTicks);
        config.circleSlashDashDistance = nonNegativeDouble(config.circleSlashDashDistance, defaults.circleSlashDashDistance);
        config.circleSlashDashTicks = positive(config.circleSlashDashTicks, defaults.circleSlashDashTicks);
        config.circleSlashDamage = nonNegativeDouble(config.circleSlashDamage, defaults.circleSlashDamage);
        config.circleSlashHitRadius = positiveDouble(config.circleSlashHitRadius, defaults.circleSlashHitRadius);
        config.circleSlashHitHeightTolerance = positiveDouble(config.circleSlashHitHeightTolerance, defaults.circleSlashHitHeightTolerance);
        config.circleSlashFirstHitDelayTicks = nonNegative(config.circleSlashFirstHitDelayTicks, defaults.circleSlashFirstHitDelayTicks);
        config.circleSlashSecondHitDelayTicks = nonNegative(config.circleSlashSecondHitDelayTicks, defaults.circleSlashSecondHitDelayTicks);
        config.circleDriveCount = positive(config.circleDriveCount, defaults.circleDriveCount);
        config.circleDriveSize = positiveDouble(config.circleDriveSize, defaults.circleDriveSize);
        config.circleDriveHitboxSize = positiveDouble(config.circleDriveHitboxSize, defaults.circleDriveHitboxSize);
        config.circleDriveSpeed = nonNegativeDouble(config.circleDriveSpeed, defaults.circleDriveSpeed);
        config.circleDriveLifetime = positive(config.circleDriveLifetime, defaults.circleDriveLifetime);
        config.circleDriveDamage = nonNegativeDouble(config.circleDriveDamage, defaults.circleDriveDamage);
        config.circleDriveYOffset = nonNegativeDouble(config.circleDriveYOffset, defaults.circleDriveYOffset);
        config.circleToRisingDelayTicks = nonNegative(config.circleToRisingDelayTicks, defaults.circleToRisingDelayTicks);
        config.risingSecondHitTick = nonNegative(config.risingSecondHitTick, defaults.risingSecondHitTick);
        config.risingStarDamage = nonNegativeDouble(config.risingStarDamage, defaults.risingStarDamage);
        config.risingStarHitRange = positiveDouble(config.risingStarHitRange, defaults.risingStarHitRange);
        config.risingStarHitAngleDegrees = positiveDouble(config.risingStarHitAngleDegrees, defaults.risingStarHitAngleDegrees);
        config.risingStarHeightTolerance = positiveDouble(config.risingStarHeightTolerance, defaults.risingStarHeightTolerance);
        config.risingSlashSize = positiveDouble(config.risingSlashSize, defaults.risingSlashSize);
        config.risingStarFacingTicks = positive(config.risingStarFacingTicks, defaults.risingStarFacingTicks);
        config.risingBackstepHorizontal = nonNegativeDouble(config.risingBackstepHorizontal, defaults.risingBackstepHorizontal);
        config.risingBackstepVertical = nonNegativeDouble(config.risingBackstepVertical, defaults.risingBackstepVertical);
        config.risingBackstepDistance = nonNegativeDouble(config.risingBackstepDistance, defaults.risingBackstepDistance);
        config.risingBackstepHeight = nonNegativeDouble(config.risingBackstepHeight, defaults.risingBackstepHeight);
        config.risingBackstepTicks = positive(config.risingBackstepTicks, defaults.risingBackstepTicks);
        config.phantomSwordCount = Math.min(32, nonNegative(config.phantomSwordCount, defaults.phantomSwordCount));
        config.phantomSwordWarmupTicks = Math.min(100, nonNegative(config.phantomSwordWarmupTicks, defaults.phantomSwordWarmupTicks));
        config.phantomSwordWarmupRandomTicks = Math.min(100, nonNegative(config.phantomSwordWarmupRandomTicks, defaults.phantomSwordWarmupRandomTicks));
        config.phantomSwordSpeed = Math.min(4.0D, nonNegativeDouble(config.phantomSwordSpeed, defaults.phantomSwordSpeed));
        config.phantomSwordLifetime = Math.min(100, positive(config.phantomSwordLifetime, defaults.phantomSwordLifetime));
        config.phantomSwordDamage = nonNegativeDouble(config.phantomSwordDamage, defaults.phantomSwordDamage);
        config.phantomSwordHitboxSize = Math.min(4.0D, positiveDouble(config.phantomSwordHitboxSize, defaults.phantomSwordHitboxSize));
        config.phantomSwordTargetRange = Math.min(64.0D, positiveDouble(config.phantomSwordTargetRange, defaults.phantomSwordTargetRange));
        config.phantomSwordVisualScale = Math.min(4.0D, positiveDouble(config.phantomSwordVisualScale, defaults.phantomSwordVisualScale));
        config.phantomSwordGrowTicks = Math.min(40, nonNegative(config.phantomSwordGrowTicks, defaults.phantomSwordGrowTicks));
        config.risingStarSheatheFallbackTicks = positive(config.risingStarSheatheFallbackTicks, defaults.risingStarSheatheFallbackTicks);
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks, defaults.preSheatheVulnerableTicks);

        if (isBlank(config.chargeCombo)) {
            config.chargeCombo = defaults.chargeCombo;
        }
        if (isBlank(config.upperSlashCombo)) {
            config.upperSlashCombo = defaults.upperSlashCombo;
        }
        if (isBlank(config.comboBPrepareCombo)) {
            config.comboBPrepareCombo = defaults.comboBPrepareCombo;
        }
        if (config.comboBComboIds == null || config.comboBComboIds.isEmpty()) {
            config.comboBComboIds = defaults.comboBComboIds;
        }
        config.comboBComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.comboBComboIds.isEmpty()) {
            config.comboBComboIds = defaults.comboBComboIds;
        }
        if (isBlank(config.slamPrepareCombo)) {
            config.slamPrepareCombo = defaults.slamPrepareCombo;
        }
        if (isBlank(config.followupA1Combo)) {
            config.followupA1Combo = defaults.followupA1Combo;
        }
        if (isBlank(config.followupA2Combo)) {
            config.followupA2Combo = defaults.followupA2Combo;
        }
        if (isBlank(config.followupA3Combo)) {
            config.followupA3Combo = defaults.followupA3Combo;
        }
        if (isBlank(config.followupA4Combo)) {
            config.followupA4Combo = defaults.followupA4Combo;
        }
        if (isBlank(config.circlePrepareCombo)) {
            config.circlePrepareCombo = defaults.circlePrepareCombo;
        }
        if (isBlank(config.circleSlashCombo)) {
            config.circleSlashCombo = defaults.circleSlashCombo;
        }
        if (isBlank(config.risingStarCombo)) {
            config.risingStarCombo = defaults.risingStarCombo;
        }
        if (config.risingStarSheatheComboIds == null || config.risingStarSheatheComboIds.isEmpty()) {
            config.risingStarSheatheComboIds = defaults.risingStarSheatheComboIds;
        }
        config.risingStarSheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.risingStarSheatheComboIds.isEmpty()) {
            config.risingStarSheatheComboIds = defaults.risingStarSheatheComboIds;
        }
        return config;
    }

    private static ComboFuture sanitize(ComboFuture config) {
        ComboFuture defaults = ComboFuture.defaults();
        config.takeoffHeight = boundedDouble(config.takeoffHeight, defaults.takeoffHeight, 0.0D, 8.0D);
        config.fadeTicks = Math.min(80, positive(config.fadeTicks, defaults.fadeTicks));
        config.takeoffShockwaveRadius = boundedDouble(config.takeoffShockwaveRadius,
                defaults.takeoffShockwaveRadius, 0.0D, 64.0D);
        config.takeoffShockwaveDurationTicks = Math.min(40,
                nonNegative(config.takeoffShockwaveDurationTicks, defaults.takeoffShockwaveDurationTicks));
        config.redBarrierOpenTicks = Math.min(100, positive(config.redBarrierOpenTicks, defaults.redBarrierOpenTicks));
        config.redBarrierCloseTicks = Math.min(100, positive(config.redBarrierCloseTicks, defaults.redBarrierCloseTicks));
        config.redBarrierShockScale = boundedDouble(config.redBarrierShockScale, defaults.redBarrierShockScale,
                0.0D, 4.0D);
        config.redBarrierShockStrength = boundedDouble(config.redBarrierShockStrength,
                defaults.redBarrierShockStrength, 0.0D, 8.0D);
        config.redBarrierStrength = normalizedDouble(config.redBarrierStrength, defaults.redBarrierStrength);
        config.shadowSpawnDistance = boundedDouble(config.shadowSpawnDistance, defaults.shadowSpawnDistance,
                0.5D, 12.0D);
        config.shadowFanDegrees = boundedDouble(config.shadowFanDegrees, defaults.shadowFanDegrees,
                0.0D, 120.0D);
        config.shadowYOffset = boundedDouble(config.shadowYOffset, defaults.shadowYOffset, -4.0D, 8.0D);
        config.shadowAlpha = normalizedDouble(config.shadowAlpha, defaults.shadowAlpha);
        config.shadowMaxLifetimeTicks = Math.min(400,
                positive(config.shadowMaxLifetimeTicks, defaults.shadowMaxLifetimeTicks));
        config.shadowPrepareTicks = Math.min(100, positive(config.shadowPrepareTicks, defaults.shadowPrepareTicks));
        config.shadowDeflectWindowTicks = Math.min(config.shadowPrepareTicks,
                nonNegative(config.shadowDeflectWindowTicks, defaults.shadowDeflectWindowTicks));
        config.shadowWarningRadius = boundedDouble(config.shadowWarningRadius,
                defaults.shadowWarningRadius, 0.0D, 16.0D);
        config.shadowWarningHeight = boundedDouble(config.shadowWarningHeight,
                defaults.shadowWarningHeight, 0.0D, 9.0D);
        config.shadowDashTicks = Math.min(40, nonNegative(config.shadowDashTicks, defaults.shadowDashTicks));
        config.shadowDashStopDistance = boundedDouble(config.shadowDashStopDistance,
                defaults.shadowDashStopDistance, 0.0D, 8.0D);
        config.shadowPostAttackTicks = Math.min(80,
                nonNegative(config.shadowPostAttackTicks, defaults.shadowPostAttackTicks));
        config.interRoundShockCount = Math.min(12, nonNegative(config.interRoundShockCount,
                defaults.interRoundShockCount));
        config.interRoundShockIntervalTicks = Math.min(40, positive(config.interRoundShockIntervalTicks,
                defaults.interRoundShockIntervalTicks));
        config.interRoundDelayTicks = Math.min(100,
                nonNegative(config.interRoundDelayTicks, defaults.interRoundDelayTicks));
        config.secondRoundPunishDamage = nonNegativeDouble(config.secondRoundPunishDamage,
                defaults.secondRoundPunishDamage);
        config.secondRoundPunishKnockbackHorizontal = nonNegativeDouble(config.secondRoundPunishKnockbackHorizontal,
                defaults.secondRoundPunishKnockbackHorizontal);
        config.secondRoundPunishKnockbackVertical = nonNegativeDouble(config.secondRoundPunishKnockbackVertical,
                defaults.secondRoundPunishKnockbackVertical);
        config.finalTeleportDistance = boundedDouble(config.finalTeleportDistance,
                defaults.finalTeleportDistance, 0.5D, 16.0D);
        config.finalSlashRadius = boundedDouble(config.finalSlashRadius, defaults.finalSlashRadius, 1.0D, 64.0D);
        config.finalSlashDamage = nonNegativeDouble(config.finalSlashDamage, defaults.finalSlashDamage);
        config.finalSlashExplosionFallbackTicks = Math.min(120,
                positive(config.finalSlashExplosionFallbackTicks, defaults.finalSlashExplosionFallbackTicks));
        config.finalFinishDelayTicks = Math.min(120,
                nonNegative(config.finalFinishDelayTicks, defaults.finalFinishDelayTicks));
        config.futureTipDurationTicks = Math.min(400,
                positive(config.futureTipDurationTicks, defaults.futureTipDurationTicks));
        config.dimensionSlashParticleYOffset = boundedDouble(config.dimensionSlashParticleYOffset,
                defaults.dimensionSlashParticleYOffset, -4.0D, 8.0D);
        config.dimensionSlashEffectRangeScale = boundedDouble(config.dimensionSlashEffectRangeScale,
                defaults.dimensionSlashEffectRangeScale, 0.1D, 4.0D);
        config.dimensionSlashFineLineCount = Math.min(128,
                nonNegative(config.dimensionSlashFineLineCount, defaults.dimensionSlashFineLineCount));
        config.dimensionSlashHeroLineCount = Math.min(64,
                nonNegative(config.dimensionSlashHeroLineCount, defaults.dimensionSlashHeroLineCount));
        config.fallbackJudgementCutLifetime = Math.min(120,
                positive(config.fallbackJudgementCutLifetime, defaults.fallbackJudgementCutLifetime));
        config.fallbackJudgementCutColor = rgbColor(config.fallbackJudgementCutColor,
                defaults.fallbackJudgementCutColor);
        config.fallbackJudgementCutScale = positiveDouble(config.fallbackJudgementCutScale,
                defaults.fallbackJudgementCutScale);
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);

        if (isBlank(config.shadowChargeCombo)) {
            config.shadowChargeCombo = defaults.shadowChargeCombo;
        }
        if (isBlank(config.finalCombo)) {
            config.finalCombo = defaults.finalCombo;
        }
        if (config.shadowAttackCombos == null || config.shadowAttackCombos.size() != 5) {
            config.shadowAttackCombos = new ArrayList<>(defaults.shadowAttackCombos);
        }
        config.shadowAttackCombos.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.shadowAttackCombos.size() != 5) {
            config.shadowAttackCombos = new ArrayList<>(defaults.shadowAttackCombos);
        }
        if (config.finalSheatheComboIds == null || config.finalSheatheComboIds.isEmpty()) {
            config.finalSheatheComboIds = new ArrayList<>(defaults.finalSheatheComboIds);
        }
        config.finalSheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.finalSheatheComboIds.isEmpty()) {
            config.finalSheatheComboIds = new ArrayList<>(defaults.finalSheatheComboIds);
        }
        if (config.hitEventOverrides == null) {
            config.hitEventOverrides = new LinkedHashMap<>();
        }
        config.hitEventOverrides.entrySet().removeIf(entry -> isBlank(entry.getKey()));
        config.hitEventOverrides.replaceAll((key, events) -> sanitizeHitTemplates(events));
        config.hitEventOverrides.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        return config;
    }

    private static ComboSword sanitize(ComboSword config) {
        ComboSword defaults = ComboSword.defaults();
        config.takeoffHeight = boundedDouble(config.takeoffHeight, defaults.takeoffHeight, 0.0D, 80.0D);
        config.fadeTicks = Math.min(80, positive(config.fadeTicks, defaults.fadeTicks));
        config.takeoffShockwaveRadius = boundedDouble(config.takeoffShockwaveRadius,
                defaults.takeoffShockwaveRadius, 0.0D, 64.0D);
        config.takeoffShockwaveDurationTicks = Math.min(40,
                nonNegative(config.takeoffShockwaveDurationTicks, defaults.takeoffShockwaveDurationTicks));
        config.outerSwordCount = Math.min(96, positive(config.outerSwordCount, defaults.outerSwordCount));
        config.outerRadiusStart = boundedDouble(config.outerRadiusStart, defaults.outerRadiusStart, 0.0D, 32.0D);
        config.outerRadiusEnd = positiveDouble(config.outerRadiusEnd, defaults.outerRadiusEnd);
        config.outerExpandTicks = Math.min(80, positive(config.outerExpandTicks, defaults.outerExpandTicks));
        config.outerYOffset = boundedDouble(config.outerYOffset, defaults.outerYOffset, 0.0D, 8.0D);
        config.outerAimYOffset = boundedDouble(config.outerAimYOffset, defaults.outerAimYOffset, 0.0D, 8.0D);
        config.outerRotationDegreesPerSecond = boundedDouble(config.outerRotationDegreesPerSecond,
                defaults.outerRotationDegreesPerSecond, 0.0D, 360.0D);
        config.outerLaunchSpeed = boundedDouble(config.outerLaunchSpeed, defaults.outerLaunchSpeed, 0.0D, 16.0D);
        config.outerLaunchLifetimeTicks = Math.min(100,
                positive(config.outerLaunchLifetimeTicks, defaults.outerLaunchLifetimeTicks));
        config.outerVisualScale = positiveDouble(config.outerVisualScale, defaults.outerVisualScale);
        config.downRing1Count = Math.min(96, positive(config.downRing1Count, defaults.downRing1Count));
        config.downRing1Radius = positiveDouble(config.downRing1Radius, defaults.downRing1Radius);
        config.downRing1YOffset = positiveDouble(config.downRing1YOffset, defaults.downRing1YOffset);
        config.downRing1RotationDegreesPerSecond = boundedDouble(config.downRing1RotationDegreesPerSecond,
                defaults.downRing1RotationDegreesPerSecond, 0.0D, 360.0D);
        config.downRing2Count = Math.min(96, positive(config.downRing2Count, defaults.downRing2Count));
        config.downRing2Radius = positiveDouble(config.downRing2Radius, defaults.downRing2Radius);
        config.downRing2YOffset = positiveDouble(config.downRing2YOffset, defaults.downRing2YOffset);
        config.downRing2RotationDegreesPerSecond = boundedDouble(config.downRing2RotationDegreesPerSecond,
                defaults.downRing2RotationDegreesPerSecond, 0.0D, 360.0D);
        config.downRing3Count = Math.min(96, positive(config.downRing3Count, defaults.downRing3Count));
        config.downRing3Radius = positiveDouble(config.downRing3Radius, defaults.downRing3Radius);
        config.downRing3YOffset = positiveDouble(config.downRing3YOffset, defaults.downRing3YOffset);
        config.downRing3RotationDegreesPerSecond = boundedDouble(config.downRing3RotationDegreesPerSecond,
                defaults.downRing3RotationDegreesPerSecond, 0.0D, 360.0D);
        config.downRingStartYOffset = boundedDouble(config.downRingStartYOffset,
                defaults.downRingStartYOffset, -32.0D, 32.0D);
        config.downRingRiseTicks = Math.min(80, positive(config.downRingRiseTicks, defaults.downRingRiseTicks));
        config.downRingFadeInTicks = Math.min(40,
                nonNegative(config.downRingFadeInTicks, defaults.downRingFadeInTicks));
        config.downRingHoldTicks = Math.min(200, positive(config.downRingHoldTicks, defaults.downRingHoldTicks));
        config.downRingDropSpeed = boundedDouble(config.downRingDropSpeed, defaults.downRingDropSpeed, 0.1D, 16.0D);
        config.downRingDropTicks = Math.min(80, positive(config.downRingDropTicks, defaults.downRingDropTicks));
        config.downRingDropDelayAfterOuterLaunchTicks = Math.min(80,
                nonNegative(config.downRingDropDelayAfterOuterLaunchTicks,
                        defaults.downRingDropDelayAfterOuterLaunchTicks));
        config.downRingDropIntervalTicks = Math.min(80,
                nonNegative(config.downRingDropIntervalTicks, defaults.downRingDropIntervalTicks));
        config.downRingDamage = nonNegativeDouble(config.downRingDamage, defaults.downRingDamage);
        config.downRingDamageRadius = positiveDouble(config.downRingDamageRadius, defaults.downRingDamageRadius);
        config.downRingRoarTicks = Math.min(40, positive(config.downRingRoarTicks, defaults.downRingRoarTicks));
        config.downRingFadeTicks = Math.min(80, positive(config.downRingFadeTicks, defaults.downRingFadeTicks));
        config.downRingVisualScale = positiveDouble(config.downRingVisualScale, defaults.downRingVisualScale);
        config.anchorWarningRadius = positiveDouble(config.anchorWarningRadius, defaults.anchorWarningRadius);
        config.anchorWarningTicks = Math.min(80, positive(config.anchorWarningTicks, defaults.anchorWarningTicks));
        config.anchorWarningDamage = nonNegativeDouble(config.anchorWarningDamage, defaults.anchorWarningDamage);
        config.anchorWarningHitHeight = boundedDouble(config.anchorWarningHitHeight,
                defaults.anchorWarningHitHeight, 0.05D, 4.0D);
        config.finalTeleportDistance = boundedDouble(config.finalTeleportDistance,
                defaults.finalTeleportDistance, 0.0D, 16.0D);
        config.finalTeleportHeight = boundedDouble(config.finalTeleportHeight,
                defaults.finalTeleportHeight, 0.0D, 80.0D);
        config.giantSwordYOffset = boundedDouble(config.giantSwordYOffset,
                defaults.giantSwordYOffset, 1.0D, 128.0D);
        config.giantSwordCount = Math.min(5, positive(config.giantSwordCount, defaults.giantSwordCount));
        config.giantSwordSideSpacing = boundedDouble(config.giantSwordSideSpacing,
                defaults.giantSwordSideSpacing, 0.0D, 32.0D);
        config.giantSwordLandingSideSpacing = boundedDouble(config.giantSwordLandingSideSpacing,
                defaults.giantSwordLandingSideSpacing, 0.0D, 32.0D);
        config.giantSwordGrowTicks = Math.min(80, positive(config.giantSwordGrowTicks,
                defaults.giantSwordGrowTicks));
        config.giantSwordScaleStart = positiveDouble(config.giantSwordScaleStart,
                defaults.giantSwordScaleStart);
        config.giantSwordScaleEnd = positiveDouble(config.giantSwordScaleEnd,
                defaults.giantSwordScaleEnd);
        config.giantSwordFallDelayAfterB4Ticks = Math.min(80,
                nonNegative(config.giantSwordFallDelayAfterB4Ticks, defaults.giantSwordFallDelayAfterB4Ticks));
        config.giantSwordFallTicks = Math.min(80, positive(config.giantSwordFallTicks,
                defaults.giantSwordFallTicks));
        config.giantSwordFadeTicks = Math.min(80, positive(config.giantSwordFadeTicks,
                defaults.giantSwordFadeTicks));
        config.giantSwordColor = rgbColor(config.giantSwordColor, defaults.giantSwordColor);
        config.finalWarningRadius = positiveDouble(config.finalWarningRadius, defaults.finalWarningRadius);
        config.finalWarningTicks = Math.min(100, positive(config.finalWarningTicks, defaults.finalWarningTicks));
        config.finalSlamDamage = nonNegativeDouble(config.finalSlamDamage, defaults.finalSlamDamage);
        config.finalSecondWarningRadius = positiveDouble(config.finalSecondWarningRadius,
                defaults.finalSecondWarningRadius);
        config.finalSecondWarningTicks = Math.min(100,
                positive(config.finalSecondWarningTicks, defaults.finalSecondWarningTicks));
        config.finalSecondExplosionDamage = nonNegativeDouble(config.finalSecondExplosionDamage,
                defaults.finalSecondExplosionDamage);
        config.finalExplosionBurstScale = positiveDouble(config.finalExplosionBurstScale,
                defaults.finalExplosionBurstScale);
        config.finalExplosionBurstLifetime = Math.min(100,
                positive(config.finalExplosionBurstLifetime, defaults.finalExplosionBurstLifetime));
        int minimumFinishAfterB4Ticks = config.giantSwordFallDelayAfterB4Ticks + config.giantSwordFallTicks
                + config.finalSecondWarningTicks;
        config.finishAfterB4Ticks = Math.max(minimumFinishAfterB4Ticks,
                Math.min(120, positive(config.finishAfterB4Ticks, defaults.finishAfterB4Ticks)));
        config.finalSlamShockwaveRadius = positiveDouble(config.finalSlamShockwaveRadius,
                defaults.finalSlamShockwaveRadius);
        config.finalFallingBlockCount = Math.min(512,
                nonNegative(config.finalFallingBlockCount, defaults.finalFallingBlockCount));
        config.finalFallingBlockLifetime = Math.min(80,
                positive(config.finalFallingBlockLifetime, defaults.finalFallingBlockLifetime));
        config.finalScreenShakeRadius = positiveDouble(config.finalScreenShakeRadius,
                defaults.finalScreenShakeRadius);
        config.finalScreenShakeTicks = Math.min(80,
                nonNegative(config.finalScreenShakeTicks, defaults.finalScreenShakeTicks));
        config.finalScreenShakeIntensity = boundedDouble(config.finalScreenShakeIntensity,
                defaults.finalScreenShakeIntensity, 0.0D, 4.0D);
        config.effectRange = positiveDouble(config.effectRange, defaults.effectRange);
        config.shakeAmplitude = nonNegativeDouble(config.shakeAmplitude, defaults.shakeAmplitude);
        config.shakeFrequency = nonNegativeDouble(config.shakeFrequency, defaults.shakeFrequency);
        config.shakeTicks = Math.min(80, nonNegative(config.shakeTicks, defaults.shakeTicks));
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);
        if (isBlank(config.aerialRaveB3Combo)) {
            config.aerialRaveB3Combo = defaults.aerialRaveB3Combo;
        }
        if (isBlank(config.aerialRaveB4Combo)) {
            config.aerialRaveB4Combo = defaults.aerialRaveB4Combo;
        }
        return config;
    }

    private static ComboFly sanitize(ComboFly config) {
        ComboFly defaults = ComboFly.defaults();
        config.flightHeight = positiveDouble(config.flightHeight, defaults.flightHeight);
        config.unfoldTicks = positive(config.unfoldTicks, defaults.unfoldTicks);
        config.takeoffAfterimageCount = nonNegative(config.takeoffAfterimageCount, defaults.takeoffAfterimageCount);
        config.takeoffShockwaveRadius = boundedDouble(config.takeoffShockwaveRadius,
                defaults.takeoffShockwaveRadius, 0.0D, 64.0D);
        config.takeoffShockwaveDurationTicks = Math.min(40,
                nonNegative(config.takeoffShockwaveDurationTicks, defaults.takeoffShockwaveDurationTicks));
        config.centerStarYOffset = boundedDouble(config.centerStarYOffset, defaults.centerStarYOffset,
                -3.0D, 3.0D);
        config.centerStarRotationDegreesPerTick = boundedDouble(config.centerStarRotationDegreesPerTick,
                defaults.centerStarRotationDegreesPerTick, 0.0D, 60.0D);
        config.diveRounds = Math.max(1, positive(config.diveRounds, defaults.diveRounds));
        config.diveTicks = positive(config.diveTicks, defaults.diveTicks);
        config.diveOvershootDistance = nonNegativeDouble(config.diveOvershootDistance, defaults.diveOvershootDistance);
        config.diveTargetYOffset = boundedDouble(config.diveTargetYOffset,
                defaults.diveTargetYOffset, -16.0D, 3.0D);
        config.diveTrackMaxTicks = Math.min(100, positive(config.diveTrackMaxTicks, defaults.diveTrackMaxTicks));
        config.diveTrackSpeed = positiveDouble(config.diveTrackSpeed, defaults.diveTrackSpeed);
        config.diveTrackTurnDegreesPerTick = Math.min(45.0D,
                positiveDouble(config.diveTrackTurnDegreesPerTick, defaults.diveTrackTurnDegreesPerTick));
        config.diveTrackSuccessDistance = positiveDouble(config.diveTrackSuccessDistance,
                defaults.diveTrackSuccessDistance);
        config.diveTrackSuccessHeightTolerance = Math.min(8.0D,
                positiveDouble(config.diveTrackSuccessHeightTolerance, defaults.diveTrackSuccessHeightTolerance));
        config.diveTrackHeightDistance = positiveDouble(config.diveTrackHeightDistance,
                defaults.diveTrackHeightDistance);
        config.diveDamage = nonNegativeDouble(config.diveDamage, defaults.diveDamage);
        config.diveKnockbackHorizontal = nonNegativeDouble(config.diveKnockbackHorizontal,
                defaults.diveKnockbackHorizontal);
        config.diveKnockbackVertical = nonNegativeDouble(config.diveKnockbackVertical,
                defaults.diveKnockbackVertical);
        config.diveHitRadius = positiveDouble(config.diveHitRadius, defaults.diveHitRadius);
        config.damageCooldownTicks = nonNegative(config.damageCooldownTicks, defaults.damageCooldownTicks);
        config.elytraRefreshIntervalTicks = positive(config.elytraRefreshIntervalTicks, defaults.elytraRefreshIntervalTicks);
        config.orbitSpinIntervalTicks = positive(config.orbitSpinIntervalTicks, defaults.orbitSpinIntervalTicks);
        config.orbitSpinDurationTicks = Math.min(config.orbitSpinIntervalTicks,
                nonNegative(config.orbitSpinDurationTicks, defaults.orbitSpinDurationTicks));
        config.orbitBankDegrees = Math.min(60.0D,
                nonNegativeDouble(config.orbitBankDegrees, defaults.orbitBankDegrees));
        config.returnSpeed = positiveDouble(config.returnSpeed, defaults.returnSpeed);
        config.returnAfterimageCount = nonNegative(config.returnAfterimageCount, defaults.returnAfterimageCount);
        config.orbitRadius = positiveDouble(config.orbitRadius, defaults.orbitRadius);
        config.orbitSpeed = positiveDouble(config.orbitSpeed, defaults.orbitSpeed);
        config.orbitTicks = positive(config.orbitTicks, defaults.orbitTicks);
        config.orbitStarArrowStartTick = nonNegative(config.orbitStarArrowStartTick, defaults.orbitStarArrowStartTick);
        config.orbitStarArrowEndTick = nonNegative(config.orbitStarArrowEndTick, defaults.orbitStarArrowEndTick);
        if (config.orbitStarArrowEndTick < config.orbitStarArrowStartTick) {
            config.orbitStarArrowStartTick = defaults.orbitStarArrowStartTick;
            config.orbitStarArrowEndTick = defaults.orbitStarArrowEndTick;
        }
        config.orbitStarArrowIntervalTicks = positive(config.orbitStarArrowIntervalTicks,
                defaults.orbitStarArrowIntervalTicks);
        config.orbitStarArrowCount = Math.max(1,
                positive(config.orbitStarArrowCount, defaults.orbitStarArrowCount));
        config.orbitStarArrowSpeed = positiveDouble(config.orbitStarArrowSpeed, defaults.orbitStarArrowSpeed);
        config.orbitStarArrowLifetime = positive(config.orbitStarArrowLifetime, defaults.orbitStarArrowLifetime);
        config.orbitStarArrowHomingTicks = nonNegative(config.orbitStarArrowHomingTicks,
                defaults.orbitStarArrowHomingTicks);
        config.orbitStarArrowSpreadDegrees = Math.min(90.0D,
                nonNegativeDouble(config.orbitStarArrowSpreadDegrees, defaults.orbitStarArrowSpreadDegrees));
        config.orbitStarArrowDamage = nonNegativeDouble(config.orbitStarArrowDamage, defaults.orbitStarArrowDamage);
        config.orbitStarArrowExplosionDamageRadius = boundedDouble(config.orbitStarArrowExplosionDamageRadius,
                defaults.orbitStarArrowExplosionDamageRadius, 0.0D, 16.0D);
        config.orbitStarArrowHitboxSize = positiveDouble(config.orbitStarArrowHitboxSize,
                defaults.orbitStarArrowHitboxSize);
        config.orbitStarArrowVisualScale = positiveDouble(config.orbitStarArrowVisualScale,
                defaults.orbitStarArrowVisualScale);
        config.orbitStarArrowTargetSpread = nonNegativeDouble(config.orbitStarArrowTargetSpread,
                defaults.orbitStarArrowTargetSpread);
        config.orbitStarArrowSpawnSpread = nonNegativeDouble(config.orbitStarArrowSpawnSpread,
                defaults.orbitStarArrowSpawnSpread);
        config.orbitStarArrowVerticalSpread = nonNegativeDouble(config.orbitStarArrowVerticalSpread,
                defaults.orbitStarArrowVerticalSpread);
        config.orbitStarArrowSpawnYOffset = nonNegativeDouble(config.orbitStarArrowSpawnYOffset,
                defaults.orbitStarArrowSpawnYOffset);
        config.orbitStarArrowCurveDelayMinTicks = nonNegative(config.orbitStarArrowCurveDelayMinTicks,
                defaults.orbitStarArrowCurveDelayMinTicks);
        config.orbitStarArrowCurveDelayRandomTicks = nonNegative(config.orbitStarArrowCurveDelayRandomTicks,
                defaults.orbitStarArrowCurveDelayRandomTicks);
        config.orbitStarArrowCurveTurnFactor = Math.min(1.0D,
                nonNegativeDouble(config.orbitStarArrowCurveTurnFactor, defaults.orbitStarArrowCurveTurnFactor));
        config.orbitStarArrowCurveAccelerationTicks = nonNegative(config.orbitStarArrowCurveAccelerationTicks,
                defaults.orbitStarArrowCurveAccelerationTicks);
        config.orbitStarArrowCurveTargetSpeed = positiveDouble(config.orbitStarArrowCurveTargetSpeed,
                defaults.orbitStarArrowCurveTargetSpeed);
        config.orbitStarArrowCurveLaunchForwardWeight = nonNegativeDouble(config.orbitStarArrowCurveLaunchForwardWeight,
                defaults.orbitStarArrowCurveLaunchForwardWeight);
        config.orbitStarArrowCurveLaunchSideWeight = nonNegativeDouble(config.orbitStarArrowCurveLaunchSideWeight,
                defaults.orbitStarArrowCurveLaunchSideWeight);
        config.orbitStarArrowCurveLaunchUpWeight = nonNegativeDouble(config.orbitStarArrowCurveLaunchUpWeight,
                defaults.orbitStarArrowCurveLaunchUpWeight);
        if (config.orbitStarArrowCurveLaunchForwardWeight
                + config.orbitStarArrowCurveLaunchSideWeight
                + config.orbitStarArrowCurveLaunchUpWeight < 1.0E-4D) {
            config.orbitStarArrowCurveLaunchForwardWeight = defaults.orbitStarArrowCurveLaunchForwardWeight;
            config.orbitStarArrowCurveLaunchSideWeight = defaults.orbitStarArrowCurveLaunchSideWeight;
            config.orbitStarArrowCurveLaunchUpWeight = defaults.orbitStarArrowCurveLaunchUpWeight;
        }
        config.finalClimbSpeed = positiveDouble(config.finalClimbSpeed, defaults.finalClimbSpeed);
        config.finalHeight = positiveDouble(config.finalHeight, defaults.finalHeight);
        config.finalWarningTicks = positive(config.finalWarningTicks, defaults.finalWarningTicks);
        config.finalSlamRadius = positiveDouble(config.finalSlamRadius, defaults.finalSlamRadius);
        config.finalSlamDamage = nonNegativeDouble(config.finalSlamDamage, defaults.finalSlamDamage);
        config.finalSlamLaunchVerticalVelocity = boundedDouble(config.finalSlamLaunchVerticalVelocity,
                defaults.finalSlamLaunchVerticalVelocity, 0.0D, 100.0D);
        config.finalTelegraphColor = rgbColor(config.finalTelegraphColor, defaults.finalTelegraphColor);
        config.finalShockwaveRadius = positiveDouble(config.finalShockwaveRadius, defaults.finalShockwaveRadius);
        config.finalFallingBlockCount = nonNegative(config.finalFallingBlockCount, defaults.finalFallingBlockCount);
        config.finalFallingBlockLifetime = positive(config.finalFallingBlockLifetime, defaults.finalFallingBlockLifetime);
        config.finalFallingBlockWaveCount = Math.min(12, positive(config.finalFallingBlockWaveCount,
                defaults.finalFallingBlockWaveCount));
        config.finalFallingBlockWaveIntervalTicks = Math.min(10,
                positive(config.finalFallingBlockWaveIntervalTicks, defaults.finalFallingBlockWaveIntervalTicks));
        config.finalScreenShakeRadius = positiveDouble(config.finalScreenShakeRadius, defaults.finalScreenShakeRadius);
        config.finalScreenShakeTicks = nonNegative(config.finalScreenShakeTicks, defaults.finalScreenShakeTicks);
        config.finalScreenShakeIntensity = boundedDouble(config.finalScreenShakeIntensity,
                defaults.finalScreenShakeIntensity, 0.0D, 4.0D);
        config.finalLandingSyncTicks = Math.min(40, nonNegative(config.finalLandingSyncTicks,
                defaults.finalLandingSyncTicks));
        config.finalLandingSheatheFallbackTicks = positive(config.finalLandingSheatheFallbackTicks,
                defaults.finalLandingSheatheFallbackTicks);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks,
                defaults.preSheatheVulnerableTicks);
        config.retreatDistance = nonNegativeDouble(config.retreatDistance, defaults.retreatDistance);
        if (isBlank(config.finalLandingCombo)) {
            config.finalLandingCombo = defaults.finalLandingCombo;
        }
        if (config.finalLandingSheatheComboIds == null || config.finalLandingSheatheComboIds.isEmpty()) {
            config.finalLandingSheatheComboIds = new ArrayList<>(defaults.finalLandingSheatheComboIds);
        }
        config.finalLandingSheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        if (config.finalLandingSheatheComboIds.isEmpty()) {
            config.finalLandingSheatheComboIds = new ArrayList<>(defaults.finalLandingSheatheComboIds);
        }
        return config;
    }

    private static Combo2 sanitize(Combo2 config) {
        Combo2 defaults = Combo2.defaults();
        config.spawnDistance = positiveDouble(config.spawnDistance, defaults.spawnDistance);
        config.airHeight = positiveDouble(config.airHeight, defaults.airHeight);
        config.prepareTicks = nonNegative(config.prepareTicks, defaults.prepareTicks);
        config.landingRadius = positiveDouble(config.landingRadius, defaults.landingRadius);
        config.landingDamage = nonNegativeDouble(config.landingDamage, defaults.landingDamage);
        config.groundTelegraphColor = rgbColor(config.groundTelegraphColor, defaults.groundTelegraphColor);
        config.postLandingWarningTicks = nonNegative(config.postLandingWarningTicks, defaults.postLandingWarningTicks);
        config.landingShockwaveRadius = positiveDouble(config.landingShockwaveRadius, defaults.landingShockwaveRadius);
        config.landingFallingBlockCount = nonNegative(config.landingFallingBlockCount, defaults.landingFallingBlockCount);
        config.landingFallingBlockLifetime = positive(config.landingFallingBlockLifetime, defaults.landingFallingBlockLifetime);
        config.landingScreenShakeRadius = positiveDouble(config.landingScreenShakeRadius, defaults.landingScreenShakeRadius);
        config.landingScreenShakeTicks = nonNegative(config.landingScreenShakeTicks, defaults.landingScreenShakeTicks);
        config.a1Tick = nonNegative(config.a1Tick, defaults.a1Tick);
        config.a2Tick = nonNegative(config.a2Tick, defaults.a2Tick);
        config.a3Tick = nonNegative(config.a3Tick, defaults.a3Tick);
        config.a4Tick = nonNegative(config.a4Tick, defaults.a4Tick);
        config.rapidSlashWarningTicks = nonNegative(config.rapidSlashWarningTicks, defaults.rapidSlashWarningTicks);
        config.rapidSlashTick = nonNegative(config.rapidSlashTick, defaults.rapidSlashTick);
        config.rapidSlashDashDistance = positiveDouble(config.rapidSlashDashDistance, defaults.rapidSlashDashDistance);
        config.rapidSlashDashTicks = positive(config.rapidSlashDashTicks, defaults.rapidSlashDashTicks);
        config.rapidSlashDamage = positiveDouble(config.rapidSlashDamage, defaults.rapidSlashDamage);
        config.rapidSlashHitHeightTolerance = nonNegativeDouble(config.rapidSlashHitHeightTolerance, defaults.rapidSlashHitHeightTolerance);
        config.rapidSlashHitWidth = positiveDouble(config.rapidSlashHitWidth, defaults.rapidSlashHitWidth);
        config.retreatDistance = positiveDouble(config.retreatDistance, defaults.retreatDistance);
        config.sheatheFallbackTicks = positive(config.sheatheFallbackTicks, defaults.sheatheFallbackTicks);
        config.preSheatheVulnerableTicks = nonNegative(config.preSheatheVulnerableTicks, defaults.preSheatheVulnerableTicks);

        if (isBlank(config.prepareCombo)) {
            config.prepareCombo = defaults.prepareCombo;
        }
        if (isBlank(config.a1Combo)) {
            config.a1Combo = defaults.a1Combo;
        }
        if (isBlank(config.a2Combo)) {
            config.a2Combo = defaults.a2Combo;
        }
        if (isBlank(config.a3Combo)) {
            config.a3Combo = defaults.a3Combo;
        }
        if (isBlank(config.a4Combo)) {
            config.a4Combo = defaults.a4Combo;
        }
        if (isBlank(config.rapidSlashCombo)) {
            config.rapidSlashCombo = defaults.rapidSlashCombo;
        }
        if (config.sheatheComboIds == null || config.sheatheComboIds.isEmpty()) {
            config.sheatheComboIds = defaults.sheatheComboIds;
        }
        config.sheatheComboIds.removeIf(MirrorBossSkillConfig::isBlank);
        return config;
    }

    private static List<SlashHitTemplate> sanitizeHitTemplates(List<SlashHitTemplate> events) {
        if (events == null) {
            return new ArrayList<>();
        }
        List<SlashHitTemplate> sanitized = new ArrayList<>(events);
        sanitized.removeIf(event -> event == null || event.tickOffset < 0 || event.damage < 0.0D);
        for (SlashHitTemplate event : sanitized) {
            event.slashSize = event.slashSize == null || event.slashSize <= 0.0D ? null : event.slashSize;
            event.color = event.color == null ? null : color(event.color, DEFAULT_SLASH_COLOR);
            event.hitRange = event.hitRange == null || event.hitRange <= 0.0D ? null : event.hitRange;
            event.hitAngleDegrees = event.hitAngleDegrees == null || event.hitAngleDegrees <= 0.0D ? null : event.hitAngleDegrees;
            event.hitHeightTolerance = event.hitHeightTolerance == null || event.hitHeightTolerance <= 0.0D ? null : event.hitHeightTolerance;
            event.knockbackHorizontal = event.knockbackHorizontal == null || event.knockbackHorizontal < 0.0D ? null : event.knockbackHorizontal;
            event.knockbackVertical = event.knockbackVertical == null || event.knockbackVertical < 0.0D ? null : event.knockbackVertical;
        }
        sanitized.sort(Comparator.comparingInt(event -> event.tickOffset));
        return sanitized;
    }

    private static int nonNegative(int value, int fallback) {
        return value < 0 ? fallback : value;
    }

    private static int positive(int value, int fallback) {
        return value <= 0 ? fallback : value;
    }

    private static int boundedInt(int value, int fallback, int min, int max) {
        if (value < min || value > max) {
            return fallback;
        }
        return value;
    }

    private static double positiveDouble(double value, double fallback) {
        return value <= 0.0D ? fallback : value;
    }

    private static double nonNegativeDouble(double value, double fallback) {
        return value < 0.0D ? fallback : value;
    }

    private static double boundedDouble(double value, double fallback, double min, double max) {
        if (Double.isNaN(value) || value < min) {
            return fallback;
        }
        return Math.min(value, max);
    }

    private static int color(int value, int fallback) {
        return value < 0 ? fallback : Math.min(0xFFFFFF, value);
    }

    private static int rgbColor(int value, int fallback) {
        return value == 0 ? fallback : value & 0xFFFFFF;
    }

    private static double normalizedDouble(double value, double fallback) {
        if (value < 0.0D || value > 1.0D) {
            return fallback;
        }
        return value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isValidString(Object value) {
        return value instanceof String string && !string.isBlank();
    }

    private static List<String> defaultDeathDrops() {
        return new ArrayList<>(DEFAULT_DEATH_DROPS);
    }

    private static final class SettingsSpec {
        private final ForgeConfigSpec.DoubleValue damageTakenMultiplier;
        private final ForgeConfigSpec.DoubleValue bossHealth;
        private final ForgeConfigSpec.DoubleValue armor;
        private final ForgeConfigSpec.DoubleValue damageMultiplier;
        private final ForgeConfigSpec.DoubleValue magicDamageReduction;
        private final ForgeConfigSpec.DoubleValue fixedDamageReduction;
        private final ForgeConfigSpec.DoubleValue damageCap;
        private final ForgeConfigSpec.IntValue hitInvulnerabilityTicks;
        private final ForgeConfigSpec.DoubleValue worldWillHealth;
        private final ForgeConfigSpec.IntValue deathExperience;
        private final ForgeConfigSpec.ConfigValue<List<? extends String>> deathDrops;
        private final ForgeConfigSpec.IntValue comboFutureJumpEvadeWindowTicks;
        private final ForgeConfigSpec.DoubleValue recoveryHurtDamageThresholdRatio;
        private final ForgeConfigSpec.ConfigValue<List<? extends String>> skillSelectionOrder;

        private SettingsSpec(ForgeConfigSpec.Builder builder, Settings defaults) {
            builder.push("mirror_boss");
            this.damageTakenMultiplier = builder
                    .comment("非受击恢复状态承伤倍率。")
                    .defineInRange("damageTakenMultiplier", defaults.damageTakenMultiplier, 0.0D, 1000.0D);
            this.bossHealth = builder
                    .comment("最大生命值。")
                    .defineInRange("bossHealth", defaults.maxHealth, 1.0D, 100000.0D);
            this.armor = builder
                    .comment("护甲与盔甲韧性。")
                    .defineInRange("armor", defaults.armor, 0.0D, 1000.0D);
            this.damageMultiplier = builder
                    .comment("伤害倍率。")
                    .defineInRange("damageMultiplier", defaults.damageMultiplier, 0.0D, 1000.0D);
            this.magicDamageReduction = builder
                    .comment("魔法减伤比例。")
                    .defineInRange("magicDamageReduction", defaults.magicDamageReduction, 0.0D, 1.0D);
            this.fixedDamageReduction = builder
                    .comment("常态减伤比例。")
                    .defineInRange("fixedDamageReduction", defaults.fixedDamageReduction, 0.0D, 1.0D);
            this.damageCap = builder
                    .comment("单次伤害上限，0 为不限制。")
                    .defineInRange("damageCap", defaults.damageCap, 0.0D, 100000.0D);
            this.hitInvulnerabilityTicks = builder
                    .comment("受击无敌时间（tick）。")
                    .defineInRange("hitInvulnerabilityTicks", defaults.hitInvulnerabilityTicks, 0, Integer.MAX_VALUE);
            this.worldWillHealth = builder
                    .comment("世界意志生命值。")
                    .defineInRange("worldWillHealth", defaults.worldWillHealth, 1.0D, 1000000.0D);
            this.deathExperience = builder
                    .comment("终章完成经验。")
                    .defineInRange("deathExperience", defaults.deathExperience, 0, Integer.MAX_VALUE);
            this.deathDrops = builder
                    .comment("终章完成掉落：modid:item[:数量|最小数量-最大数量]。")
                    .defineListAllowEmpty(List.of("deathDrops"), defaults.deathDrops, MirrorBossSkillConfig::isValidString);
            this.comboFutureJumpEvadeWindowTicks = builder
                    .comment("未来招式跳跃闪避窗口（tick），0 为关闭。")
                    .defineInRange("combo_future_jump_evade_window_ticks",
                            defaults.comboFutureJumpEvadeWindowTicks, 0, 10);
            this.recoveryHurtDamageThresholdRatio = builder
                    .comment("受击恢复弹反阈值（最大生命值比例）。")
                    .defineInRange("recovery_hurt_damage_threshold_ratio", defaults.recoveryHurtDamageThresholdRatio, 0.0D, 1.0D);
            this.skillSelectionOrder = builder
                    .comment("测试召唤技能池。")
                    .defineList("skill_selection_order", defaults.skillSelectionOrder, MirrorBossSkillConfig::isValidString);
            builder.pop();
        }

        private Settings toSettings() {
            Settings config = Settings.defaults();
            config.damageTakenMultiplier = this.damageTakenMultiplier.get();
            config.maxHealth = this.bossHealth.get();
            config.armor = this.armor.get();
            config.armorToughness = this.armor.get();
            config.damageMultiplier = this.damageMultiplier.get();
            config.magicDamageReduction = this.magicDamageReduction.get();
            config.fixedDamageReduction = this.fixedDamageReduction.get();
            config.damageCap = this.damageCap.get();
            config.hitInvulnerabilityTicks = this.hitInvulnerabilityTicks.get();
            config.worldWillHealth = this.worldWillHealth.get();
            config.deathExperience = this.deathExperience.get();
            config.deathDrops = new ArrayList<>(this.deathDrops.get());
            config.comboFutureJumpEvadeWindowTicks = this.comboFutureJumpEvadeWindowTicks.get();
            config.recoveryHurtDamageThresholdRatio = this.recoveryHurtDamageThresholdRatio.get();
            config.skillSelectionOrder = new ArrayList<>(this.skillSelectionOrder.get());
            return sanitize(config);
        }
    }

    public static final class Settings {
        @SerializedName("trigger_after_just_guard")
        public boolean triggerAfterJustGuard = true;

        @SerializedName("trigger_after_moving")
        public boolean triggerAfterMoving = true;

        @SerializedName("moving_trigger_min_ticks")
        public int movingTriggerMinTicks = 60;

        @SerializedName("moving_trigger_max_ticks")
        public int movingTriggerMaxTicks = 100;

        @SerializedName("moving_guard_chance_increment")
        public double movingGuardChanceIncrement = 0.4D;

        @SerializedName("debug_log")
        public boolean debugLog = false;

        @SerializedName("max_health")
        public double maxHealth = 1000.0D;

        public double armor = 10.0D;

        @SerializedName("armor_toughness")
        public double armorToughness = 10.0D;

        @SerializedName("damageMultiplier")
        public double damageMultiplier = 1.0D;

        @SerializedName("damageTakenMultiplier")
        public double damageTakenMultiplier = 0.25D;

        @SerializedName("magicDamageReduction")
        public double magicDamageReduction = 0.5D;

        @SerializedName("fixedDamageReduction")
        public double fixedDamageReduction = 0.5D;

        @SerializedName("damageCap")
        public double damageCap = 20.0D;

        @SerializedName("hitInvulnerabilityTicks")
        public int hitInvulnerabilityTicks = 10;

        @SerializedName("worldWillHealth")
        public double worldWillHealth = 500.0D;

        @SerializedName("deathExperience")
        public int deathExperience = 500000;

        @SerializedName("deathDrops")
        public List<String> deathDrops = defaultDeathDrops();

        @SerializedName("combo_future_jump_evade_window_ticks")
        public int comboFutureJumpEvadeWindowTicks = 5;

        @SerializedName("skill_selection_order")
        public List<String> skillSelectionOrder = defaultSkillSelectionOrder();

        @SerializedName("warning_enabled")
        public boolean warningEnabled = true;

        @SerializedName("warning_radius")
        public double warningRadius = 2.0D;

        @SerializedName("warning_height")
        public double warningHeight = 1.1D;

        @SerializedName("action_lock_refresh_ticks")
        public int actionLockRefreshTicks = 2;

        @SerializedName("sheathe_fallback_ticks")
        public int sheatheFallbackTicks = 76;

        @SerializedName("play_quick_sheath_sound_on_retreat")
        public boolean playQuickSheathSoundOnRetreat = true;

        @SerializedName("recovery_hurt_knockback_resistance")
        public double recoveryHurtKnockbackResistance = 0.5D;

        @SerializedName("recovery_hurt_damage_threshold_ratio")
        public double recoveryHurtDamageThresholdRatio = 0.1D;

        @SerializedName("recovery_hurt_max_ticks")
        public int recoveryHurtMaxTicks = 80;

        @SerializedName("recovery_hurt_idle_timeout_ticks")
        public int recoveryHurtIdleTimeoutTicks = 30;

        @SerializedName("recovery_hurt_animation_replay_interval_ticks")
        public int recoveryHurtAnimationReplayIntervalTicks = 6;

        @SerializedName("recovery_hurt_face_attacker_on_hit")
        public boolean recoveryHurtFaceAttackerOnHit = true;

        @SerializedName("recovery_hurt_clear_client_slashblade_animation")
        public boolean recoveryHurtClearClientSlashBladeAnimation = true;

        @SerializedName("step_target_distance")
        public double stepTargetDistance = 3.0D;

        @SerializedName("step_ticks")
        public int stepTicks = 5;

        @SerializedName("step_max_per_tick")
        public double stepMaxPerTick = 2.0D;

        @SerializedName("slash_size")
        public double slashSize = 1.0D;

        @SerializedName("double_slash_visual")
        public boolean doubleSlashVisual = true;

        @SerializedName("hit_range")
        public double hitRange = 5.0D;

        @SerializedName("hit_angle_degrees")
        public double hitAngleDegrees = 360.0D;

        @SerializedName("hit_height_tolerance")
        public double hitHeightTolerance = 5.0D;

        @SerializedName("damage_delay_ticks")
        public int damageDelayTicks = 2;

        @SerializedName("knockback_horizontal")
        public double knockbackHorizontal = 0.0D;

        @SerializedName("knockback_vertical")
        public double knockbackVertical = 0.0D;

        @SerializedName("reset_target_invulnerability")
        public boolean resetTargetInvulnerability = true;

        @SerializedName("clear_slashblade_just_guard_untouchable")
        public boolean clearSlashBladeJustGuardUntouchable = true;

        private static Settings defaults() {
            return new Settings();
        }

        public static List<String> defaultDeathDrops() {
            return new ArrayList<>(DEFAULT_DEATH_DROPS);
        }

        private static List<String> defaultSkillSelectionOrder() {
            List<String> order = new ArrayList<>();
            order.add("combo1");
            order.add("combo2");
            order.add("combo3");
            order.add("combo4");
            order.add("combo5");
            return order;
        }
    }

    public static final class Afterimage {
        public boolean enabled = true;

        @SerializedName("step_count")
        public int stepCount = 4;

        @SerializedName("combo1_count")
        public int combo1Count = 6;

        @SerializedName("combo2_count")
        public int combo2Count = 8;

        @SerializedName("combo3_count")
        public int combo3Count = 6;

        @SerializedName("combo4_count")
        public int combo4Count = 6;

        @SerializedName("combo5_count")
        public int combo5Count = 6;

        @SerializedName("combo_fly_count")
        public int comboFlyCount = 6;

        @SerializedName("lifetime_ticks")
        public int lifetimeTicks = 5;

        public double alpha = 0.4D;

        public int color = 0xFFFFFF;

        private static Afterimage defaults() {
            return new Afterimage();
        }
    }

    public static final class HitEvents {
        public Map<String, List<SlashHitTemplate>> templates = defaultTemplates();

        private static HitEvents defaults() {
            return new HitEvents();
        }

        private static Map<String, List<SlashHitTemplate>> defaultTemplates() {
            Map<String, List<SlashHitTemplate>> templates = new LinkedHashMap<>();
            templates.put("slashblade:combo_a1", List.of(
                    new SlashHitTemplate("hit", 0, -10.0F, 5.0D, true, false)
            ));
            templates.put("slashblade:combo_a2", List.of(
                    new SlashHitTemplate("hit", 0, 170.0F, 5.0D, true, false)
            ));
            templates.put("slashblade:combo_a3", List.of(
                    new SlashHitTemplate("hit_1", 2, 45.0F, 10.0D, false, false),
                    new SlashHitTemplate("hit_2", 6, 50.0F, 10.0D, true, false)
            ));
            templates.put("slashblade:combo_a4", List.of(
                    new SlashHitTemplate("hit_1", 8, 45.0F, 15.0D, false, false),
                    new SlashHitTemplate("hit_2", 9, 50.0F, 20.0D, true, false)
            ));
            templates.put("slashblade:combo_a4_ex", List.of(
                    new SlashHitTemplate("hit_1", 7, 70.0F, 10.0D, false, false),
                    new SlashHitTemplate("hit_2", 14, 255.0F, 10.0D, false, false)
            ));
            templates.put("slashblade:combo_a5ex", List.of(
                    new SlashHitTemplate("hit_1", 15, 35.0F, 15.0D, false, true),
                    new SlashHitTemplate("hit_2", 16, 40.0F, 15.0D, true, true),
                    new SlashHitTemplate("hit_3", 17, 30.0F, 15.0D, true, true)
            ));
            templates.put("slashblade:rapid_slash", List.of(
                    new SlashHitTemplate("hit_1", 2, 180.0F, 0.0D, false, false),
                    new SlashHitTemplate("hit_2", 3, 0.0F, 0.0D, false, false),
                    new SlashHitTemplate("hit_3", 4, 170.0F, 0.0D, false, false),
                    new SlashHitTemplate("hit_4", 5, 10.0F, 0.0D, false, false),
                    new SlashHitTemplate("hit_5", 7, -30.0F, 0.0D, true, false)
            ));
            templates.put("slashblade:circle_slash", circleSlashTemplates());
            templates.put("slashblade:combo_c", List.of(
                    new SlashHitTemplate("hit_1", 2, -30.0F, 20.0D, false, false),
                    new SlashHitTemplate("hit_2", 3, -35.0F, 20.0D, false, true)
            ));
            return templates;
        }

        private static List<SlashHitTemplate> circleSlashTemplates() {
            List<SlashHitTemplate> templates = new ArrayList<>();
            int count = 8;
            for (int index = 0; index < count; index++) {
                float yawOffset = 180.0F - 360.0F * index / count;
                SlashHitTemplate template = new SlashHitTemplate(
                        "hit_" + (index + 1),
                        4 + index,
                        0.0F,
                        0.0D,
                        true,
                        false
                );
                template.slashSize = 1.0D;
                template.color = Mth.hsvToRgb(index / (float) count, 0.75F, 1.0F) & 0xFFFFFF;
                template.yawOffsetDegrees = (double) yawOffset - 22.5D;
                template.hitRange = 4.0D;
                template.hitAngleDegrees = 360.0D;
                template.hitHeightTolerance = 4.0D;
                templates.add(template);
            }
            return templates;
        }
    }

    public static final class Combo1 {
        public boolean enabled = true;

        @SerializedName("behind_target_distance")
        public double behindTargetDistance = 1.0D;

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 40;

        @SerializedName("prepare_combo")
        public String prepareCombo = "slashblade:judgement_cut";

        @SerializedName("prepare_ticks")
        public int prepareTicks = 10;

        @SerializedName("combo_events")
        public List<ComboEvent> comboEvents = defaultComboEvents();

        @SerializedName("hit_event_overrides")
        public Map<String, List<SlashHitTemplate>> hitEventOverrides = new LinkedHashMap<>();

        @SerializedName("sheathe_combo_ids")
        public List<String> sheatheComboIds = defaultSheatheComboIds();

        private static Combo1 defaults() {
            return new Combo1();
        }

        private static List<ComboEvent> defaultComboEvents() {
            List<ComboEvent> events = new ArrayList<>();
            events.add(new ComboEvent("a1", 0, "slashblade:combo_a1"));
            events.add(new ComboEvent("a2", 6, "slashblade:combo_a2"));
            events.add(new ComboEvent("a3", 16, "slashblade:combo_a3"));
            events.add(new ComboEvent("a4_ex", 28, "slashblade:combo_a4_ex"));
            events.add(new ComboEvent("a5ex", 54, "slashblade:combo_a5ex"));
            return events;
        }

        private static List<String> defaultSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:combo_a5ex_end");
            return ids;
        }
    }

    public static final class Combo2 {
        public boolean enabled = true;

        @SerializedName("spawn_distance")
        public double spawnDistance = 1.0D;

        @SerializedName("air_height")
        public double airHeight = 8.0D;

        @SerializedName("prepare_combo")
        public String prepareCombo = "slashblade:judgement_cut";

        @SerializedName("prepare_ticks")
        public int prepareTicks = 30;

        @SerializedName("landing_radius")
        public double landingRadius = 8.0D;

        @SerializedName("landing_damage")
        public double landingDamage = 40.0D;

        @SerializedName("ground_telegraph_color")
        public int groundTelegraphColor = 0x66CCFF;

        @SerializedName("post_landing_warning_ticks")
        public int postLandingWarningTicks = 10;

        @SerializedName("landing_effect_enabled")
        public boolean landingEffectEnabled = true;

        @SerializedName("landing_shockwave_radius")
        public double landingShockwaveRadius = 5.0D;

        @SerializedName("landing_falling_block_count")
        public int landingFallingBlockCount = 0;

        @SerializedName("landing_falling_block_lifetime")
        public int landingFallingBlockLifetime = 18;

        @SerializedName("landing_screen_shake_radius")
        public double landingScreenShakeRadius = 18.0D;

        @SerializedName("landing_screen_shake_ticks")
        public int landingScreenShakeTicks = 12;

        @SerializedName("a1_combo")
        public String a1Combo = "slashblade:combo_a1";

        @SerializedName("a1_tick")
        public int a1Tick = 40;

        @SerializedName("a2_combo")
        public String a2Combo = "slashblade:combo_a2";

        @SerializedName("a2_tick")
        public int a2Tick = 46;

        @SerializedName("a3_combo")
        public String a3Combo = "slashblade:combo_a3";

        @SerializedName("a3_tick")
        public int a3Tick = 56;

        @SerializedName("a4_combo")
        public String a4Combo = "slashblade:combo_a4";

        @SerializedName("a4_tick")
        public int a4Tick = 68;

        @SerializedName("rapid_slash_warning_ticks")
        public int rapidSlashWarningTicks = 20;

        @SerializedName("rapid_slash_combo")
        public String rapidSlashCombo = "slashblade:rapid_slash";

        @SerializedName("rapid_slash_tick")
        public int rapidSlashTick = 98;

        @SerializedName("rapid_slash_dash_distance")
        public double rapidSlashDashDistance = 14.0D;

        @SerializedName("rapid_slash_dash_ticks")
        public int rapidSlashDashTicks = 7;

        @SerializedName("rapid_slash_damage")
        public double rapidSlashDamage = 30.0D;

        @SerializedName("rapid_slash_hit_height_tolerance")
        public double rapidSlashHitHeightTolerance = 0.25D;

        @SerializedName("rapid_slash_hit_width")
        public double rapidSlashHitWidth = 10.0D;

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        @SerializedName("sheathe_fallback_ticks")
        public int sheatheFallbackTicks = 40;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 20;

        @SerializedName("sheathe_combo_ids")
        public List<String> sheatheComboIds = defaultSheatheComboIds();

        private static Combo2 defaults() {
            return new Combo2();
        }

        private static List<String> defaultSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:rapid_slash_end2");
            return ids;
        }
    }

    public static final class Combo3 {
        public boolean enabled = true;

        @SerializedName("judgement_charge_combo")
        public String judgementChargeCombo = "slashblade:judgement_cut";

        @SerializedName("initial_charge_ticks")
        public int initialChargeTicks = 20;

        @SerializedName("followup_charge_ticks")
        public int followupChargeTicks = 10;

        @SerializedName("judgement_cut_count")
        public int judgementCutCount = 4;

        @SerializedName("judgement_prediction_sample_ticks")
        public int judgementPredictionSampleTicks = 4;

        @SerializedName("judgement_prediction_release_delay_ticks")
        public int judgementPredictionReleaseDelayTicks = 6;

        @SerializedName("judgement_prediction_ticks")
        public int judgementPredictionTicks = 8;

        @SerializedName("judgement_prediction_max_distance")
        public double judgementPredictionMaxDistance = 5.0D;

        @SerializedName("judgement_prediction_min_speed")
        public double judgementPredictionMinSpeed = 0.04D;

        @SerializedName("wait_after_judgement_ticks")
        public int waitAfterJudgementTicks = 10;

        @SerializedName("judgement_damage")
        public double judgementDamage = 20.0D;

        @SerializedName("judgement_hit_radius")
        public double judgementHitRadius = 2.0D;

        @SerializedName("judgement_height_tolerance")
        public double judgementHeightTolerance = 4.0D;

        @SerializedName("judgement_cut_lifetime")
        public int judgementCutLifetime = 14;

        @SerializedName("judgement_cut_color")
        public int judgementCutColor = DEFAULT_SLASH_COLOR;

        @SerializedName("judgement_cut_y_offset")
        public double judgementCutYOffset = 1.5D;

        @SerializedName("judgement_cut_scale")
        public double judgementCutScale = 2.0D;

        @SerializedName("judgement_cut_visual_base_size")
        public double judgementCutVisualBaseSize = 2.0D;

        @SerializedName("judgement_cut_visual_fade_start")
        public double judgementCutVisualFadeStart = 0.92D;

        @SerializedName("judgement_cut_visual_chromatic_rgb_alpha")
        public double judgementCutVisualChromaticRgbAlpha = 0.25D;

        @SerializedName("judgement_cut_visual_chromatic_rgb_half_size")
        public double judgementCutVisualChromaticRgbHalfSize = 0.75D;

        @SerializedName("judgement_cut_visual_chromatic_rgb_offset")
        public double judgementCutVisualChromaticRgbOffset = 0.36D;

        @SerializedName("judgement_cut_visual_auto_shock_distance")
        public double judgementCutVisualAutoShockDistance = 36.0D;

        @SerializedName("judgement_cut_visual_shock_duration_ticks")
        public int judgementCutVisualShockDurationTicks = 14;

        @SerializedName("judgement_cut_visual_shock_scale")
        public double judgementCutVisualShockScale = 0.7D;

        @SerializedName("judgement_cut_visual_shock_strength")
        public double judgementCutVisualShockStrength = 2.65D;

        @SerializedName("initial_backstep_distance")
        public double initialBackstepDistance = 5.0D;

        @SerializedName("initial_backstep_min_distance")
        public double initialBackstepMinDistance = 15.0D;

        @SerializedName("initial_backstep_afterimage_count")
        public int initialBackstepAfterimageCount = 3;

        @SerializedName("rising_teleport_distance")
        public double risingTeleportDistance = 3.0D;

        @SerializedName("rising_teleport_afterimage_count")
        public int risingTeleportAfterimageCount = 6;

        @SerializedName("behind_target_distance")
        private Double legacyBehindTargetDistance;

        @SerializedName("behind_afterimage_count")
        private Integer legacyBehindAfterimageCount;

        @SerializedName("rising_charge_combo")
        public String risingChargeCombo = "slashblade:judgement_cut";

        @SerializedName("rising_charge_ticks")
        public int risingChargeTicks = 10;

        @SerializedName("rising_star_combo")
        public String risingStarCombo = "slashblade:rising_star";

        @SerializedName("rising_second_hit_tick")
        public int risingSecondHitTick = 6;

        @SerializedName("rising_star_damage")
        public double risingStarDamage = 15.0D;

        @SerializedName("rising_star_hit_range")
        public double risingStarHitRange = 7.0D;

        @SerializedName("rising_star_hit_angle_degrees")
        public double risingStarHitAngleDegrees = 360.0D;

        @SerializedName("rising_star_height_tolerance")
        public double risingStarHeightTolerance = 7.0D;

        @SerializedName("rising_slash_size")
        public double risingSlashSize = 1.2D;

        @SerializedName("rising_star_stationary")
        public boolean risingStarStationary = true;

        @SerializedName("rising_star_vertical_motion")
        public double risingStarVerticalMotion = 1.2D;

        @SerializedName("rising_to_air_prepare_delay_ticks")
        public int risingToAirPrepareDelayTicks = 16;

        @SerializedName("air_height")
        public double airHeight = 8.0D;

        @SerializedName("final_prepare_combo")
        public String finalPrepareCombo = "slashblade:judgement_cut";

        @SerializedName("final_air_prepare_ticks")
        public int finalAirPrepareTicks = 20;

        @SerializedName("final_landing_radius")
        public double finalLandingRadius = 6.0D;

        @SerializedName("final_landing_damage")
        public double finalLandingDamage = 40.0D;

        @SerializedName("final_telegraph_color")
        public int finalTelegraphColor = 0x66CCFF;

        @SerializedName("final_landing_effect_enabled")
        public boolean finalLandingEffectEnabled = true;

        @SerializedName("final_shockwave_radius")
        public double finalShockwaveRadius = 6.0D;

        @SerializedName("final_falling_block_count")
        public int finalFallingBlockCount = 0;

        @SerializedName("final_falling_block_lifetime")
        public int finalFallingBlockLifetime = 16;

        @SerializedName("final_screen_shake_radius")
        public double finalScreenShakeRadius = 18.0D;

        @SerializedName("final_screen_shake_ticks")
        public int finalScreenShakeTicks = 12;

        @SerializedName("finish_delay_ticks")
        public int finishDelayTicks = 29;

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        @SerializedName("sheathe_fallback_ticks")
        public int sheatheFallbackTicks = 40;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 20;

        @SerializedName("sheathe_combo_ids")
        public List<String> sheatheComboIds = defaultSheatheComboIds();

        private static Combo3 defaults() {
            return new Combo3();
        }

        private static List<String> defaultSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:aerial_cleave_end");
            ids.add("slashblade:rising_star_end");
            return ids;
        }
    }

    public static final class Combo4 {
        public boolean enabled = true;

        @SerializedName("front_teleport_distance")
        public double frontTeleportDistance = 5.0D;

        @SerializedName("front_teleport_afterimage_count")
        public int frontTeleportAfterimageCount = 6;

        @SerializedName("charge_combo")
        public String chargeCombo = "slashblade:judgement_cut";

        @SerializedName("charge_ticks")
        public int chargeTicks = 15;

        @SerializedName("rapid_slash_combo")
        public String rapidSlashCombo = "slashblade:rapid_slash";

        @SerializedName("rapid_slash_dash_distance")
        public double rapidSlashDashDistance = 10.0D;

        @SerializedName("rapid_slash_dash_ticks")
        public int rapidSlashDashTicks = 5;

        @SerializedName("rapid_slash_damage")
        public double rapidSlashDamage = 20.0D;

        @SerializedName("rapid_slash_hit_height_tolerance")
        public double rapidSlashHitHeightTolerance = 0.25D;

        @SerializedName("rapid_slash_hit_width")
        public double rapidSlashHitWidth = 5.0D;

        @SerializedName("rapid_to_rising_delay_ticks")
        public int rapidToRisingDelayTicks = 15;

        @SerializedName("rising_star_combo")
        public String risingStarCombo = "slashblade:rising_star";

        @SerializedName("rising_second_hit_tick")
        public int risingSecondHitTick = 6;

        @SerializedName("rising_star_damage")
        public double risingStarDamage = 15.0D;

        @SerializedName("rising_star_hit_range")
        public double risingStarHitRange = 7.0D;

        @SerializedName("rising_star_hit_angle_degrees")
        public double risingStarHitAngleDegrees = 360.0D;

        @SerializedName("rising_star_height_tolerance")
        public double risingStarHeightTolerance = 7.0D;

        @SerializedName("rising_slash_size")
        public double risingSlashSize = 1.2D;

        @SerializedName("rising_star_stationary")
        public boolean risingStarStationary = true;

        @SerializedName("rising_star_vertical_motion")
        public double risingStarVerticalMotion = 2.0D;

        @SerializedName("rising_to_aerial_rave_delay_ticks")
        public int risingToAerialRaveDelayTicks = 16;

        @SerializedName("aerial_rave_a1_combo")
        public String aerialRaveA1Combo = "slashblade:aerial_rave_a1";

        @SerializedName("aerial_rave_a2_combo")
        public String aerialRaveA2Combo = "slashblade:aerial_rave_a2";

        @SerializedName("aerial_rave_interval_ticks")
        public int aerialRaveIntervalTicks = 10;

        @SerializedName("aerial_rave_hit_tick")
        public int aerialRaveHitTick = 2;

        @SerializedName("aerial_rave_damage")
        public double aerialRaveDamage = 10.0D;

        @SerializedName("aerial_rave_hit_range")
        public double aerialRaveHitRange = 5.0D;

        @SerializedName("aerial_rave_hit_angle_degrees")
        public double aerialRaveHitAngleDegrees = 180.0D;

        @SerializedName("aerial_rave_height_tolerance")
        public double aerialRaveHeightTolerance = 5.0D;

        @SerializedName("aerial_rave_slash_size")
        public double aerialRaveSlashSize = 0.8D;

        @SerializedName("aerial_rave_drive_enabled")
        public boolean aerialRaveDriveEnabled = true;

        @SerializedName("aerial_rave_drive_size")
        public double aerialRaveDriveSize = 2.0D;

        @SerializedName("aerial_rave_drive_hitbox_size")
        public double aerialRaveDriveHitboxSize = 2.0D;

        @SerializedName("aerial_rave_drive_speed")
        public double aerialRaveDriveSpeed = 3.0D;

        @SerializedName("aerial_rave_drive_lifetime")
        public int aerialRaveDriveLifetime = 20;

        @SerializedName("aerial_rave_drive_damage")
        public double aerialRaveDriveDamage = 15.0D;

        @SerializedName("aerial_rave_drive_y_offset")
        public double aerialRaveDriveYOffset = 1.2D;

        @SerializedName("final_smash_start_after_last_aerial_ticks")
        public int finalSmashStartAfterLastAerialTicks = 15;

        @SerializedName("final_air_height")
        public double finalAirHeight = 5.0D;

        @SerializedName("final_teleport_afterimage_count")
        public int finalTeleportAfterimageCount = 6;

        @SerializedName("final_prepare_combo")
        public String finalPrepareCombo = "slashblade:judgement_cut";

        @SerializedName("final_prepare_ticks")
        public int finalPrepareTicks = 20;

        @SerializedName("final_landing_radius")
        public double finalLandingRadius = 6.0D;

        @SerializedName("final_landing_damage")
        public double finalLandingDamage = 40.0D;

        @SerializedName("final_telegraph_color")
        public int finalTelegraphColor = 0x66CCFF;

        @SerializedName("final_landing_effect_enabled")
        public boolean finalLandingEffectEnabled = true;

        @SerializedName("final_shockwave_radius")
        public double finalShockwaveRadius = 6.0D;

        @SerializedName("final_falling_block_count")
        public int finalFallingBlockCount = 0;

        @SerializedName("final_falling_block_lifetime")
        public int finalFallingBlockLifetime = 16;

        @SerializedName("final_screen_shake_radius")
        public double finalScreenShakeRadius = 18.0D;

        @SerializedName("final_screen_shake_ticks")
        public int finalScreenShakeTicks = 12;

        @SerializedName("post_landing_warning_ticks")
        public int postLandingWarningTicks = 15;

        @SerializedName("ground_a1_combo")
        public String groundA1Combo = "slashblade:combo_a1";

        @SerializedName("ground_a2_combo")
        public String groundA2Combo = "slashblade:combo_a2";

        @SerializedName("ground_a2_delay_ticks")
        public int groundA2DelayTicks = 6;

        @SerializedName("combo_c_combo")
        public String comboCCombo = "slashblade:combo_c";

        @SerializedName("combo_a2_to_combo_c_delay_ticks")
        public int comboA2ToComboCDelayTicks = 15;

        @SerializedName("combo_c_sheathe_fallback_ticks")
        public int comboCSheatheFallbackTicks = 42;

        @SerializedName("combo_c_sheathe_combo_ids")
        public List<String> comboCSheatheComboIds = defaultComboCSheatheComboIds();

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 30;

        private static Combo4 defaults() {
            return new Combo4();
        }

        private static List<String> defaultComboCSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:combo_c_end");
            return ids;
        }
    }

    public static final class Combo5 {
        public boolean enabled = true;

        @SerializedName("back_teleport_distance")
        public double backTeleportDistance = 2.0D;

        @SerializedName("back_teleport_afterimage_count")
        public int backTeleportAfterimageCount = 6;

        @SerializedName("charge_combo")
        public String chargeCombo = "slashblade:judgement_cut";

        @SerializedName("charge_ticks")
        public int chargeTicks = 15;

        @SerializedName("upperslash_combo")
        public String upperSlashCombo = "slashblade:upperslash";

        @SerializedName("upper_hit_tick")
        public int upperHitTick = 7;

        @SerializedName("upper_miss_to_followup_delay_ticks")
        public int upperMissToFollowupDelayTicks = 0;

        @SerializedName("upper_damage")
        public double upperDamage = 5.0D;

        @SerializedName("upper_slash_size")
        public double upperSlashSize = 1.5D;

        @SerializedName("upper_hit_range")
        public double upperHitRange = 7.0D;

        @SerializedName("upper_hit_angle_degrees")
        public double upperHitAngleDegrees = 180.0D;

        @SerializedName("upper_hit_height_tolerance")
        public double upperHitHeightTolerance = 7.0D;

        @SerializedName("upper_launch_vertical")
        public double upperLaunchVertical = 1.0D;

        @SerializedName("grab_lift_height")
        public double grabLiftHeight = 10.0D;

        @SerializedName("grab_lift_ticks")
        public int grabLiftTicks = 10;

        @SerializedName("grab_anchor_lifetime_ticks")
        public int grabAnchorLifetimeTicks = 140;

        @SerializedName("flurry_start_delay_ticks")
        public int flurryStartDelayTicks = 2;

        @SerializedName("flurry_distance")
        public double flurryDistance = 3.0D;

        @SerializedName("combo_b_after_teleport_delay_ticks")
        public int comboBAfterTeleportDelayTicks = 10;

        @SerializedName("combo_b_prepare_combo")
        public String comboBPrepareCombo = "slashblade:judgement_cut";

        @SerializedName("combo_b_combo_ids")
        public List<String> comboBComboIds = defaultComboBComboIds();

        @SerializedName("combo_b_interval_ticks")
        public int comboBIntervalTicks = 2;

        @SerializedName("combo_b_hit_delay_ticks")
        public int comboBHitDelayTicks = 1;

        @SerializedName("combo_b_final_hit_delay_ticks")
        public int comboBFinalHitDelayTicks = 8;

        @SerializedName("combo_b_damage")
        public double comboBDamage = 5.0D;

        @SerializedName("combo_b_slash_size")
        public double comboBSlashSize = 0.9D;

        @SerializedName("combo_b_hit_range")
        public double comboBHitRange = 4.0D;

        @SerializedName("combo_b_hit_angle_degrees")
        public double comboBHitAngleDegrees = 180.0D;

        @SerializedName("combo_b_hit_height_tolerance")
        public double comboBHitHeightTolerance = 4.0D;

        @SerializedName("final_hit_damage")
        public double finalHitDamage = 10.0D;

        @SerializedName("final_hit_slash_size")
        public double finalHitSlashSize = 1.2D;

        @SerializedName("final_launch_horizontal")
        public double finalLaunchHorizontal = 2.0D;

        @SerializedName("final_launch_downward")
        public double finalLaunchDownward = 2.2D;

        @SerializedName("slam_start_delay_ticks")
        public int slamStartDelayTicks = 8;

        @SerializedName("slam_air_height")
        public double slamAirHeight = 5.0D;

        @SerializedName("slam_teleport_afterimage_count")
        public int slamTeleportAfterimageCount = 6;

        @SerializedName("slam_prepare_combo")
        public String slamPrepareCombo = "slashblade:judgement_cut";

        @SerializedName("slam_prepare_ticks")
        public int slamPrepareTicks = 10;

        @SerializedName("slam_radius")
        public double slamRadius = 8.0D;

        @SerializedName("slam_damage")
        public double slamDamage = 40.0D;

        @SerializedName("slam_telegraph_color")
        public int slamTelegraphColor = 0x66CCFF;

        @SerializedName("slam_landing_effect_enabled")
        public boolean slamLandingEffectEnabled = true;

        @SerializedName("slam_shockwave_radius")
        public double slamShockwaveRadius = 4.0D;

        @SerializedName("slam_falling_block_count")
        public int slamFallingBlockCount = 0;

        @SerializedName("slam_falling_block_lifetime")
        public int slamFallingBlockLifetime = 16;

        @SerializedName("slam_screen_shake_radius")
        public double slamScreenShakeRadius = 18.0D;

        @SerializedName("slam_screen_shake_ticks")
        public int slamScreenShakeTicks = 12;

        @SerializedName("slam_to_followup_delay_ticks")
        public int slamToFollowupDelayTicks = 0;

        @SerializedName("followup_prepare_ticks")
        public int followupPrepareTicks = 15;

        @SerializedName("followup_a1_combo")
        public String followupA1Combo = "slashblade:combo_a1";

        @SerializedName("followup_a1_tick")
        public int followupA1Tick = 0;

        @SerializedName("followup_a2_combo")
        public String followupA2Combo = "slashblade:combo_a2";

        @SerializedName("followup_a2_tick")
        public int followupA2Tick = 6;

        @SerializedName("followup_a3_combo")
        public String followupA3Combo = "slashblade:combo_a3";

        @SerializedName("followup_a3_tick")
        public int followupA3Tick = 16;

        @SerializedName("followup_a4_combo")
        public String followupA4Combo = "slashblade:combo_a4";

        @SerializedName("followup_a4_tick")
        public int followupA4Tick = 28;

        @SerializedName("circle_prepare_delay_ticks")
        public int circlePrepareDelayTicks = 6;

        @SerializedName("circle_prepare_combo")
        public String circlePrepareCombo = "";

        @SerializedName("circle_prepare_ticks")
        public int circlePrepareTicks = 20;

        @SerializedName("circle_slash_combo")
        public String circleSlashCombo = "slashblade:circle_slash";

        @SerializedName("circle_slash_dash_distance")
        public double circleSlashDashDistance = 5.0D;

        @SerializedName("circle_slash_dash_ticks")
        public int circleSlashDashTicks = 5;

        @SerializedName("circle_slash_damage")
        public double circleSlashDamage = 30.0D;

        @SerializedName("circle_slash_hit_radius")
        public double circleSlashHitRadius = 4.0D;

        @SerializedName("circle_slash_hit_height_tolerance")
        public double circleSlashHitHeightTolerance = 4.0D;

        @SerializedName("circle_slash_first_hit_delay_ticks")
        public int circleSlashFirstHitDelayTicks = 4;

        @SerializedName("circle_slash_second_hit_delay_ticks")
        public int circleSlashSecondHitDelayTicks = 6;

        @SerializedName("circle_drive_count")
        public int circleDriveCount = 8;

        @SerializedName("circle_drive_size")
        public double circleDriveSize = 2.0D;

        @SerializedName("circle_drive_hitbox_size")
        public double circleDriveHitboxSize = 2.0D;

        @SerializedName("circle_drive_speed")
        public double circleDriveSpeed = 0.75D;

        @SerializedName("circle_drive_lifetime")
        public int circleDriveLifetime = 8;

        @SerializedName("circle_drive_damage")
        public double circleDriveDamage = 15.0D;

        @SerializedName("circle_drive_y_offset")
        public double circleDriveYOffset = 1.2D;

        @SerializedName("circle_to_rising_delay_ticks")
        public int circleToRisingDelayTicks = 10;

        @SerializedName("rising_star_combo")
        public String risingStarCombo = "slashblade:rising_star";

        @SerializedName("rising_second_hit_tick")
        public int risingSecondHitTick = 6;

        @SerializedName("rising_star_damage")
        public double risingStarDamage = 15.0D;

        @SerializedName("rising_star_hit_range")
        public double risingStarHitRange = 5.0D;

        @SerializedName("rising_star_hit_angle_degrees")
        public double risingStarHitAngleDegrees = 180.0D;

        @SerializedName("rising_star_height_tolerance")
        public double risingStarHeightTolerance = 5.0D;

        @SerializedName("rising_slash_size")
        public double risingSlashSize = 0.6D;

        @SerializedName("rising_star_facing_ticks")
        public int risingStarFacingTicks = 14;

        @SerializedName("rising_backstep_horizontal")
        public double risingBackstepHorizontal = 2.0D;

        @SerializedName("rising_backstep_vertical")
        public double risingBackstepVertical = 2.0D;

        @SerializedName("rising_backstep_distance")
        public double risingBackstepDistance = 10.0D;

        @SerializedName("rising_backstep_height")
        public double risingBackstepHeight = 6.0D;

        @SerializedName("rising_backstep_ticks")
        public int risingBackstepTicks = 30;

        @SerializedName("phantom_sword_count")
        public int phantomSwordCount = 10;

        @SerializedName("phantom_sword_warmup_ticks")
        public int phantomSwordWarmupTicks = 14;

        @SerializedName("phantom_sword_warmup_random_ticks")
        public int phantomSwordWarmupRandomTicks = 0;

        @SerializedName("phantom_sword_speed")
        public double phantomSwordSpeed = 2.0D;

        @SerializedName("phantom_sword_lifetime")
        public int phantomSwordLifetime = 40;

        @SerializedName("phantom_sword_damage")
        public double phantomSwordDamage = 10.0D;

        @SerializedName("phantom_sword_hitbox_size")
        public double phantomSwordHitboxSize = 0.5D;

        @SerializedName("phantom_sword_target_range")
        public double phantomSwordTargetRange = 24.0D;

        @SerializedName("phantom_sword_visual_scale")
        public double phantomSwordVisualScale = 2.0D;

        @SerializedName("phantom_sword_grow_ticks")
        public int phantomSwordGrowTicks = 10;

        @SerializedName("rising_star_sheathe_fallback_ticks")
        public int risingStarSheatheFallbackTicks = 25;

        @SerializedName("rising_star_sheathe_combo_ids")
        public List<String> risingStarSheatheComboIds = defaultRisingStarSheatheComboIds();

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 0;

        private static Combo5 defaults() {
            return new Combo5();
        }

        private static List<String> defaultComboBComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:combo_b1");
            ids.add("slashblade:combo_b2");
            ids.add("slashblade:combo_b3");
            ids.add("slashblade:combo_b4");
            ids.add("slashblade:combo_b5");
            ids.add("slashblade:combo_b6");
            ids.add("slashblade:combo_b7");
            return ids;
        }

        private static List<String> defaultRisingStarSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:rising_star_end");
            return ids;
        }
    }

    public static final class ComboFuture {
        public boolean enabled = true;

        @SerializedName("takeoff_height")
        public double takeoffHeight = 1.2D;

        @SerializedName("fade_ticks")
        public int fadeTicks = 20;

        @SerializedName("takeoff_shockwave_enabled")
        public boolean takeoffShockwaveEnabled = true;

        @SerializedName("takeoff_shockwave_radius")
        public double takeoffShockwaveRadius = 20.0D;

        @SerializedName("takeoff_shockwave_duration_ticks")
        public int takeoffShockwaveDurationTicks = 8;

        @SerializedName("red_barrier_open_ticks")
        public int redBarrierOpenTicks = 42;

        @SerializedName("red_barrier_close_ticks")
        public int redBarrierCloseTicks = 30;

        @SerializedName("red_barrier_shock_scale")
        public double redBarrierShockScale = 1.0D;

        @SerializedName("red_barrier_shock_strength")
        public double redBarrierShockStrength = 0.85D;

        @SerializedName("red_barrier_strength")
        public double redBarrierStrength = 0.82D;

        @SerializedName("shadow_spawn_distance")
        public double shadowSpawnDistance = 6.0D;

        @SerializedName("shadow_fan_degrees")
        public double shadowFanDegrees = 60.0D;

        @SerializedName("shadow_y_offset")
        public double shadowYOffset = 0.0D;

        @SerializedName("shadow_alpha")
        public double shadowAlpha = 0.5D;

        @SerializedName("shadow_max_lifetime_ticks")
        public int shadowMaxLifetimeTicks = 160;

        @SerializedName("shadow_charge_combo")
        public String shadowChargeCombo = "slashblade:judgement_cut";

        @SerializedName("shadow_prepare_ticks")
        public int shadowPrepareTicks = 20;

        @SerializedName("shadow_deflect_window_ticks")
        public int shadowDeflectWindowTicks = 10;

        @SerializedName("shadow_warning_radius")
        public double shadowWarningRadius = 3.5D;

        @SerializedName("shadow_warning_height")
        public double shadowWarningHeight = 0.08D;

        @SerializedName("shadow_dash_ticks")
        public int shadowDashTicks = 5;

        @SerializedName("shadow_dash_stop_distance")
        public double shadowDashStopDistance = 2.0D;

        @SerializedName("shadow_post_attack_ticks")
        public int shadowPostAttackTicks = 12;

        @SerializedName("shadow_attack_combos")
        public List<String> shadowAttackCombos = defaultShadowAttackCombos();

        @SerializedName("hit_event_overrides")
        public Map<String, List<SlashHitTemplate>> hitEventOverrides = new LinkedHashMap<>();

        @SerializedName("inter_round_shock_count")
        public int interRoundShockCount = 5;

        @SerializedName("inter_round_shock_interval_ticks")
        public int interRoundShockIntervalTicks = 4;

        @SerializedName("inter_round_delay_ticks")
        public int interRoundDelayTicks = 6;

        @SerializedName("second_round_punish_damage")
        public double secondRoundPunishDamage = 10.0D;

        @SerializedName("second_round_punish_knockback_horizontal")
        public double secondRoundPunishKnockbackHorizontal = 0.25D;

        @SerializedName("second_round_punish_knockback_vertical")
        public double secondRoundPunishKnockbackVertical = 0.05D;

        @SerializedName("final_teleport_distance")
        public double finalTeleportDistance = 3.0D;

        @SerializedName("freeze_target_if_shadow_damaged")
        public boolean freezeTargetIfShadowDamaged = true;

        @SerializedName("final_combo")
        public String finalCombo = "slashblade:combo_a4_ex";

        @SerializedName("final_sheathe_combo_ids")
        public List<String> finalSheatheComboIds = defaultFinalSheatheComboIds();

        @SerializedName("final_slash_explosion_fallback_ticks")
        public int finalSlashExplosionFallbackTicks = 48;

        @SerializedName("final_finish_delay_ticks")
        public int finalFinishDelayTicks = 20;

        @SerializedName("final_slash_radius")
        public double finalSlashRadius = 5.0D;

        @SerializedName("final_slash_damage")
        public double finalSlashDamage = 100.0D;

        @SerializedName("future_tip_duration_ticks")
        public int futureTipDurationTicks = 100;

        @SerializedName("dimension_slash_vfx_enabled")
        public boolean dimensionSlashVfxEnabled = true;

        @SerializedName("dimension_slash_particle_y_offset")
        public double dimensionSlashParticleYOffset = 1.1D;

        @SerializedName("dimension_slash_effect_range_scale")
        public double dimensionSlashEffectRangeScale = 1.0D;

        @SerializedName("dimension_slash_fine_line_count")
        public int dimensionSlashFineLineCount = 26;

        @SerializedName("dimension_slash_hero_line_count")
        public int dimensionSlashHeroLineCount = 5;

        @SerializedName("fallback_judgement_cut_enabled")
        public boolean fallbackJudgementCutEnabled = true;

        @SerializedName("fallback_judgement_cut_lifetime")
        public int fallbackJudgementCutLifetime = 78;

        @SerializedName("fallback_judgement_cut_color")
        public int fallbackJudgementCutColor = 0xD8FFFF;

        @SerializedName("fallback_judgement_cut_scale")
        public double fallbackJudgementCutScale = 1.35D;

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        private static ComboFuture defaults() {
            return new ComboFuture();
        }

        private static List<String> defaultShadowAttackCombos() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:combo_a3");
            ids.add("slashblade:combo_a4");
            ids.add("slashblade:combo_c");
            ids.add("slashblade:combo_a5ex");
            ids.add("slashblade:circle_slash");
            return ids;
        }

        private static List<String> defaultFinalSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:combo_a4_ex_end2");
            return ids;
        }
    }

    public static final class ComboSword {
        public boolean enabled = true;

        @SerializedName("takeoff_height")
        public double takeoffHeight = 60.0D;

        @SerializedName("fade_ticks")
        public int fadeTicks = 20;

        @SerializedName("takeoff_shockwave_enabled")
        public boolean takeoffShockwaveEnabled = true;

        @SerializedName("takeoff_shockwave_radius")
        public double takeoffShockwaveRadius = 30.0D;

        @SerializedName("takeoff_shockwave_duration_ticks")
        public int takeoffShockwaveDurationTicks = 8;

        @SerializedName("outer_sword_count")
        public int outerSwordCount = 30;

        @SerializedName("outer_radius_start")
        public double outerRadiusStart = 0.1D;

        @SerializedName("outer_radius_end")
        public double outerRadiusEnd = 12.0D;

        @SerializedName("outer_expand_ticks")
        public int outerExpandTicks = 20;

        @SerializedName("outer_y_offset")
        public double outerYOffset = 1.2D;

        @SerializedName("outer_aim_y_offset")
        public double outerAimYOffset = 1.0D;

        @SerializedName("outer_rotation_degrees_per_second")
        public double outerRotationDegreesPerSecond = 60.0D;

        @SerializedName("outer_launch_speed")
        public double outerLaunchSpeed = 4.0D;

        @SerializedName("outer_launch_lifetime_ticks")
        public int outerLaunchLifetimeTicks = 20;

        @SerializedName("outer_visual_scale")
        public double outerVisualScale = 2.0D;

        @SerializedName("down_ring_1_count")
        public int downRing1Count = 12;

        @SerializedName("down_ring_1_radius")
        public double downRing1Radius = 3.0D;

        @SerializedName("down_ring_1_y_offset")
        public double downRing1YOffset = 4.0D;

        @SerializedName("down_ring_1_rotation_degrees_per_second")
        public double downRing1RotationDegreesPerSecond = 30.0D;

        @SerializedName("down_ring_2_count")
        public int downRing2Count = 18;

        @SerializedName("down_ring_2_radius")
        public double downRing2Radius = 6.0D;

        @SerializedName("down_ring_2_y_offset")
        public double downRing2YOffset = 6.0D;

        @SerializedName("down_ring_2_rotation_degrees_per_second")
        public double downRing2RotationDegreesPerSecond = 40.0D;

        @SerializedName("down_ring_3_count")
        public int downRing3Count = 24;

        @SerializedName("down_ring_3_radius")
        public double downRing3Radius = 9.0D;

        @SerializedName("down_ring_3_y_offset")
        public double downRing3YOffset = 8.0D;

        @SerializedName("down_ring_3_rotation_degrees_per_second")
        public double downRing3RotationDegreesPerSecond = 50.0D;

        @SerializedName("down_ring_start_y_offset")
        public double downRingStartYOffset = -5.0D;

        @SerializedName("down_ring_rise_ticks")
        public int downRingRiseTicks = 10;

        @SerializedName("down_ring_fade_in_ticks")
        public int downRingFadeInTicks = 5;

        @SerializedName("down_ring_hold_ticks")
        public int downRingHoldTicks = 20;

        @SerializedName("down_ring_drop_speed")
        public double downRingDropSpeed = 4.0D;

        @SerializedName("down_ring_drop_ticks")
        public int downRingDropTicks = 4;

        @SerializedName("down_ring_drop_delay_after_outer_launch_ticks")
        public int downRingDropDelayAfterOuterLaunchTicks = 11;

        @SerializedName("down_ring_drop_interval_ticks")
        public int downRingDropIntervalTicks = 10;

        @SerializedName("down_ring_damage")
        public double downRingDamage = 40.0D;

        @SerializedName("down_ring_damage_radius")
        public double downRingDamageRadius = 2.0D;

        @SerializedName("down_ring_roar_ticks")
        public int downRingRoarTicks = 8;

        @SerializedName("down_ring_fade_ticks")
        public int downRingFadeTicks = 20;

        @SerializedName("down_ring_visual_scale")
        public double downRingVisualScale = 2.0D;

        @SerializedName("anchor_warning_radius")
        public double anchorWarningRadius = 6.0D;

        @SerializedName("anchor_warning_ticks")
        public int anchorWarningTicks = 20;

        @SerializedName("anchor_warning_damage")
        public double anchorWarningDamage = 100.0D;

        @SerializedName("anchor_warning_hit_height")
        public double anchorWarningHitHeight = 0.25D;

        @SerializedName("final_teleport_distance")
        public double finalTeleportDistance = 8.0D;

        @SerializedName("final_teleport_height")
        public double finalTeleportHeight = 5.0D;

        @SerializedName("aerial_rave_b3_combo")
        public String aerialRaveB3Combo = "slashblade:aerial_rave_b3";

        @SerializedName("aerial_rave_b4_combo")
        public String aerialRaveB4Combo = "slashblade:aerial_rave_b4";

        @SerializedName("giant_sword_y_offset")
        public double giantSwordYOffset = 15.0D;

        @SerializedName("giant_sword_count")
        public int giantSwordCount = 5;

        @SerializedName("giant_sword_side_spacing")
        public double giantSwordSideSpacing = 6.0D;

        @SerializedName("giant_sword_landing_side_spacing")
        public double giantSwordLandingSideSpacing = 2.0D;

        @SerializedName("giant_sword_grow_ticks")
        public int giantSwordGrowTicks = 30;

        @SerializedName("giant_sword_scale_start")
        public double giantSwordScaleStart = 1.0D;

        @SerializedName("giant_sword_scale_end")
        public double giantSwordScaleEnd = 10.0D;

        @SerializedName("giant_sword_fall_delay_after_b4_ticks")
        public int giantSwordFallDelayAfterB4Ticks = 1;

        @SerializedName("giant_sword_fall_ticks")
        public int giantSwordFallTicks = 4;

        @SerializedName("giant_sword_fade_ticks")
        public int giantSwordFadeTicks = 20;

        @SerializedName("giant_sword_color")
        public int giantSwordColor = 0xC08CFF;

        @SerializedName("finish_after_b4_ticks")
        public int finishAfterB4Ticks = 25;

        @SerializedName("final_warning_radius")
        public double finalWarningRadius = 10.0D;

        @SerializedName("final_warning_ticks")
        public int finalWarningTicks = 35;

        @SerializedName("final_slam_damage")
        public double finalSlamDamage = 100.0D;

        @SerializedName("final_second_warning_radius")
        public double finalSecondWarningRadius = 15.0D;

        @SerializedName("final_second_warning_ticks")
        public int finalSecondWarningTicks = 20;

        @SerializedName("final_second_explosion_damage")
        public double finalSecondExplosionDamage = 100.0D;

        @SerializedName("final_explosion_burst_scale")
        public double finalExplosionBurstScale = 0.5D;

        @SerializedName("final_explosion_burst_lifetime")
        public int finalExplosionBurstLifetime = 50;

        @SerializedName("final_slam_shockwave_radius")
        public double finalSlamShockwaveRadius = 10.0D;

        @SerializedName("final_falling_block_count")
        public int finalFallingBlockCount = 192;

        @SerializedName("final_falling_block_lifetime")
        public int finalFallingBlockLifetime = 20;

        @SerializedName("final_screen_shake_radius")
        public double finalScreenShakeRadius = 28.0D;

        @SerializedName("final_screen_shake_ticks")
        public int finalScreenShakeTicks = 16;

        @SerializedName("final_screen_shake_intensity")
        public double finalScreenShakeIntensity = 1.6D;

        @SerializedName("effect_range")
        public double effectRange = 36.0D;

        @SerializedName("shake_amplitude")
        public double shakeAmplitude = 6.0D;

        @SerializedName("shake_frequency")
        public double shakeFrequency = 100.0D;

        @SerializedName("shake_ticks")
        public int shakeTicks = 8;

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        private static ComboSword defaults() {
            return new ComboSword();
        }
    }

    public static final class ComboFly {
        public boolean enabled = true;

        @SerializedName("flight_height")
        public double flightHeight = 8.0D;

        @SerializedName("unfold_ticks")
        public int unfoldTicks = 20;

        @SerializedName("takeoff_afterimage_count")
        public int takeoffAfterimageCount = 6;

        @SerializedName("takeoff_shockwave_enabled")
        public boolean takeoffShockwaveEnabled = true;

        @SerializedName("takeoff_shockwave_radius")
        public double takeoffShockwaveRadius = 30.0D;

        @SerializedName("takeoff_shockwave_duration_ticks")
        public int takeoffShockwaveDurationTicks = 8;

        @SerializedName("center_star_y_offset")
        public double centerStarYOffset = -1.0D;

        @SerializedName("center_star_rotation_degrees_per_tick")
        public double centerStarRotationDegreesPerTick = 9.0D;

        @SerializedName("unfold_creative_flying_visual_enabled")
        public boolean unfoldCreativeFlyingVisualEnabled = true;

        @SerializedName("dive_rounds")
        public int diveRounds = 3;

        @SerializedName("dive_ticks")
        public int diveTicks = 24;

        @SerializedName("dive_overshoot_distance")
        public double diveOvershootDistance = 5.0D;

        @SerializedName("dive_target_y_offset")
        public double diveTargetYOffset = -2.0D;

        @SerializedName("dive_track_max_ticks")
        public int diveTrackMaxTicks = 60;

        @SerializedName("dive_track_speed")
        public double diveTrackSpeed = 2.4D;

        @SerializedName("dive_track_turn_degrees_per_tick")
        public double diveTrackTurnDegreesPerTick = 18.0D;

        @SerializedName("dive_track_success_distance")
        public double diveTrackSuccessDistance = 5.0D;

        @SerializedName("dive_track_success_height_tolerance")
        public double diveTrackSuccessHeightTolerance = 1.0D;

        @SerializedName("dive_track_height_distance")
        public double diveTrackHeightDistance = 20.0D;

        @SerializedName("dive_damage")
        public double diveDamage = 30.0D;

        @SerializedName("dive_knockback_horizontal")
        public double diveKnockbackHorizontal = 2.0D;

        @SerializedName("dive_knockback_vertical")
        public double diveKnockbackVertical = 0.05D;

        @SerializedName("dive_hit_radius")
        public double diveHitRadius = 3.0D;

        @SerializedName("damage_cooldown_ticks")
        public int damageCooldownTicks = 20;

        @SerializedName("elytra_refresh_interval_ticks")
        public int elytraRefreshIntervalTicks = 5;

        @SerializedName("dive_spin_enabled")
        public boolean diveSpinEnabled = false;

        @SerializedName("orbit_spin_enabled")
        public boolean orbitSpinEnabled = false;

        @SerializedName("orbit_spin_interval_ticks")
        public int orbitSpinIntervalTicks = 34;

        @SerializedName("orbit_spin_duration_ticks")
        public int orbitSpinDurationTicks = 8;

        @SerializedName("orbit_bank_degrees")
        public double orbitBankDegrees = 24.0D;

        @SerializedName("return_speed")
        public double returnSpeed = 2.0D;

        @SerializedName("return_afterimage_count")
        public int returnAfterimageCount = 4;

        @SerializedName("orbit_radius")
        public double orbitRadius = 20.0D;

        @SerializedName("orbit_speed")
        public double orbitSpeed = 2.0D;

        @SerializedName("orbit_ticks")
        public int orbitTicks = 80;

        @SerializedName("orbit_star_arrow_enabled")
        public boolean orbitStarArrowEnabled = true;

        @SerializedName("orbit_star_arrow_start_tick")
        public int orbitStarArrowStartTick = 10;

        @SerializedName("orbit_star_arrow_end_tick")
        public int orbitStarArrowEndTick = 40;

        @SerializedName("orbit_star_arrow_interval_ticks")
        public int orbitStarArrowIntervalTicks = 1;

        @SerializedName("orbit_star_arrow_count")
        public int orbitStarArrowCount = 1;

        @SerializedName("orbit_star_arrow_speed")
        public double orbitStarArrowSpeed = 1.0D;

        @SerializedName("orbit_star_arrow_lifetime")
        public int orbitStarArrowLifetime = 70;

        @SerializedName("orbit_star_arrow_homing_ticks")
        public int orbitStarArrowHomingTicks = 0;

        @SerializedName("orbit_star_arrow_spread_degrees")
        public double orbitStarArrowSpreadDegrees = 0.0D;

        @SerializedName("orbit_star_arrow_damage")
        public double orbitStarArrowDamage = 10.0D;

        @SerializedName("orbit_star_arrow_explosion_damage_radius")
        public double orbitStarArrowExplosionDamageRadius = 1.0D;

        @SerializedName("orbit_star_arrow_hitbox_size")
        public double orbitStarArrowHitboxSize = 0.5D;

        @SerializedName("orbit_star_arrow_visual_scale")
        public double orbitStarArrowVisualScale = 0.75D;

        @SerializedName("orbit_star_arrow_target_spread")
        public double orbitStarArrowTargetSpread = 3.5D;

        @SerializedName("orbit_star_arrow_spawn_spread")
        public double orbitStarArrowSpawnSpread = 1.4D;

        @SerializedName("orbit_star_arrow_vertical_spread")
        public double orbitStarArrowVerticalSpread = 1.2D;

        @SerializedName("orbit_star_arrow_spawn_y_offset")
        public double orbitStarArrowSpawnYOffset = 1.1D;

        @SerializedName("orbit_star_arrow_curve_enabled")
        public boolean orbitStarArrowCurveEnabled = true;

        @SerializedName("orbit_star_arrow_curve_delay_min_ticks")
        public int orbitStarArrowCurveDelayMinTicks = 3;

        @SerializedName("orbit_star_arrow_curve_delay_random_ticks")
        public int orbitStarArrowCurveDelayRandomTicks = 8;

        @SerializedName("orbit_star_arrow_curve_turn_factor")
        public double orbitStarArrowCurveTurnFactor = 0.16D;

        @SerializedName("orbit_star_arrow_curve_acceleration_ticks")
        public int orbitStarArrowCurveAccelerationTicks = 15;

        @SerializedName("orbit_star_arrow_curve_target_speed")
        public double orbitStarArrowCurveTargetSpeed = 1.0D;

        @SerializedName("orbit_star_arrow_curve_launch_forward_weight")
        public double orbitStarArrowCurveLaunchForwardWeight = 0.0D;

        @SerializedName("orbit_star_arrow_curve_launch_side_weight")
        public double orbitStarArrowCurveLaunchSideWeight = 1.0D;

        @SerializedName("orbit_star_arrow_curve_launch_up_weight")
        public double orbitStarArrowCurveLaunchUpWeight = 2.5D;

        @SerializedName("final_climb_speed")
        public double finalClimbSpeed = 2.0D;

        @SerializedName("final_height")
        public double finalHeight = 60.0D;

        @SerializedName("final_warning_ticks")
        public int finalWarningTicks = 40;

        @SerializedName("final_slam_radius")
        public double finalSlamRadius = 20.0D;

        @SerializedName("final_slam_damage")
        public double finalSlamDamage = 100.0D;

        @SerializedName("final_slam_launch_vertical_velocity")
        public double finalSlamLaunchVerticalVelocity = 20.0D;

        @SerializedName("final_telegraph_color")
        public int finalTelegraphColor = 0x9B3CFF;

        @SerializedName("final_landing_effect_enabled")
        public boolean finalLandingEffectEnabled = true;

        @SerializedName("final_shockwave_radius")
        public double finalShockwaveRadius = 15.0D;

        @SerializedName("final_falling_block_count")
        public int finalFallingBlockCount = 96;

        @SerializedName("final_falling_block_lifetime")
        public int finalFallingBlockLifetime = 20;

        @SerializedName("final_falling_block_wave_count")
        public int finalFallingBlockWaveCount = 5;

        @SerializedName("final_falling_block_wave_interval_ticks")
        public int finalFallingBlockWaveIntervalTicks = 2;

        @SerializedName("final_screen_shake_radius")
        public double finalScreenShakeRadius = 28.0D;

        @SerializedName("final_screen_shake_ticks")
        public int finalScreenShakeTicks = 16;

        @SerializedName("final_screen_shake_intensity")
        public double finalScreenShakeIntensity = 1.6D;

        @SerializedName("final_landing_combo")
        public String finalLandingCombo = "slashblade:aerial_cleave_landing";

        @SerializedName("final_landing_sync_ticks")
        public int finalLandingSyncTicks = 10;

        @SerializedName("final_landing_sheathe_fallback_ticks")
        public int finalLandingSheatheFallbackTicks = 40;

        @SerializedName("pre_sheathe_vulnerable_ticks")
        public int preSheatheVulnerableTicks = 10;

        @SerializedName("final_landing_sheathe_combo_ids")
        public List<String> finalLandingSheatheComboIds = defaultFinalLandingSheatheComboIds();

        @SerializedName("retreat_distance")
        public double retreatDistance = 10.0D;

        private static ComboFly defaults() {
            return new ComboFly();
        }

        private static List<String> defaultFinalLandingSheatheComboIds() {
            List<String> ids = new ArrayList<>();
            ids.add("slashblade:aerial_cleave_end");
            return ids;
        }
    }

    public static final class ComboEvent {
        public String label = "";
        public int tick;
        public String combo;

        public ComboEvent() {
        }

        public ComboEvent(String label, int tick, String combo) {
            this.label = label;
            this.tick = tick;
            this.combo = combo;
        }
    }

    public static final class SlashHitTemplate {
        public String label = "";

        @SerializedName("tick_offset")
        public int tickOffset;

        public float roll;
        public double damage = 1.0D;

        @SerializedName("critical")
        public boolean critical;

        @SerializedName("mute")
        public boolean mute;

        @SerializedName("slash_size")
        public Double slashSize;

        @SerializedName("color")
        public Integer color;

        @SerializedName("yaw_offset_degrees")
        public Double yawOffsetDegrees;

        @SerializedName("hit_range")
        public Double hitRange;

        @SerializedName("hit_angle_degrees")
        public Double hitAngleDegrees;

        @SerializedName("hit_height_tolerance")
        public Double hitHeightTolerance;

        @SerializedName("knockback_horizontal")
        public Double knockbackHorizontal;

        @SerializedName("knockback_vertical")
        public Double knockbackVertical;

        public SlashHitTemplate() {
        }

        public SlashHitTemplate(String label, int tickOffset, float roll, double damage, boolean critical, boolean mute) {
            this.label = label;
            this.tickOffset = tickOffset;
            this.roll = roll;
            this.damage = damage;
            this.critical = critical;
            this.mute = mute;
        }

        public SlashHitEvent resolve(ComboEvent comboEvent) {
            SlashHitEvent event = new SlashHitEvent(
                    resolveLabel(comboEvent, this.label),
                    comboEvent.tick + this.tickOffset,
                    this.roll,
                    this.damage,
                    this.critical,
                    this.mute
            );
            event.slashSize = this.slashSize;
            event.color = this.color;
            event.comboId = comboEvent.combo;
            event.yawOffsetDegrees = this.yawOffsetDegrees;
            event.hitRange = this.hitRange;
            event.hitAngleDegrees = this.hitAngleDegrees;
            event.hitHeightTolerance = this.hitHeightTolerance;
            event.knockbackHorizontal = this.knockbackHorizontal;
            event.knockbackVertical = this.knockbackVertical;
            return event;
        }

        private static String resolveLabel(ComboEvent comboEvent, String hitLabel) {
            String comboLabel = comboEvent.label == null ? "" : comboEvent.label;
            if (isBlank(hitLabel)) {
                return isBlank(comboLabel) ? "hit" : comboLabel + "_hit";
            }
            if (isBlank(comboLabel) || hitLabel.startsWith(comboLabel + "_")) {
                return hitLabel;
            }
            return comboLabel + "_" + hitLabel;
        }
    }

    public static final class SlashHitEvent {
        public String label = "";
        public int tick;
        public float roll;
        public double damage = 1.0D;

        @SerializedName("combo_id")
        public String comboId = "";

        @SerializedName("critical")
        public boolean critical;

        @SerializedName("mute")
        public boolean mute;

        @SerializedName("slash_size")
        public Double slashSize;

        @SerializedName("color")
        public Integer color;

        @SerializedName("yaw_offset_degrees")
        public Double yawOffsetDegrees;

        @SerializedName("hit_range")
        public Double hitRange;

        @SerializedName("hit_angle_degrees")
        public Double hitAngleDegrees;

        @SerializedName("hit_height_tolerance")
        public Double hitHeightTolerance;

        @SerializedName("knockback_horizontal")
        public Double knockbackHorizontal;

        @SerializedName("knockback_vertical")
        public Double knockbackVertical;

        public SlashHitEvent() {
        }

        public SlashHitEvent(String label, int tick, float roll, double damage, boolean critical, boolean mute) {
            this.label = label;
            this.tick = tick;
            this.roll = roll;
            this.damage = damage;
            this.critical = critical;
            this.mute = mute;
        }

        public double resolveSlashSize(double fallback) {
            return this.slashSize == null ? fallback : this.slashSize;
        }

        public int resolveColor(int fallback) {
            return this.color == null ? fallback : this.color;
        }

        public double resolveYawOffsetDegrees(double fallback) {
            return this.yawOffsetDegrees == null ? fallback : this.yawOffsetDegrees;
        }

        public double resolveHitRange(double fallback) {
            return this.hitRange == null ? fallback : this.hitRange;
        }

        public double resolveHitAngleDegrees(double fallback) {
            return this.hitAngleDegrees == null ? fallback : this.hitAngleDegrees;
        }

        public double resolveHitHeightTolerance(double fallback) {
            return this.hitHeightTolerance == null ? fallback : this.hitHeightTolerance;
        }

        public double resolveKnockbackHorizontal(double fallback) {
            return this.knockbackHorizontal == null ? fallback : this.knockbackHorizontal;
        }

        public double resolveKnockbackVertical(double fallback) {
            return this.knockbackVertical == null ? fallback : this.knockbackVertical;
        }
    }
}
