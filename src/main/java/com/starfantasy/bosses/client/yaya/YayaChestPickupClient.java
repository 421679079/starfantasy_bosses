package com.starfantasy.bosses.client.yaya;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.network.YayaChestPickupMessage;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class YayaChestPickupClient {
    private static final int FLIGHT_TICKS = 10;
    private static final Map<YayaEntity, Flight> flights = new HashMap<>();
    private static final MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(new BufferBuilder(256));

    private record Flight(ItemStack stack, BlockPos chest, long startTick) {}

    private YayaChestPickupClient() {}

    public static void accept(YayaChestPickupMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(message.entityId()) instanceof YayaEntity pet) {
            if (message.stack().isEmpty()) flights.remove(pet);
            else flights.put(pet, new Flight(message.stack(), message.chest(), level.getGameTime()));
        }
    }

    public static void clear() { flights.clear(); }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        var iterator = flights.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            YayaEntity pet = entry.getKey();
            Flight flight = entry.getValue();
            if (!isNearby(pet, flight, level)) {
                iterator.remove();
            } else if (level.getGameTime() - flight.startTick >= FLIGHT_TICKS) {
                float pitch = 2F + (level.random.nextFloat() - level.random.nextFloat()) * 1.4F;
                level.playLocalSound(pet.getX(), pet.getY(.6), pet.getZ(), SoundEvents.ITEM_PICKUP,
                        SoundSource.NEUTRAL, .2F, pitch, false);
                iterator.remove();
            }
        }
    }

    public static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null || flights.isEmpty()
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        float partial = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var items = Minecraft.getInstance().getItemRenderer();
        for (var entry : flights.entrySet()) {
            YayaEntity pet = entry.getKey();
            Flight flight = entry.getValue();
            if (!isNearby(pet, flight, level)) continue;
            float progress = Mth.clamp((level.getGameTime() - flight.startTick + partial) / FLIGHT_TICKS, 0, 1);
            Vec3 target = pet.getPosition(partial).add(0, pet.getBbHeight() * .6, 0);
            Vec3 position = YayaChestPickupMessage.flightPosition(flight.chest, target, progress);
            pose.pushPose();
            pose.translate(position.x - camera.x, position.y - camera.y, position.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(60 + 100 * progress));
            float scale = .9F - .35F * progress;
            pose.scale(scale, scale, scale);
            items.renderStatic(flight.stack, ItemDisplayContext.GROUND, LevelRenderer.getLightColor(level, BlockPos.containing(position)),
                    OverlayTexture.NO_OVERLAY, pose, buffers, level, pet.getId());
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static boolean isNearby(YayaEntity pet, Flight flight, ClientLevel level) {
        return pet.level() == level && pet.isAlive() && pet.distanceToSqr(Vec3.atCenterOf(flight.chest)) <= 36;
    }
}
