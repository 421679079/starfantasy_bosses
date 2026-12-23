package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.ThrenodianLanceItem;
import com.starfantasy.library.vfx.client.ScreenPostEffect;
import com.starfantasy.library.vfx.client.WorldScreenEffectEvent;
import java.util.Map;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector4f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class ThrenodianChargeRipple {
    private static final int DURATION = 15;
    private static final class Wave {
        final int playerId;
        final long start;
        final boolean full;
        float x, y, scale;

        Wave(int playerId, long start, boolean full) {
            this.playerId = playerId;
            this.start = start;
            this.full = full;
        }
    }
    private static final Map<ItemStack, Wave> WAVES = new IdentityHashMap<>();
    private static final ScreenPostEffect FILTER = new ScreenPostEffect(StarFantasyBossesMod.id("rewind_ripple"));
    private static float radius;
    private static boolean active;

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            WAVES.clear();
            active = false;
        }
    }

    public static void start(int playerId, boolean rightHand, boolean full) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(playerId) instanceof Player player)) return;
        ItemStack stack = rightHand == (player.getMainArm() == HumanoidArm.RIGHT)
                ? player.getMainHandItem() : player.getOffhandItem();
        if (stack.getItem() instanceof ThrenodianLanceItem) WAVES.put(stack, new Wave(playerId, level.getGameTime(), full));
    }

    static void submit(ItemStack stack, PoseStack pose, boolean firstPerson) {
        Wave wave = WAVES.get(stack);
        if (wave == null || wave.scale > 0) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var player = level.getEntity(wave.playerId);
        var camera = mc.gameRenderer.getMainCamera();
        if (player == null || firstPerson != (player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) return;
        float scale = firstPerson ? 1F : (float)Math.min(1, 4 / Math.max(1, camera.getPosition().distanceTo(player.position())));
        Vector4f tip = new Vector4f(0, 0, 0, 1).mul(pose.last().pose())
                .mul(RenderSystem.getModelViewMatrix()).mul(RenderSystem.getProjectionMatrix());
        if (!tip.isFinite() || tip.w <= 0) return;
        float x = .5F + .5F * tip.x / tip.w, y = .5F + .5F * tip.y / tip.w;
        if (x < 0 || x > 1 || y < 0 || y > 1) return;
        wave.x = x;
        wave.y = y;
        wave.scale = scale;
    }

    @SubscribeEvent
    public static void render(WorldScreenEffectEvent event) {
        var mc = Minecraft.getInstance();
        long tick = mc.level.getGameTime();
        Wave strongest = null;
        float strength = 0F;
        for (var it = WAVES.values().iterator(); it.hasNext();) {
            Wave wave = it.next();
            if (tick < wave.start || tick - wave.start >= DURATION) {
                it.remove();
                continue;
            }
            float power = (wave.full ? 3.6F : 2.65F) * wave.scale;
            if (power > strength) {
                strongest = wave;
                strength = power;
            }
        }
        if (strongest == null) {
            if (active) FILTER.close();
            active = false;
            return;
        }
        Wave wave = strongest;
        float power = strength;
        var target = mc.getMainRenderTarget();
        float age = tick - wave.start + event.partialTick();
        float aspect = target.width / (float)Math.max(1, target.height);
        float corner = (float)Math.hypot(Math.max(wave.x, 1F - wave.x) * aspect, Math.max(wave.y, 1F - wave.y));
        float endRadius = corner + (wave.full ? .060F : .044F);
        radius = endRadius * age / DURATION;
        active = FILTER.render(event.partialTick(), shader -> {
            shader.safeGetUniform("iResolution").set((float) target.width, (float) target.height);
            shader.safeGetUniform("Center").set(wave.x, wave.y);
            shader.safeGetUniform("Time").set(age / 20F);
            shader.safeGetUniform("ShockScale").set(endRadius / 1.7F);
            shader.safeGetUniform("RingRadius").set(radius);
            shader.safeGetUniform("RingWidth").set(.076F);
            shader.safeGetUniform("RingStrength").set(power);
        });
    }

    private ThrenodianChargeRipple() {}
}
