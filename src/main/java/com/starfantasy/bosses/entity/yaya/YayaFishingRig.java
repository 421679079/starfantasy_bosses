package com.starfantasy.bosses.entity.yaya;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.ItemStackHandler;

record YayaFishingRig(int lure, int luck, boolean lava, double doubleCatch, double durabilityProtection,
                      int lineColor, int bobberColor, AquaApi aqua) {
    private static final int DEFAULT_LINE = 0x43403A, DEFAULT_BOBBER = 0xFFFFFF;
    private static final AquaApi AQUACULTURE = AquaApi.load();

    static YayaFishingRig inspect(ItemStack rod) {
        int lure = EnchantmentHelper.getFishingSpeedBonus(rod);
        int luck = EnchantmentHelper.getFishingLuckBonus(rod);
        if (AQUACULTURE != null && AQUACULTURE.rodType().isInstance(rod.getItem())) {
            try {
                return AQUACULTURE.read(rod, lure, luck);
            } catch (ReflectiveOperationException | LinkageError exception) {
                LogUtils.getLogger().debug("Could not read Aquaculture fishing equipment", exception);
            }
        }
        return new YayaFishingRig(lure, luck, false, 0, 0, DEFAULT_LINE, DEFAULT_BOBBER, null);
    }

    void consumeBait(ItemStack rod, RandomSource random) {
        if (aqua == null) return;
        try {
            ItemStackHandler inventory = (ItemStackHandler)aqua.handler().invoke(null, rod);
            ItemStack bait = inventory.getStackInSlot(1).copy();
            if (bait.isEmpty()) return;
            if (!bait.isDamageableItem() || bait.hurt(1, random, null)) {
                bait.shrink(1);
                bait.setDamageValue(0);
            }
            inventory.setStackInSlot(1, bait);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LogUtils.getLogger().debug("Could not consume Aquaculture fishing bait", exception);
        }
    }

    private record AquaApi(Class<?> rodType, Class<?> baitType, Method tier, Object neptunium,
                           Method hook, Method bait, Method line, Method bobber, Method handler,
                           Method speed, Method fluids, Method luck, Method doubleCatch, Method durability) {
        static AquaApi load() {
            if (!ModList.get().isLoaded("aquaculture")) return null;
            try {
                Class<?> rod = Class.forName("com.teammetallurgy.aquaculture.item.AquaFishingRodItem");
                Class<?> bait = Class.forName("com.teammetallurgy.aquaculture.api.bait.IBaitItem");
                Class<?> hook = Class.forName("com.teammetallurgy.aquaculture.api.fishing.Hook");
                Object tiers = Class.forName("com.teammetallurgy.aquaculture.api.AquacultureAPI").getField("MATS").get(null);
                Object neptunium = tiers.getClass().getField("NEPTUNIUM").get(tiers);
                return new AquaApi(rod, bait, rod.getMethod("getTier"), neptunium,
                        rod.getMethod("getHookType", ItemStack.class), rod.getMethod("getBait", ItemStack.class),
                        rod.getMethod("getFishingLine", ItemStack.class), rod.getMethod("getBobber", ItemStack.class),
                        rod.getMethod("getHandler", ItemStack.class), bait.getMethod("getLureSpeedModifier"),
                        hook.getMethod("getFluids"), hook.getMethod("getLuckModifier"), hook.getMethod("getDoubleCatchChance"),
                        hook.getMethod("getDurabilityChance"));
            } catch (ReflectiveOperationException | LinkageError exception) {
                LogUtils.getLogger().warn("Aquaculture fishing equipment API is unavailable for Yaya", exception);
                return null;
            }
        }

        YayaFishingRig read(ItemStack rod, int lure, int luckBonus) throws ReflectiveOperationException {
            if (tier.invoke(rod.getItem()) == neptunium) lure++;
            ItemStack baitStack = (ItemStack)bait.invoke(null, rod);
            if (baitType.isInstance(baitStack.getItem())) lure += (int)speed.invoke(baitStack.getItem());
            Object equipment = hook.invoke(null, rod);
            boolean lava = ((List<?>)fluids.invoke(equipment)).contains(FluidTags.LAVA);
            return new YayaFishingRig(Math.min(lure, 5), luckBonus + Math.max(0, (int)luck.invoke(equipment)), lava,
                    (double)doubleCatch.invoke(equipment), (double)durability.invoke(equipment),
                    color((ItemStack)line.invoke(null, rod), DEFAULT_LINE), color((ItemStack)bobber.invoke(null, rod), DEFAULT_BOBBER),
                    this);
        }

        private static int color(ItemStack stack, int fallback) {
            return stack.getItem() instanceof DyeableLeatherItem dyeable ? dyeable.getColor(stack) : fallback;
        }
    }
}
