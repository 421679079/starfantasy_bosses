package com.starfantasy.mirrorboss.entity;

import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo1Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo1Phase2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo2Phase2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo3Phase2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo3Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo4Phase2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo4Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo5Phase2Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossCombo5Skill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossComboEndSkill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossComboFlySkill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossComboFutureSkill;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossComboSwordSkill;
import net.minecraft.server.level.ServerPlayer;

final class MirrorBossSkillSet {
    private final MirrorBossEntity boss;
    private final MirrorBossCombo1Skill combo1Skill;
    private final MirrorBossCombo1Phase2Skill combo1Phase2Skill;
    private final MirrorBossCombo2Skill combo2Skill;
    private final MirrorBossCombo2Phase2Skill combo2Phase2Skill;
    private final MirrorBossCombo3Skill combo3Skill;
    private final MirrorBossCombo3Phase2Skill combo3Phase2Skill;
    private final MirrorBossCombo4Skill combo4Skill;
    private final MirrorBossCombo4Phase2Skill combo4Phase2Skill;
    private final MirrorBossCombo5Skill combo5Skill;
    private final MirrorBossCombo5Phase2Skill combo5Phase2Skill;
    private final MirrorBossComboSwordSkill comboSwordSkill;
    private final MirrorBossComboFlySkill comboFlySkill;
    private final MirrorBossComboFutureSkill comboFutureSkill;
    private final MirrorBossComboEndSkill comboEndSkill;

    MirrorBossSkillSet(MirrorBossEntity boss) {
        this.boss = boss;
        this.combo1Skill = new MirrorBossCombo1Skill(boss);
        this.combo1Phase2Skill = new MirrorBossCombo1Phase2Skill(boss);
        this.combo2Skill = new MirrorBossCombo2Skill(boss);
        this.combo2Phase2Skill = new MirrorBossCombo2Phase2Skill(boss);
        this.combo3Skill = new MirrorBossCombo3Skill(boss);
        this.combo3Phase2Skill = new MirrorBossCombo3Phase2Skill(boss);
        this.combo4Skill = new MirrorBossCombo4Skill(boss);
        this.combo4Phase2Skill = new MirrorBossCombo4Phase2Skill(boss);
        this.combo5Skill = new MirrorBossCombo5Skill(boss);
        this.combo5Phase2Skill = new MirrorBossCombo5Phase2Skill(boss);
        this.comboSwordSkill = new MirrorBossComboSwordSkill(boss);
        this.comboFlySkill = new MirrorBossComboFlySkill(boss);
        this.comboFutureSkill = new MirrorBossComboFutureSkill(boss);
        this.comboEndSkill = new MirrorBossComboEndSkill(boss);
    }

    void resetRuntime() {
        this.combo1Skill.resetRuntime();
        this.combo1Phase2Skill.resetRuntime();
        this.combo2Skill.resetRuntime();
        this.combo2Phase2Skill.resetRuntime();
        this.combo3Skill.resetRuntime();
        this.combo3Phase2Skill.resetRuntime();
        this.combo4Skill.resetRuntime();
        this.combo4Phase2Skill.resetRuntime();
        this.combo5Skill.resetRuntime();
        this.combo5Phase2Skill.resetRuntime();
        this.comboSwordSkill.resetRuntime();
        this.comboFlySkill.resetRuntime();
        this.comboFutureSkill.resetRuntime();
        this.comboEndSkill.resetRuntime();
    }

    boolean isAnyActive() {
        return this.isCombo1Active()
                || this.isCombo1Phase2Active()
                || this.isCombo2Active()
                || this.isCombo2Phase2Active()
                || this.isCombo3Active()
                || this.isCombo3Phase2Active()
                || this.isCombo4Active()
                || this.isCombo4Phase2Active()
                || this.isCombo5Active()
                || this.isCombo5Phase2Active()
                || this.isComboSwordActive()
                || this.isComboFlyActive()
                || this.isComboFutureActive()
                || this.isComboEndActive();
    }

    boolean tickActive(MirrorBossSkillConfig.Combo1 combo1,
                       MirrorBossSkillConfig.Combo2 combo2,
                       MirrorBossSkillConfig.Combo3 combo3,
                       MirrorBossSkillConfig.Combo4 combo4,
                       MirrorBossSkillConfig.Combo5 combo5,
                       MirrorBossSkillConfig.ComboSword comboSword,
                       MirrorBossSkillConfig.ComboFly comboFly,
                       MirrorBossSkillConfig.ComboFuture comboFuture,
                       MirrorBossSkillConfig.Settings settings) {
        if (this.combo1Skill.isActive()) {
            this.combo1Skill.tickActive(combo1, settings);
            return true;
        }
        if (this.combo1Phase2Skill.isActive()) {
            this.combo1Phase2Skill.tickActive(combo1, combo5, settings);
            return true;
        }
        if (this.combo2Skill.isActive()) {
            this.combo2Skill.tickActive(combo2, settings);
            return true;
        }
        if (this.combo2Phase2Skill.isActive()) {
            this.combo2Phase2Skill.tickActive(combo2, settings);
            return true;
        }
        if (this.combo3Skill.isActive()) {
            this.combo3Skill.tickActive(combo3, settings);
            return true;
        }
        if (this.combo3Phase2Skill.isActive()) {
            this.combo3Phase2Skill.tickActive(combo3, combo5, settings);
            return true;
        }
        if (this.combo4Skill.isActive()) {
            this.combo4Skill.tickActive(combo4, settings);
            return true;
        }
        if (this.combo4Phase2Skill.isActive()) {
            this.combo4Phase2Skill.tickActive(combo3, combo4, combo5, settings);
            return true;
        }
        if (this.combo5Skill.isActive()) {
            this.combo5Skill.tickActive(combo5, settings);
            return true;
        }
        if (this.combo5Phase2Skill.isActive()) {
            this.combo5Phase2Skill.tickActive(combo5, settings);
            return true;
        }
        if (this.comboSwordSkill.isActive()) {
            this.comboSwordSkill.tickActive(comboSword, settings);
            return true;
        }
        if (this.comboFlySkill.isActive()) {
            this.comboFlySkill.tickActive(comboFly, settings);
            return true;
        }
        if (this.comboFutureSkill.isActive()) {
            this.comboFutureSkill.tickActive(comboFuture, settings);
            return true;
        }
        if (this.comboEndSkill.isActive()) {
            this.comboEndSkill.tickActive(comboFly, settings);
            return true;
        }
        return false;
    }

    boolean startById(String skillId,
                      MirrorBossSkillConfig.Combo1 combo1,
                      MirrorBossSkillConfig.Combo2 combo2,
                      MirrorBossSkillConfig.Combo3 combo3,
                      MirrorBossSkillConfig.Combo4 combo4,
                      MirrorBossSkillConfig.Combo5 combo5,
                      MirrorBossSkillConfig.ComboSword comboSword,
                      MirrorBossSkillConfig.ComboFly comboFly,
                      MirrorBossSkillConfig.ComboFuture comboFuture,
                      MirrorBossSkillConfig.Settings settings,
                      String reason) {
        if ("combo_future".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo_future", this.comboFutureSkill.start(comboFuture, settings, reason),
                    reason);
        }
        if ("combo_end".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo_end", this.comboEndSkill.start(comboFly, settings, reason), reason);
        }
        if ("combo1_ph2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo1_ph2", this.combo1Phase2Skill.start(combo1, combo5, settings, reason),
                    reason);
        }
        if ("combo2_ph2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo2_ph2", this.combo2Phase2Skill.start(combo2, settings, reason), reason);
        }
        if ("combo_fly".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo_fly", this.comboFlySkill.start(comboFly, settings, reason), reason);
        }
        if ("combo_sword".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo_sword", this.comboSwordSkill.start(comboSword, settings, reason), reason);
        }
        if ("combo5".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo5", this.combo5Skill.start(combo5, settings, reason), reason);
        }
        if ("combo5_ph2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo5_ph2", this.combo5Phase2Skill.start(combo5, settings, reason), reason);
        }
        if ("combo4".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo4", this.combo4Skill.start(combo4, settings, reason), reason);
        }
        if ("combo4_ph2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo4_ph2",
                    this.combo4Phase2Skill.start(combo3, combo4, combo5, settings, reason), reason);
        }
        if ("combo3".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo3", this.combo3Skill.start(combo3, settings, reason), reason);
        }
        if ("combo3_ph2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo3_ph2", this.combo3Phase2Skill.start(combo3, combo5, settings, reason),
                    reason);
        }
        if ("combo2".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo2", this.combo2Skill.start(combo2, settings, reason), reason);
        }
        if ("combo1".equalsIgnoreCase(skillId)) {
            return this.reportStarted("combo1", this.combo1Skill.start(combo1, settings, reason), reason);
        }
        return false;
    }

    private boolean reportStarted(String skillId, boolean started, String reason) {
        if (started) {
            this.boss.startMirrorSkillDamageTracking(skillId, reason);
        }
        return started;
    }

    boolean isCombo1Active() {
        return this.combo1Skill.isActive();
    }

    boolean isCombo1Phase2Active() {
        return this.combo1Phase2Skill.isActive();
    }

    boolean isCombo2Active() {
        return this.combo2Skill.isActive();
    }

    boolean isCombo2Phase2Active() {
        return this.combo2Phase2Skill.isActive();
    }

    boolean isCombo3Active() {
        return this.combo3Skill.isActive();
    }

    boolean isCombo3Phase2Active() {
        return this.combo3Phase2Skill.isActive();
    }

    boolean isCombo4Active() {
        return this.combo4Skill.isActive();
    }

    boolean isCombo4Phase2Active() {
        return this.combo4Phase2Skill.isActive();
    }

    boolean isCombo5Active() {
        return this.combo5Skill.isActive();
    }

    boolean isCombo5Phase2Active() {
        return this.combo5Phase2Skill.isActive();
    }

    boolean isComboFlyActive() {
        return this.comboFlySkill.isActive();
    }

    boolean isComboSwordActive() {
        return this.comboSwordSkill.isActive();
    }

    boolean isComboFutureActive() {
        return this.comboFutureSkill.isActive();
    }

    boolean handleComboFutureJumpInput(ServerPlayer player) {
        return this.comboFutureSkill.handleJumpInput(player);
    }

    boolean handleComboFutureWrongShadowAttack(ServerPlayer player, MirrorBossFutureShadowEntity shadow) {
        return this.comboFutureSkill.handleWrongShadowAttack(player, shadow);
    }

    boolean isComboEndActive() {
        return this.comboEndSkill.isActive();
    }
}
