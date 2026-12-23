package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.ChestplateRevivalMessage;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class ChestplateRevivalRenderer {
    private static final ResourceLocation BACK = StarFantasyBossesMod.id("textures/effect/revival/clock_back.png");
    private static final ResourceLocation FRONT = StarFantasyBossesMod.id("textures/effect/revival/clock_front.png");
    private static final ResourceLocation[] LAYERS = {BACK, FRONT};
    private static final int COLUMNS = 8, ROWS = 5, WIDTH = 256, HEIGHT = 160;
    private static final Map<UUID, Integer> FRAMES = new HashMap<>();
    private static ClientLevel owner;

    private ChestplateRevivalRenderer() {}

    public static void accept(ChestplateRevivalMessage message) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(message.dimension())) return;
        if (owner != level) FRAMES.clear();
        owner = level;
        FRAMES.put(message.player(), 0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || owner == null) return;
        var mc = Minecraft.getInstance();
        if (owner != mc.level) FRAMES.clear();
        else if (!mc.isPaused()) {
            FRAMES.replaceAll((player, frame) -> frame + 1);
            FRAMES.values().removeIf(frame -> frame >= COLUMNS * ROWS);
        }
        if (FRAMES.isEmpty()) owner = null;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || owner == null
                || owner != Minecraft.getInstance().level || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        var camera = event.getCamera();
        FRAMES.forEach((uuid, frame) -> {
            var player = owner.getPlayerByUUID(uuid);
            if (player == null || !player.isAlive() || player == camera.getEntity() && !camera.isDetached()) return;
            var offset = player.getPosition(event.getPartialTick()).add(0, 1.44, 0).subtract(camera.getPosition());
            double distance = offset.length();
            if (distance < .6 || !event.getFrustum().isVisible(player.getBoundingBox().inflate(4))) return;
            layer(event, offset, frame, BACK, 1 + .48 / distance);
            layer(event, offset, frame, FRONT, 1 - .48 / distance);
        });
    }

    private static void layer(RenderLevelStageEvent event, Vec3 offset, int frame, ResourceLocation texture, double scale) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(offset.x * scale, offset.y * scale, offset.z * scale);
        pose.mulPose(event.getCamera().rotation());
        float size = (float) scale * .022F;
        pose.scale(size, size, size);
        StarFantasyTranslucentWorldRenderer.defer(pose, (restored, buffers) -> {
            var matrix = restored.last().pose();
            var type = StarFantasyBossEffectRenderTypes.pixelFx(texture);
            var vertices = buffers.getBuffer(type);
            float u = (float) (frame % COLUMNS) / COLUMNS, v = (float) (frame / COLUMNS) / ROWS;
            float u1 = u + 1F / COLUMNS, v1 = v + 1F / ROWS;
            float x = WIDTH / 2F, y = HEIGHT / 2F;
            vertices.vertex(matrix, -x, y, 0).color(255,255,255,255).uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
            vertices.vertex(matrix, -x,-y, 0).color(255,255,255,255).uv(u,v1).uv2(LightTexture.FULL_BRIGHT).endVertex();
            vertices.vertex(matrix,  x,-y, 0).color(255,255,255,255).uv(u1,v1).uv2(LightTexture.FULL_BRIGHT).endVertex();
            vertices.vertex(matrix,  x, y, 0).color(255,255,255,255).uv(u1,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffers.endBatch(type);
        });
        pose.popPose();
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (owner == null || owner != mc.level || mc.player == null || !mc.player.isAlive() || mc.options.hideGui
                || mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson()) return;
        var frame = FRAMES.get(mc.player.getUUID());
        if (frame == null) return;
        var gui = event.getGuiGraphics();
        float scale = gui.guiHeight() * .46F / HEIGHT;
        gui.pose().pushPose();
        gui.pose().translate(gui.guiWidth() / 2F, gui.guiHeight() / 2F, 0);
        gui.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1, 1, 1, .65F);
        for (var texture : LAYERS) {
            gui.blit(texture, -WIDTH / 2, -HEIGHT / 2, frame % COLUMNS * WIDTH, frame / COLUMNS * HEIGHT,
                    WIDTH, HEIGHT, COLUMNS * WIDTH, ROWS * HEIGHT);
        }
        gui.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        gui.pose().popPose();
    }
}
