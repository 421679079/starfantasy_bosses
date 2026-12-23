package com.starfantasy.mirrorboss.compat.ysm;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class YsmCompat {
    public static final String MODID = "yes_steve_model";
    private static final String YSM_EVENT_HANDLER_CLASS = "com.elfmcys.yesstevemodel.OoOoOOOOO0ooooo0O0ooo000";
    private static final String YSM_SYNC_METHOD = "Oo0Oo0o00O00Oo0OOoOOoooo";

    private static Method syncEntityFromPlayerMethod;
    private static boolean lookupAttempted;
    private static boolean lookupWarned;
    private static boolean invokeWarned;

    private YsmCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MODID);
    }

    public static void syncEntityFromPlayer(Entity entity, ServerPlayer player) {
        if (!isLoaded() || entity.level().isClientSide) {
            return;
        }

        Method method = getSyncEntityFromPlayerMethod();
        if (method == null) {
            return;
        }

        try {
            method.invoke(null, entity, player);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            if (!invokeWarned) {
                invokeWarned = true;
                Throwable cause = exception instanceof InvocationTargetException invocation
                        ? invocation.getTargetException()
                        : exception;
                StarFantasyMirrorBossMod.LOGGER.warn("Failed to sync YSM model from player {} to mirror boss {}.",
                        player.getGameProfile().getName(), entity.getStringUUID(), cause);
            }
        }
    }

    private static Method getSyncEntityFromPlayerMethod() {
        if (lookupAttempted) {
            return syncEntityFromPlayerMethod;
        }

        lookupAttempted = true;
        syncEntityFromPlayerMethod = findSyncMethod(YSM_EVENT_HANDLER_CLASS);
        if (syncEntityFromPlayerMethod == null && !lookupWarned) {
            lookupWarned = true;
            StarFantasyMirrorBossMod.LOGGER.warn("YSM is loaded, but mirror boss could not find the YSM entity sync hook.");
        }
        return syncEntityFromPlayerMethod;
    }

    private static Method findSyncMethod(String className) {
        try {
            Class<?> handlerClass = Class.forName(className);
            Method method = handlerClass.getDeclaredMethod(YSM_SYNC_METHOD, Entity.class, ServerPlayer.class);
            method.setAccessible(true);
            return method;
        } catch (ClassNotFoundException | NoSuchMethodException exception) {
            return null;
        }
    }
}
