package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffGuardSigil {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/effect/staff_guard.png");
    private static final RenderType BASE = StarFantasyBossEffectRenderTypes.radiance(TEXTURE);
    private static final RenderType HIGHLIGHTS = StarFantasyBossEffectRenderTypes.softGlow(TEXTURE);
    static final float RADIUS = 19.1f * .80f / 16;

    private StaffGuardSigil() {}

    static void place(PoseStack pose, float yaw) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.translate(0, 16.55f / 16, -13.45f / 16);
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, StaffForm form, int color, float open, float age) {
        float spread = open + .11f * Mth.sin(Mth.PI * open);
        if (form == StaffForm.BEAM) {
            StaffGuardShield.draw(pose, buffers, color, open, spread, age);
            return;
        }
        float x = RADIUS * spread, y = RADIUS * Mth.sqrt(spread);
        int alpha = (int) (255 * .86f * open) << 24;
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation(.032f * Mth.sin(age * .246f) - .02f * (1 - open)));
        quad(pose, buffers.getBuffer(BASE), x, y, 0, alpha | color);
        quad(pose, buffers.getBuffer(HIGHLIGHTS), x, y, .5f, alpha | (color ^ 0xffffff));
        pose.popPose();
    }

    private static void quad(PoseStack pose, VertexConsumer out, float x, float y, float u, int argb) {
        var matrix = pose.last().pose();
        out.vertex(matrix, -x, -y, 0).uv(u, 1).color(argb).endVertex();
        out.vertex(matrix,  x, -y, 0).uv(u + .5f, 1).color(argb).endVertex();
        out.vertex(matrix,  x,  y, 0).uv(u + .5f, 0).color(argb).endVertex();
        out.vertex(matrix, -x,  y, 0).uv(u, 0).color(argb).endVertex();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || !WeaponGuardAnimation.hasActiveMotion() || !StarFantasyTranslucentWorldRenderer.shouldDefer()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var camera = event.getCamera();
        float partial = event.getPartialTick();
        for (var player : mc.level.players()) {
            if (player == camera.getEntity() && !camera.isDetached()) continue;
            var guard = WeaponGuardAnimation.sample(player, partial);
            if (guard == null) continue;
            float open = guard.sigil();
            if (open <= .005f || player.isInvisibleTo(mc.player)
                    || !event.getFrustum().isVisible(player.getBoundingBox().inflate(1.8))) continue;
            var weapon = player.getMainHandItem();
            var form = StaffForm.current(weapon);
            int color = PolearmItems.effectColor(weapon);
            var offset = player.getPosition(partial).subtract(camera.getPosition());
            float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            place(pose, yaw);
            float age = player.tickCount + partial;
            StarFantasyTranslucentWorldRenderer.defer(pose, (stack, buffers) -> draw(stack, buffers, form, color, open, age));
            pose.popPose();
        }
    }
}
