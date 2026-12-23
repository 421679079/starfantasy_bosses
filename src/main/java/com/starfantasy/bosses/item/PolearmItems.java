package com.starfantasy.bosses.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.entity.PartEntity;
import net.minecraft.world.item.ItemStack;

public final class PolearmItems {
    public static int effectColor(ItemStack weapon) {
        var overrides = weapon.getTag();
        if (overrides != null && overrides.contains("StarFantasyEffectColor", net.minecraft.nbt.Tag.TAG_INT))
            return overrides.getInt("StarFantasyEffectColor") & 0xFFFFFF;
        return WeaponProfiles.effectColor(weapon);
    }

    private PolearmItems() {}

    public static boolean canPlunge(Player player) {
        return inPlungeAir(player) && hasClearance(player, 1.00001);
    }

    public static boolean inSustainedFlightOrWater(Player player) {
        return !player.onGround() && !player.isPassenger() && !player.isSpectator() && !player.isFallFlying()
                && (player.getAbilities().flying || player.isEyeInFluidType(ForgeMod.WATER_TYPE.get()));
    }

    public static boolean inSweepAir(Player player) {
        return inPlungeAir(player) || inSustainedFlightOrWater(player) && !player.isInLava();
    }

    public static boolean inPlungeAir(Player player) {
        return !player.onGround() && !player.isPassenger() && !player.isSpectator()
                && !player.isInWaterOrBubble() && !player.isInLava() && !player.onClimbable() && !player.isFallFlying();
    }

    public static boolean hasClearance(Player player, double depth) {
        AABB box = player.getBoundingBox();
        AABB below = new AABB(box.minX + 1e-5, box.minY - depth, box.minZ + 1e-5,
                box.maxX - 1e-5, box.minY, box.maxZ - 1e-5);
        return !player.level().getBlockCollisions(player, below).iterator().hasNext();
    }

    public static boolean comboTarget(Entity target) {
        return target instanceof LivingEntity || target instanceof PartEntity<?> part && part.getParent() instanceof LivingEntity;
    }

    public static boolean hasMoveset(ItemStack stack) {
        return WeaponProfiles.type(stack) != null;
    }

    public static boolean isHalberd(ItemStack stack) {
        return WeaponProfiles.type(stack) == WeaponProfiles.Type.HALBERD;
    }

    public static boolean isSpear(ItemStack stack) {
        return WeaponProfiles.type(stack) == WeaponProfiles.Type.SPEAR;
    }

    public static boolean isStaff(ItemStack stack) {
        return WeaponProfiles.type(stack) == WeaponProfiles.Type.STAFF;
    }
}
