package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class LeggingsImmunity {
    private LeggingsImmunity() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        var effect = event.getEffectInstance().getEffect();
        if (effect.getCategory() != MobEffectCategory.HARMFUL) return;
        if (!(player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ConfiguredArmorItem armor)) return;
        var settings = armor.leggings();
        if (settings == null) return;

        var id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        boolean listed = id != null && (settings.whitelist().contains(id.toString())
                || id.getNamespace().equals("minecraft") && settings.whitelist().contains(id.getPath()));
        if (settings.immuneToAll() ? !listed : listed) event.setResult(Event.Result.DENY);
    }

    static void appendTooltip(StarsteelSettings.Leggings settings, List<Component> lines) {
        if (settings == null) return;
        if (settings.immuneToAll()) {
            lines.add(Component.translatable("tooltip.starfantasy_bosses.leggings_all").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (settings.whitelist().isEmpty()) return;
        var effects = settings.whitelist().stream()
                .map(ResourceLocation::tryParse).filter(Objects::nonNull).distinct()
                .map(ForgeRegistries.MOB_EFFECTS::getValue)
                .filter(effect -> effect != null && effect.getCategory() == MobEffectCategory.HARMFUL)
                .toList();
        if (effects.isEmpty()) return;
        var names = ComponentUtils.formatList(effects, Component.translatable("tooltip.starfantasy_bosses.effect_separator"),
                effect -> Component.translatable(effect.getDescriptionId()));
        lines.add(Component.translatable("tooltip.starfantasy_bosses.leggings_list", names).withStyle(ChatFormatting.GRAY));
    }
}
