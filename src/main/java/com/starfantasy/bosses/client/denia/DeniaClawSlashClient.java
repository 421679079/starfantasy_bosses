package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Axis;
import com.starfantasy.library.vfx.api.LongHandAttack;
import com.starfantasy.library.vfx.client.longhand.LongHandClawRenderer;
import com.starfantasy.bosses.network.DeniaClawSlashMessage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class DeniaClawSlashClient {
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediate(new BufferBuilder(8192));
    private static final int MAX_ACTIVE_EFFECTS = 32;
    private static final float LIFETIME_TICKS = 10.0F;
    private static final List<ClawSlash> ACTIVE_EFFECTS = new ArrayList<>();

    private static ClientLevel activeLevel;

    private DeniaClawSlashClient() {
    }

    public static void accept(DeniaClawSlashMessage message) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !isFinite(message)) {
            return;
        }

        if (activeLevel != level) {
            ACTIVE_EFFECTS.clear();
            activeLevel = level;
        }

        Vec3 forward = new Vec3(message.forwardX(), 0.0D, message.forwardZ());
        if (forward.lengthSqr() <= 1.0E-6D) {
            return;
        }
        forward = forward.normalize();

        while (ACTIVE_EFFECTS.size() >= MAX_ACTIVE_EFFECTS) {
            ACTIVE_EFFECTS.remove(0);
        }
        ACTIVE_EFFECTS.add(new ClawSlash(
                new Vec3(message.x(), message.y(), message.z()),
                (float) Math.atan2(forward.x, forward.z),
                DeniaClawSlashMessage.attackForStyle(message.style()),
                Mth.clamp(message.scale(), 0.5F, 5.0F),
                level.getGameTime()
        ));
    }

    public static void clear() {
        ACTIVE_EFFECTS.clear();
        activeLevel = null;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || ACTIVE_EFFECTS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || level != activeLevel) {
            clear();
            return;
        }

        float partialTick = event.getPartialTick();
        long gameTime = level.getGameTime();
        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPosition = event.getCamera().getPosition();

        Iterator<ClawSlash> iterator = ACTIVE_EFFECTS.iterator();
        while (iterator.hasNext()) {
            ClawSlash effect = iterator.next();
            float age = gameTime - effect.spawnGameTime() + partialTick;
            if (age >= LIFETIME_TICKS) {
                iterator.remove();
                continue;
            }
            if (age < 0.0F) {
                continue;
            }
            Vec3 offset = effect.origin().subtract(cameraPosition);
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            poseStack.mulPose(Axis.YP.rotation(effect.yawRadians()));
            LongHandClawRenderer.render(poseStack, BUFFER, effect.attack(), age, effect.scale());
            poseStack.popPose();
        }
        BUFFER.endBatch();
    }

    private static boolean isFinite(DeniaClawSlashMessage message) {
        return Double.isFinite(message.x())
                && Double.isFinite(message.y())
                && Double.isFinite(message.z())
                && Float.isFinite(message.forwardX())
                && Float.isFinite(message.forwardZ())
                && Float.isFinite(message.scale());
    }

    private record ClawSlash(Vec3 origin, float yawRadians, LongHandAttack attack,
                             float scale, long spawnGameTime) {}
}
