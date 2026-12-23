package com.starfantasy.bosses.combat.polearm;

import net.minecraftforge.common.ForgeConfigSpec;

public final class PolearmTimingConfig {
    public static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.DoubleValue STAFF_BASE_ATTACK_SPEED;
    static final ForgeConfigSpec.DoubleValue STAFF_AIM_PADDING;
    static final ForgeConfigSpec.DoubleValue SPEAR_BASE_ATTACK_SPEED;
    static final ForgeConfigSpec.DoubleValue HALBERD_BASE_ATTACK_SPEED;

    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.push("staff");
        STAFF_BASE_ATTACK_SPEED = builder.defineInRange("baseAttackSpeed", 1.0, 0.1, 10.0);
        STAFF_AIM_PADDING = builder.comment("法杖辅助瞄准时目标判定箱每侧扩大的格数。设为 0 仅选取准星直接瞄准的目标。")
                .defineInRange("aimPadding", 2.0, 0.0, 4.0);
        builder.pop();
        builder.push("spear");
        SPEAR_BASE_ATTACK_SPEED = builder.comment("长枪使用原始连段时序时的攻击速度")
                .defineInRange("baseAttackSpeed", 1.0, 0.1, 10.0);
        builder.pop();
        builder.push("halberd");
        HALBERD_BASE_ATTACK_SPEED = builder.comment("战戟使用原始连段时序时的攻击速度，包括派生连刺")
                .defineInRange("baseAttackSpeed", 1.0, 0.1, 10.0);
        builder.pop();
        SPEC = builder.build();
    }

    private PolearmTimingConfig() {}
}
