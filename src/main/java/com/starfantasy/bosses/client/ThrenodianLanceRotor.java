package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.ThrenodianLanceItem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class ThrenodianLanceRotor {
    private static final float RADIANS_PER_TICK = (float) (2 * Math.PI / 80);
    private static final Map<ItemStack, Spin> SPINS = new WeakHashMap<>();

    private static final class Spin {
        long tick = Long.MIN_VALUE;
        double angle;
        float step;
        int elapsed;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        for (Player player : level.players()) advance(player, now);
    }

    private static void advance(Player player, long now) {
        ItemStack stack = player.getUseItem();
        if (!(stack.getItem() instanceof ThrenodianLanceItem)) return;
        Spin spin = SPINS.computeIfAbsent(stack, unused -> new Spin());
        if (spin.tick == now) return;
        int elapsed = player.getTicksUsingItem();
        spin.angle = (spin.angle + spin.step) % (2 * Math.PI);
        spin.elapsed = elapsed;
        float progress = Mth.clamp((elapsed + .5F) / ThrenodianLanceItem.CHARGE_TICKS, 0F, 1F);
        float bonusSpeed = progress <= .5F ? 4F * progress : 2F + 10F * (progress - .5F);
        spin.step = RADIANS_PER_TICK * bonusSpeed;
        spin.tick = now;
    }

    static float chargeProgress(ItemStack stack, long tick, float partial) {
        Spin spin = SPINS.get(stack);
        return spin == null || spin.tick != tick ? 0F :
                Mth.clamp((spin.elapsed + partial) / ThrenodianLanceItem.CHARGE_TICKS, 0F, 1F);
    }

    static float additionalAngle(ItemStack stack, long tick, float partial) {
        Spin spin = SPINS.get(stack);
        return spin == null ? 0 : (float) (spin.angle + spin.step * (spin.tick == tick ? partial : 1));
    }

    private ThrenodianLanceRotor() {}
}
