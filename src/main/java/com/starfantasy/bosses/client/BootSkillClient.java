package com.starfantasy.bosses.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.BootSkills;
import com.starfantasy.bosses.network.BootSkillInputMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class BootSkillClient {
    private static final KeyMapping KEY = new KeyMapping("key.starfantasy_bosses.boot_skill", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.starfantasy_bosses");

    private BootSkillClient() {}

    @Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event) { event.register(KEY); }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var skill = BootSkills.skill(event.getItemStack());
        if (skill == null) return;
        String key = skill.dash() ? "tooltip.starfantasy_bosses.boot_dash" : "tooltip.starfantasy_bosses.boot_teleport";
        event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                Component.translatable(key, KEY.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        YsmBootDash.tick(mc.level);
        boolean pressed = false;
        while (KEY.consumeClick()) pressed = true;
        if (!pressed || mc.screen != null || mc.isPaused() || mc.player == null || BootSkills.readySkill(mc.player) == null) return;
        var input = mc.player.input;
        StarFantasyBossNetwork.INSTANCE.sendToServer(new BootSkillInputMessage(input.forwardImpulse, input.leftImpulse));
    }
}
