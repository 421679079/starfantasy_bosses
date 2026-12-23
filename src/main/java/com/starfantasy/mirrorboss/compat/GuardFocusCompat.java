package com.starfantasy.mirrorboss.compat;

import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.ModList;

public final class GuardFocusCompat {
    private static boolean checked;
    private static Method clear;
    private GuardFocusCompat() {}

    public static void clearExtraInvulnerability(LivingEntity target) {
        if (!checked) {
            checked = true;
            if (ModList.get().isLoaded("starfantasy_goety")) {
                try {
                    clear = Class.forName("com.starfantasy.goety.magic.guard.GuardInvulnerability")
                            .getMethod("clear", LivingEntity.class);
                } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                }
            }
        }
        if (clear == null) return;
        try { clear.invoke(null, target); }
        catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Unable to clear guard focus extra immunity", e);
        }
    }
}
