package com.starfantasy.bosses.compat;

import com.starfantasy.bosses.config.FleurdelysSwordSettings;
import com.starfantasy.bosses.item.FleurdelysSwordItem;
import com.starfantasy.bosses.item.PolearmItems;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Constructor;
import java.util.WeakHashMap;
import net.minecraft.world.item.ItemStack;

public final class FleurdelysBetterCombatCompat {
    private record Cached(double range, Object attributes) {}
    private static final WeakHashMap<Object, Cached> CACHE = new WeakHashMap<>();
    private static boolean warned;
    public static synchronized Object attributes(ItemStack stack, Object original) {
        if (original == null || PolearmItems.hasMoveset(stack)) return null;
        if (!(stack.getItem() instanceof FleurdelysSwordItem)) return original;
        double range = FleurdelysSwordSettings.current().entityReach();
        Cached cached = CACHE.get(original);
        if (cached != null && cached.range == range) return cached.attributes;
        try {
            Class<?> type = original.getClass();
            Object attacks = type.getMethod("attacks").invoke(original);
            Constructor<?> constructor = type.getConstructor(double.class, String.class, String.class, Boolean.class, String.class, attacks.getClass());
            Object adjusted = constructor.newInstance(range, type.getMethod("pose").invoke(original),
                    type.getMethod("offHandPose").invoke(original), type.getMethod("two_handed").invoke(original),
                    type.getMethod("category").invoke(original), attacks);
            CACHE.put(original, new Cached(range, adjusted));
            return adjusted;
        } catch (ReflectiveOperationException | RuntimeException error) {
            if (!warned) { warned = true; LogUtils.getLogger().warn("Fleurdelys: unsupported Better Combat attributes API; retaining datapack range", error); }
            return original;
        }
    }
    private FleurdelysBetterCombatCompat() {}
}
