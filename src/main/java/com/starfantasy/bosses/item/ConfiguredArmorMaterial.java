package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings.Armor;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

record ConfiguredArmorMaterial(String id, Type piece, Function<Type, Armor> stats,
                               Supplier<Ingredient> repairIngredient) implements ArmorMaterial {
    @Override public int getDurabilityForType(Type type) { return stats.apply(type).durability(); }
    @Override public int getDefenseForType(Type type) { return stats.apply(type).defense(); }
    @Override public float getToughness() { return (float)stats.apply(piece).toughness(); }
    @Override public float getKnockbackResistance() { return (float)stats.apply(piece).resistance(); }
    @Override public int getEnchantmentValue() { return 15; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
    @Override public Ingredient getRepairIngredient() { return repairIngredient.get(); }
    @Override public String getName() { return StarFantasyBossesMod.MODID + ":" + id; }
}
