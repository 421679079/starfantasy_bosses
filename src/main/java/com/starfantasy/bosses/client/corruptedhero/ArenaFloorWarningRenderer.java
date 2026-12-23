package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.ArenaFloorWarning;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.vfx.client.WarningRenderPass;
import com.starfantasy.library.vfx.client.WarningRenderTypes;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class ArenaFloorWarningRenderer {
    private static final Set<CorruptedHeroEntity> TRACKED = new HashSet<>();

    private ArenaFloorWarningRenderer() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof CorruptedHeroEntity boss) TRACKED.add(boss);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof CorruptedHeroEntity boss) TRACKED.remove(boss);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) TRACKED.removeIf(boss -> boss.level() == event.getLevel());
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRACKED.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        var camera = event.getCamera().getPosition();
        for (CorruptedHeroEntity boss : TRACKED) {
            ArenaFloorWarning warning = boss.getFloorWarning();
            if (warning == null || boss.level() != level || !boss.isAlive()) continue;
            BlockPos origin = warning.origin();
            float age = (level.getGameTime() - warning.startTick()) + event.getPartialTick();
            float progress = Mth.clamp(age / warning.duration(), 0.0F, 1.0F);
            float alpha = 0.36F + 0.32F * progress;
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(origin.getX() - camera.x, origin.getY() + 1.008D - camera.y, origin.getZ() - camera.z);
            WarningRenderPass.deferEntity(pose, (restored, buffers) -> draw(restored.last().pose(),
                    buffers.getBuffer(WarningRenderTypes.SURFACE), warning.spans(), alpha));
            pose.popPose();
        }
    }

    private static void draw(Matrix4f pose, VertexConsumer out, int[] spans, float alpha) {
        for (int i = 0; i < spans.length; i += 3) {
            int z = spans[i], left = spans[i + 1], right = spans[i + 2];
            out.vertex(pose, left, 0, z).color(1F, .075F, .12F, alpha).endVertex();
            out.vertex(pose, left, 0, z + 1).color(1F, .075F, .12F, alpha).endVertex();
            out.vertex(pose, right, 0, z + 1).color(1F, .075F, .12F, alpha).endVertex();
            out.vertex(pose, right, 0, z).color(1F, .075F, .12F, alpha).endVertex();
        }
    }
}
