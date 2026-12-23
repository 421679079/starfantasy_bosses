package com.starfantasy.bosses.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioEquipEvent;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class FlyingCharmItem extends Item implements ICurioItem {
    public FlyingCharmItem(Properties properties) { super(properties); }

    @Override public Component getName(ItemStack stack) {
        return BossItemNames.gradient(super.getName(stack), BossItemNames.LIGHT_PINK, BossItemNames.YELLOW);
    }

    private static boolean effectiveSlot(SlotContext context) {
        return "charm".equals(context.identifier()) && !context.cosmetic();
    }

    @Override public boolean canEquip(SlotContext context, ItemStack stack) {
        return effectiveSlot(context);
    }

    @Override public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return effectiveSlot(context);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void equip(CurioEquipEvent event) {
        if (event.getStack().getItem() instanceof FlyingCharmItem && !effectiveSlot(event.getSlotContext()))
            event.setResult(Event.Result.DENY);
    }

    @Override public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
            SlotContext context, UUID uuid, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        if (effectiveSlot(context))
            CuriosApi.addSlotModifier(modifiers, "charm", uuid, 1, AttributeModifier.Operation.ADDITION);
        return modifiers;
    }

    public static boolean isEquipped(Player player) {
        return CuriosApi.getCuriosInventory(player).map(inventory ->
                inventory.getStacksHandler("charm").map(handler -> {
                    var stacks = handler.getStacks();
                    for (int slot = 0; slot < stacks.getSlots(); slot++)
                        if (stacks.getStackInSlot(slot).getItem() instanceof FlyingCharmItem) return true;
                    return false;
                }).orElse(false)).orElse(false);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level,
                                          List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.starfantasy_bosses.flying_charm.flight").withStyle(ChatFormatting.AQUA));
    }
}
