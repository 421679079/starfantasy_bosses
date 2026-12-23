package com.starfantasy.bosses.item;

import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeMod;

public final class NetherStarSwordItem extends SwordItem {
    private static final UUID REACH_ID = UUID.fromString("83a05c51-2cde-41e2-9c81-ba97c14a85d7");
    private final Supplier<Multimap<Attribute, AttributeModifier>> mainHandAttributes = Suppliers.memoize(() ->
            ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND))
                    .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                            REACH_ID, "Nether Star Greatsword reach", 1.0, AttributeModifier.Operation.ADDITION))
                    .build());

    public NetherStarSwordItem() {
        super(Tiers.NETHERITE, 5, -2.4F, new Properties().fireResistant());
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mainHandAttributes.get() : super.getDefaultAttributeModifiers(slot);
    }
}
