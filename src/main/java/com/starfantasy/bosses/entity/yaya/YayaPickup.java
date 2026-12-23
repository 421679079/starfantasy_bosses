package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.mixin.YayaItemEntityAccessor;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

final class YayaPickup {
    static final String DOLL_REWARD = "StarFantasyYayaDollReward";
    private static final double RADIUS = 3;
    private static final double REACH = .7;

    static long collect(YayaEntity pet, boolean items, boolean experience) {
        var level = pet.level();
        var search = pet.getBoundingBox().inflate(RADIUS);
        var center = pet.position().add(0, .35, 0);
        if (items) {
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, search)) {
                if (item.getPersistentData().getBoolean(DOLL_REWARD)) continue;
                UUID recipient = ((YayaItemEntityAccessor)item).starfantasy$pickupTarget();
                if (item.hasPickUpDelay() || (recipient != null && !recipient.equals(pet.getOwnerUUID()))
                        || !pet.backpack().canAddItem(item.getItem())) continue;
                if (pull(pet, item, center)) {
                    ItemStack remainder = pet.backpack().addItem(item.getItem());
                    if (remainder.isEmpty()) item.discard();
                    else item.setItem(remainder);
                }
            }
        }
        long collected = 0;
        if (experience) {
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, search)) {
                if (pull(pet, orb, center)) {
                    CompoundTag orbData = new CompoundTag();
                    orb.addAdditionalSaveData(orbData);
                    long points = (long)orb.getValue() * Math.max(1, orbData.getInt("Count"));
                    collected += mendHands(pet, points);
                    orb.discard();
                }
            }
        }
        return collected;
    }

    private static long mendHands(YayaEntity pet, long points) {
        ItemStack main = pet.getMainHandItem(), off = pet.getOffhandItem();
        boolean mendMain = canMend(main), mendOff = canMend(off);
        if (mendMain && mendOff && pet.getRandom().nextBoolean()) {
            return mend(main, mend(off, points));
        }
        if (mendMain) points = mend(main, points);
        return mendOff ? mend(off, points) : points;
    }

    private static boolean canMend(ItemStack stack) {
        return stack.isDamaged() && stack.getEnchantmentLevel(Enchantments.MENDING) > 0;
    }

    private static long mend(ItemStack stack, long points) {
        double ratio = stack.getXpRepairRatio();
        if (points <= 0 || !Double.isFinite(ratio) || ratio <= 0) return points;
        int repaired = (int)Math.min(stack.getDamageValue(), points * ratio);
        stack.setDamageValue(stack.getDamageValue() - repaired);
        return points - Math.min(points, (long)(repaired / ratio));
    }

    private static boolean pull(YayaEntity pet, Entity drop, Vec3 center) {
        Vec3 offset = center.subtract(drop.position());
        double distance = offset.lengthSqr();
        if (distance > RADIUS * RADIUS || !pet.hasLineOfSight(drop)) return false;
        if (distance <= REACH * REACH) return true;
        drop.setDeltaMovement(drop.getDeltaMovement().scale(.8).add(offset.normalize().scale(.14)));
        drop.hasImpulse = true;
        return false;
    }

    private YayaPickup() {}
}
