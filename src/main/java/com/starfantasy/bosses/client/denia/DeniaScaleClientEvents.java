package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaGoldenScaleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class DeniaScaleClientEvents {
    private static LocalPlayer slidingPlayer;

    private DeniaScaleClientEvents() {
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            return;
        }
        float roll = DeniaScaleClientState.rollOffset(
                level, player, (float) event.getPartialTick(), event.getCamera().getYRot());
        if (Math.abs(roll) > 0.001F) {
            event.setRoll(event.getRoll() - roll);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || event.getEntity() != minecraft.player
                || !DeniaScaleClientState.locksMovement(minecraft.level, minecraft.player)) {
            return;
        }
        event.getInput().leftImpulse = 0.0F;
        event.getInput().forwardImpulse = 0.0F;
        event.getInput().jumping = false;
        event.getInput().shiftKeyDown = false;
        minecraft.player.setSprinting(false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.level == null || player == null) {
            slidingPlayer = null;
            return;
        }
        DeniaGoldenScaleEntity scale = DeniaScaleClientState.slidingScale(minecraft.level, player);
        if (scale == null) {
            if (slidingPlayer == player) {
                Vec3 movement = player.getDeltaMovement();
                player.setDeltaMovement(0.0D, movement.y, 0.0D);
            }
            slidingPlayer = null;
            return;
        }
        Vec3 forcedMovement = scale.slideVelocity(0.0F);
        Vec3 currentMovement = player.getDeltaMovement();
        player.setDeltaMovement(forcedMovement.x, currentMovement.y, forcedMovement.z);
        player.hasImpulse = true;
        slidingPlayer = player;
    }
}
