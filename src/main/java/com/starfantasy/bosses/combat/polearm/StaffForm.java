package com.starfantasy.bosses.combat.polearm;

import net.minecraft.world.item.ItemStack;

public enum StaffForm {
    STAR("star", 1.0, 24, 18, 18),
    BEAM("beam", 1.1, 12, 12, 9);

    private static final String KEY = "starfantasy_bosses:staff_form";
    private final String id;
    final double rangedScale;
    final int reach, sweepReach;
    public final int sweepTicks;

    StaffForm(String id, double rangedScale, int reach, int sweepReach, int sweepTicks) {
        this.id = id;
        this.rangedScale = rangedScale;
        this.reach = reach;
        this.sweepReach = sweepReach;
        this.sweepTicks = sweepTicks;
    }

    public static StaffForm current(ItemStack staff) {
        var tag = staff.getTag();
        return tag != null && BEAM.id.equals(tag.getString(KEY)) ? BEAM : STAR;
    }

    static StaffForm toggle(ItemStack staff) {
        StaffForm next = current(staff) == STAR ? BEAM : STAR;
        staff.getOrCreateTag().putString(KEY, next.id);
        return next;
    }
}
