package com.starfantasy.bosses.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.config.StarsteelSettings;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;

abstract class ConfiguredPolearmItem extends StarFantasyMeleeWeaponItem {
    private static final UUID REACH = UUID.fromString("f39ce4aa-1779-45e3-8983-c76c26da1fe9");
    private final Supplier<StarsteelSettings.Polearm> settings;

    protected ConfiguredPolearmItem(Properties properties, Supplier<StarsteelSettings.Polearm> settings) {
        super(properties);
        this.settings = settings;
    }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        var weapon = settings.get();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                        weapon.damage() - 1, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                        weapon.speed() - 4, AttributeModifier.Operation.ADDITION))
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Polearm reach",
                        weapon.reach() - 3, AttributeModifier.Operation.ADDITION))
                .build();
    }
}
