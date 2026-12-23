package com.starfantasy.bosses.client.gravity;

import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

public final class GravityEffectIcons implements IClientMobEffectExtensions {
    public static final GravityEffectIcons ANOMALY = new GravityEffectIcons(false);
    public static final GravityEffectIcons REVERSAL = new GravityEffectIcons(true);
    private final boolean onlyWhileHeld;
    private GravityEffectIcons(boolean onlyWhileHeld) { this.onlyWhileHeld = onlyWhileHeld; }

    @Override public boolean renderGuiIcon(MobEffectInstance effect, Gui gui, GuiGraphics graphics, int x, int y, float z, float alpha) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (onlyWhileHeld && (player == null || !player.getMainHandItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())
                && !player.getOffhandItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get()))) return false;
        graphics.setColor(1, 1, 1, 1);
        graphics.blit(x + 3, y + 3, (int)z, 18, 18, mc.getMobEffectTextures().get(effect.getEffect()));
        return true;
    }
}
