package com.starfantasy.mirrorboss.entity;

import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;

import java.util.ArrayList;
import java.util.List;

final class MirrorBossSkillSelector {
    private final MirrorBossEntity boss;
    private final MirrorBossSkillSet skills;
    private int sequenceIndex;

    MirrorBossSkillSelector(MirrorBossEntity boss, MirrorBossSkillSet skills) {
        this.boss = boss;
        this.skills = skills;
    }

    void resetSequence() {
        this.sequenceIndex = 0;
    }

    boolean tryStart(MirrorBossSkillConfig.Combo1 combo1,
                     MirrorBossSkillConfig.Combo2 combo2,
                     MirrorBossSkillConfig.Combo3 combo3,
                     MirrorBossSkillConfig.Combo4 combo4,
                     MirrorBossSkillConfig.Combo5 combo5,
                     MirrorBossSkillConfig.ComboSword comboSword,
                     MirrorBossSkillConfig.ComboFly comboFly,
                     MirrorBossSkillConfig.ComboFuture comboFuture,
                     MirrorBossSkillConfig.Settings settings,
                     String reason) {
        List<String> enabledSkills = this.enabledSkills(combo1, combo2, combo3, combo4, combo5, comboSword,
                comboFly, comboFuture, settings);
        if (enabledSkills.isEmpty()) {
            this.boss.debugMirror("Mirror boss {} no enabled mirror skill for reason={}.", this.boss.getUUID(), reason);
            return false;
        }

        return this.tryStartSequence(enabledSkills, combo1, combo2, combo3, combo4, combo5, comboSword,
                comboFly, comboFuture, settings, reason);
    }

    boolean tryStartSpecific(String skillId,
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
        if (skillId == null || skillId.isBlank()) {
            return false;
        }
        boolean started = this.skills.startById(skillId, combo1, combo2, combo3, combo4, combo5, comboSword, comboFly,
                comboFuture, settings, reason);
        this.boss.debugMirror("Mirror boss {} selected forced skill={} reason={} started={}.",
                this.boss.getUUID(), skillId, reason, started);
        return started;
    }

    private List<String> enabledSkills(MirrorBossSkillConfig.Combo1 combo1,
                                       MirrorBossSkillConfig.Combo2 combo2,
                                       MirrorBossSkillConfig.Combo3 combo3,
                                       MirrorBossSkillConfig.Combo4 combo4,
                                       MirrorBossSkillConfig.Combo5 combo5,
                                       MirrorBossSkillConfig.ComboSword comboSword,
                                       MirrorBossSkillConfig.ComboFly comboFly,
                                       MirrorBossSkillConfig.ComboFuture comboFuture,
                                       MirrorBossSkillConfig.Settings settings) {
        if (this.boss.usesMirrorTestSkillSelectionOrder()) {
            return this.configuredEnabledSkills(combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture, settings);
        }

        List<String> enabled = new ArrayList<>();
        int phase = Math.max(1, this.boss.getMirrorPhase());
        if (phase >= 4) {
            this.addIfAvailable(enabled, "combo_future", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
        } else if (phase >= 3) {
            this.addIfAvailable(enabled, "combo1_ph2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo2_ph2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo3_ph2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo4_ph2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo5_ph2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
        } else {
            this.addIfAvailable(enabled, "combo1", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo2", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo3", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo4", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
            this.addIfAvailable(enabled, "combo5", phase, combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture);
        }
        return enabled;
    }

    private List<String> configuredEnabledSkills(MirrorBossSkillConfig.Combo1 combo1,
                                                 MirrorBossSkillConfig.Combo2 combo2,
                                                 MirrorBossSkillConfig.Combo3 combo3,
                                                 MirrorBossSkillConfig.Combo4 combo4,
                                                 MirrorBossSkillConfig.Combo5 combo5,
                                                 MirrorBossSkillConfig.ComboSword comboSword,
                                                 MirrorBossSkillConfig.ComboFly comboFly,
                                                 MirrorBossSkillConfig.ComboFuture comboFuture,
                                                 MirrorBossSkillConfig.Settings settings) {
        List<String> enabled = new ArrayList<>();
        for (String skillId : settings.skillSelectionOrder) {
            this.addIfAvailable(enabled, normalizeSkillId(skillId), -1, combo1, combo2, combo3, combo4, combo5,
                    comboSword, comboFly, comboFuture);
        }
        return enabled;
    }

    private void addIfAvailable(List<String> enabled,
                                String skillId,
                                int phase,
                                MirrorBossSkillConfig.Combo1 combo1,
                                MirrorBossSkillConfig.Combo2 combo2,
                                MirrorBossSkillConfig.Combo3 combo3,
                                MirrorBossSkillConfig.Combo4 combo4,
                                MirrorBossSkillConfig.Combo5 combo5,
                                MirrorBossSkillConfig.ComboSword comboSword,
                                MirrorBossSkillConfig.ComboFly comboFly,
                                MirrorBossSkillConfig.ComboFuture comboFuture) {
        if (skillId.isBlank() || phase >= 0 && !isAllowedInPhase(skillId, phase) || enabled.contains(skillId)) {
            return;
        }
        if ("combo1".equals(skillId) && combo1.enabled) {
            enabled.add("combo1");
        } else if ("combo1_ph2".equals(skillId) && combo1.enabled) {
            enabled.add("combo1_ph2");
        } else if ("combo2".equals(skillId) && combo2.enabled) {
            enabled.add("combo2");
        } else if ("combo2_ph2".equals(skillId) && combo2.enabled) {
            enabled.add("combo2_ph2");
        } else if ("combo3".equals(skillId) && combo3.enabled) {
            enabled.add("combo3");
        } else if ("combo3_ph2".equals(skillId) && combo3.enabled) {
            enabled.add("combo3_ph2");
        } else if ("combo4".equals(skillId) && combo4.enabled) {
            enabled.add("combo4");
        } else if ("combo4_ph2".equals(skillId) && combo4.enabled) {
            enabled.add("combo4_ph2");
        } else if ("combo5".equals(skillId) && combo5.enabled) {
            enabled.add("combo5");
        } else if ("combo5_ph2".equals(skillId) && combo5.enabled) {
            enabled.add("combo5_ph2");
        } else if ("combo_sword".equals(skillId) && comboSword.enabled) {
            enabled.add("combo_sword");
        } else if ("combo_fly".equals(skillId) && comboFly.enabled) {
            enabled.add("combo_fly");
        } else if ("combo_future".equals(skillId) && comboFuture.enabled) {
            enabled.add("combo_future");
        } else if ("combo_end".equals(skillId)) {
            enabled.add("combo_end");
        }
    }

    private static boolean isAllowedInPhase(String skillId, int phase) {
        if (phase >= 4) {
            return "combo_future".equals(skillId);
        }
        if ("combo_future".equals(skillId) || "combo_end".equals(skillId)) {
            return false;
        }
        if (phase < 3 && ("combo_fly".equals(skillId) || "combo_sword".equals(skillId))) {
            return false;
        }
        if (phase < 2 && skillId.endsWith("_ph2")) {
            return false;
        }
        return true;
    }

    private static String normalizeSkillId(String skillId) {
        return skillId == null ? "" : skillId.trim().toLowerCase();
    }

    private boolean tryStartSequence(List<String> enabledSkills,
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
        for (int attempts = 0; attempts < enabledSkills.size(); attempts++) {
            int index = Math.floorMod(this.sequenceIndex, enabledSkills.size());
            this.sequenceIndex = index + 1;
            String skillId = enabledSkills.get(index);
            if (this.skills.startById(skillId, combo1, combo2, combo3, combo4, combo5, comboSword, comboFly,
                    comboFuture, settings, reason)) {
                this.boss.debugMirror("Mirror boss {} selected skill mode=sequence skill={} reason={}.",
                        this.boss.getUUID(), skillId, reason);
                return true;
            }
        }
        return false;
    }
}
