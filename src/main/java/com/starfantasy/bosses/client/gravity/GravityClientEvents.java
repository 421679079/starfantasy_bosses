package com.starfantasy.bosses.client.gravity;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class GravityClientEvents {
    private static float previousRoll, roll;
    private static Entity camera;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { reset(); return; }
        if (mc.isPaused()) return;
        if (camera != mc.getCameraEntity()) { reset(); camera = mc.getCameraEntity(); }
        previousRoll = roll;
        float target = GravityState.inverted(camera) ? 180F : 0F;
        roll = Mth.approach(roll, target, 180F / GravityState.CAMERA_TICKS);
    }
    public static float roll(float partialTick) { return Mth.lerp(partialTick, previousRoll, roll); }
    @SubscribeEvent public static void angles(ViewportEvent.ComputeCameraAngles event) {
        event.setRoll(event.getRoll() + roll((float)event.getPartialTick()));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(); }
    @SubscribeEvent public static void unload(LevelEvent.Unload event) { if (event.getLevel().isClientSide()) reset(); }
    private static void reset() { roll = previousRoll = 0; camera = null; }
    private GravityClientEvents() {}
}
