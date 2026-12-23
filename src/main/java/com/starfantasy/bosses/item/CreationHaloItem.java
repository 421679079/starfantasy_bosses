package com.starfantasy.bosses.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.capability.ICurio;

public final class CreationHaloItem extends Item implements ICurioItem {
    public static final String SLOT = "back";
    public CreationHaloItem() { super(new Properties().stacksTo(1).fireResistant()); }

    @Override public Component getName(ItemStack stack) { return BossItemNames.flowingRainbow(super.getName(stack)); }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.starfantasy_bosses.halo_of_creation",
                Component.keybind("key.starfantasy_bosses.creation_halo_peek")).withStyle(ChatFormatting.GRAY));
    }

    public static boolean functional(SlotContext context) {
        return !context.cosmetic() && context.identifier().equals(SLOT);
    }

    @Override public boolean canEquip(SlotContext context, ItemStack stack) {
        return functional(context) && CuriosApi.getCuriosInventory(context.entity()).map(inv ->
                inv.findCurios(this).stream().noneMatch(result ->
                        functional(result.slotContext()) && result.slotContext().index() != context.index())).orElse(false);
    }

    @Override public boolean canEquipFromUse(SlotContext context, ItemStack stack) { return canEquip(context, stack); }

    @Override public ICurio.DropRule getDropRule(SlotContext context, DamageSource source, int looting,
                                               boolean recentlyHit, ItemStack stack) {
        return ICurio.DropRule.ALWAYS_KEEP;
    }

    @Override public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext context, UUID slotId, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> result = HashMultimap.create();
        if (functional(context)) CuriosApi.getCuriosInventory(context.entity()).ifPresent(inv -> {
            for (String slot : inv.getCurios().keySet()) CuriosApi.addSlotModifier(result, slot,
                    UUID.nameUUIDFromBytes(("starfantasy_bosses:creation_halo/" + slot).getBytes(StandardCharsets.UTF_8)),
                    1, AttributeModifier.Operation.ADDITION);
        });
        return result;
    }

    @Override public boolean hasCustomEntity(ItemStack stack) { return true; }
    @Override public Entity createEntity(Level level, Entity original, ItemStack stack) {
        return new CreationHaloItemEntity(level, original, stack);
    }
}
