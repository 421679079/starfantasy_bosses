package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StaffGuardShield extends RenderType {
    static final float RADIUS = 19.9f * .80f / 16;
    private static final int SEGMENTS = 16;
    private static ShaderInstance shield;
    private static final RenderType MATERIAL = create("staff_guard_shield", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 24576, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shield))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private StaffGuardShield(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
                             boolean sorted, Runnable start, Runnable end) {
        super(name, format, mode, size, crumbling, sorted, start, end);
    }

    @SubscribeEvent public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), StarFantasyBossesMod.id("staff_guard"),
                DefaultVertexFormat.POSITION_TEX_COLOR), shader -> shield = shader);
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, int color, float open, float spread, float age) {
        if (shield == null) return;
        var time = shield.getUniform("EffectTime");
        if (time != null) time.set(age / 20);
        var out = buffers.getBuffer(MATERIAL);
        var matrix = pose.last().pose();
        int argb = ((int) (open * 255) << 24) | color;
        float radius = RADIUS * spread;
        float step = 2f / SEGMENTS;
        for (int row = 0; row < SEGMENTS; row++) {
            float y = row * step - 1;
            for (int col = 0; col < SEGMENTS; col++) {
                float x = col * step - 1;
                point(out, matrix, x, y, radius, argb);
                point(out, matrix, x + step, y, radius, argb);
                point(out, matrix, x + step, y + step, radius, argb);
                point(out, matrix, x, y + step, radius, argb);
            }
        }
    }

    private static void point(VertexConsumer out, Matrix4f matrix, float x, float y, float radius, int argb) {
        float depth = .31f * Math.min(1, x*x + y*y) - .22f;
        out.vertex(matrix, x * radius, y * radius, depth * radius).uv(x, y).color(argb).endVertex();
    }
}
