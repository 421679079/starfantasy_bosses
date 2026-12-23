package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

final class DreamMakerRibbon {
    private WeakReference<ClientLevel> activeLevel = new WeakReference<>(null);
    private final Map<ItemStack, EnumMap<ItemDisplayContext, Map<String, Joint>>> ribbons = new WeakHashMap<>();

    Quaternionf bend(ItemStack stack, ItemDisplayContext hand, GeoBone bone, PoseStack pose, ClientLevel level, float partial) {
        if (activeLevel.get() != level) {
            activeLevel = new WeakReference<>(level);
            ribbons.clear();
        }
        var joint = ribbons.computeIfAbsent(stack, key -> new EnumMap<>(ItemDisplayContext.class))
                .computeIfAbsent(hand, key -> new HashMap<>()).computeIfAbsent(bone.getName(), key -> new Joint());
        double tick = level.getGameTime() + (double) partial;
        if (tick == joint.lastTick || Math.abs(RenderSystem.getProjectionMatrix().m33()) > .5F
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return joint.rotation;

        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var toWorld = new Matrix4f().rotation(camera.rotation()).rotateY(Mth.PI)
                .mul(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        if (Math.abs(toWorld.determinant()) < 1e-9F) return joint.rotation;
        var localPivot = pivot(bone);
        var localLink = pivot(bone.getChildBones().get(0)).sub(localPivot);
        var link = toWorld.transformDirection(localLink, new Vector3f());
        var origin = toWorld.transformPosition(localPivot);
        var anchor = camera.getPosition().add(origin.x, origin.y, origin.z);
        if (link.lengthSquared() < 1e-8F) return joint.rotation;
        Vec3 direction = joint.step(tick, anchor, new Vec3(link));
        var localDirection = toWorld.invert().transformDirection(direction.toVector3f()).normalize();
        localLink.normalize();
        float angle = localLink.angle(localDirection);
        var target = new Quaternionf().rotationTo(localLink, localDirection);
        float limit = (bone.getName().endsWith("silk") ? 38 : 58) * Mth.DEG_TO_RAD;
        return joint.rotation.identity().slerp(target, angle > limit ? limit / angle : 1);
    }

    private static Vector3f pivot(GeoBone bone) {
        return new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ()).mul(1F / 16);
    }

    private static final class Joint {
        final Quaternionf rotation = new Quaternionf();
        double lastTick = Double.NaN;
        Vec3 lastAnchor;
        Vec3 offset = Vec3.ZERO;
        Vec3 velocity = Vec3.ZERO;

        Vec3 step(double tick, Vec3 anchor, Vec3 restLink) {
            double length = restLink.length();
            Vec3 equilibrium = restLink.scale(.55).add(0, -length, 0).normalize().scale(length);
            double elapsed = tick - lastTick;
            if (lastAnchor == null || elapsed <= 0 || elapsed > 4 || lastAnchor.distanceToSqr(anchor) > 9) {
                offset = equilibrium;
                velocity = Vec3.ZERO;
            } else {
                int steps = (int) Math.ceil(elapsed * 4);
                double dt = elapsed / steps;
                Vec3 anchorStep = lastAnchor.subtract(anchor).scale(1.0 / steps);
                for (int i = 0; i < steps; ++i) {
                    offset = offset.add(anchorStep);
                    velocity = velocity.add(equilibrium.subtract(offset).scale(.42 * dt)).scale(Math.exp(-.62 * dt));
                    Vec3 next = offset.add(velocity.scale(dt));
                    Vec3 normal = next.lengthSqr() < 1e-12 ? equilibrium.normalize() : next.normalize();
                    offset = normal.scale(length);
                    velocity = velocity.subtract(normal.scale(velocity.dot(normal)));
                }
            }
            lastTick = tick;
            lastAnchor = anchor;
            return offset;
        }
    }
}
