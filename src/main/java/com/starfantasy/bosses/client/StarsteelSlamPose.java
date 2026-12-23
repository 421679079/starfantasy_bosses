package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.entity.corruptedhero.StarsteelCastEntity;
import com.starfantasy.bosses.item.StarsteelHalberdItem;
import org.joml.Vector3f;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public record StarsteelSlamPose(float weight, float raised, float strike) {
    private static final Map<Player, Long> IMPACTS = new WeakHashMap<>();

    public static void impact(Player player, long gameTime) { IMPACTS.put(player, gameTime); }

    public static StarsteelSlamPose sample(LivingEntity entity, float partial) {
        if (!(entity instanceof Player player) || !player.isAlive() || player.isSpectator()
                || !(player.getMainHandItem().getItem() instanceof StarsteelHalberdItem)) return null;
        if (player.isUsingItem() && player.getUseItem() == player.getMainHandItem()) {
            float t = player.getTicksUsingItem() + partial;
            return new StarsteelSlamPose(ease(t / 5), ease((t - 3) / 28), ease((t - 37) / 3));
        }
        Long stamp = IMPACTS.get(player);
        if (stamp == null) return null;
        float t = player.level().getGameTime() - stamp + partial;
        if (t >= StarsteelCastEntity.RECOVERY) { IMPACTS.remove(player); return null; }
        return new StarsteelSlamPose(1 - ease((t - 2) / (StarsteelCastEntity.RECOVERY - 2)), 1, 1);
    }

    private static float ease(float t) { t = Mth.clamp(t, 0, 1); return t*t*(3-2*t); }
    public float mainPitch() { return Mth.lerp(strike, 22 + 140*raised, 48); }
    public float supportPitch() { return Mth.lerp(strike, 34 + 115*raised, 57); }
    public float twist() { return Mth.lerp(strike, 9 + 23*raised, -12); }
    public Vector3f bladeDirection() {
        float pitch = Mth.DEG_TO_RAD * Mth.lerp(strike, 12 + 108 * raised, -25);
        return new Vector3f(-.22f, Mth.sin(pitch), -Mth.cos(pitch)).normalize();
    }
    public void applyFirstPerson(PoseStack poses, int side) {
        float gripX = side * 2f / 16, gripY = -3.5f / 16, gripZ = -.6f / 16;
        poses.translate(gripX + side * weight * Mth.lerp(strike, -.10f * raised, -.12f),
                gripY + weight * Mth.lerp(strike, .25f * raised, -.04f),
                gripZ + weight * Mth.lerp(strike, -.08f * raised, -.18f));
        poses.mulPose(Axis.YP.rotationDegrees(side * weight * 17 * strike));
        poses.mulPose(Axis.ZP.rotationDegrees(side * weight * Mth.lerp(strike, 14 * raised, 0)));
        poses.mulPose(Axis.XP.rotationDegrees(weight * Mth.lerp(strike, 18 * raised, -118)));
        poses.translate(-gripX, -gripY, -gripZ);
    }

    public float torsoPitch() { return Mth.lerp(strike, -13*raised, 26); }
}
