package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.DreamMakerItem;
import com.starfantasy.bosses.item.GravityStaffItem;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

public final class StaffCastVisual {
    private static final RenderType LINES = RenderType.entityTranslucentEmissive(StarFantasyBossesMod.id("textures/effect/orbital_beam.png"));
    private static StaffCastVisual active;
    private final LivingEntity holder;
    private final ItemDisplayContext display;
    private final float ticks;
    private Matrix4f lens;

    private StaffCastVisual(LivingEntity holder, ItemDisplayContext display, float partial) {
        this.holder = holder;
        this.display = display;
        ticks = holder.getTicksUsingItem() + partial;
    }

    private static boolean usesCastPose(ItemStack stack) {
        return stack.getItem() instanceof DreamMakerItem || stack.getItem() instanceof GravityStaffItem;
    }

    public static float armWeight(LivingEntity entity, float partial) {
        if (!usesCastPose(entity.getUseItem())) return 0;
        return smooth((entity.getTicksUsingItem() + partial) / 9.6f);
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    public static void renderHeld(ItemRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext display,
                                  boolean left, PoseStack poses, MultiBufferSource buffers, Level level, int light, int overlay, int seed) {
        var saved = active;
        active = entity.getUseItem() == stack && usesCastPose(stack)
                ? new StaffCastVisual(entity, display, Minecraft.getInstance().getFrameTime()) : null;
        try {
            if (active != null && display.firstPerson()) {
                poses.pushPose();
                try {
                    var baked = renderer.getModel(stack, level, entity, seed);
                    var transform = new PoseStack();
                    baked.applyTransform(display, transform, left);
                    var pivot = transform.last().pose().transformPosition(new Vector3f(0, .01f, 0));
                    poses.translate(pivot.x, pivot.y, pivot.z);
                    poses.mulPose(Axis.XP.rotationDegrees(-22 * smooth(active.ticks / 7.2f)));
                    poses.translate(-pivot.x, -pivot.y, -pivot.z);
                    renderer.renderStatic(entity, stack, display, left, poses, buffers, level, light, overlay, seed);
                } finally { poses.popPose(); }
            } else {
                renderer.renderStatic(entity, stack, display, left, poses, buffers, level, light, overlay, seed);
            }
            if (active != null && active.lens != null) active.drawLines(buffers);
        } finally { active = saved; }
    }

    public static boolean orientStaff(PoseStack poses) {
        if (active == null || (active.display != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && active.display != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) return false;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var toWorld = new Matrix4f().rotation(camera.rotation()).rotateY(Mth.PI)
                .mul(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
        var axes = new Matrix3f(toWorld);
        if (Math.abs(axes.determinant()) < 1e-8f) return false;
        axes.invert();
        var down = axes.transform(new Vector3f(0,-1,0)).normalize();
        float yaw = active.holder.getViewYRot(Minecraft.getInstance().getFrameTime()) * Mth.DEG_TO_RAD;
        var back = axes.transform(new Vector3f(Mth.sin(yaw),0,-Mth.cos(yaw)));
        back.fma(-back.dot(down), down).normalize();
        var side = down.cross(back, new Vector3f());
        var target = active.holder.getUseItem().getItem() instanceof GravityStaffItem
                ? new Matrix3f().setColumn(0, back).setColumn(1, side).setColumn(2, down)
                : new Matrix3f().setColumn(0, down).setColumn(1, back).setColumn(2, side);
        poses.pushPose();
        poses.mulPose(new Quaternionf().slerp(target.getNormalizedRotation(new Quaternionf()), smooth(active.ticks/9.6f)));
        return true;
    }

    static void captureLens(PoseStack poses, GeoBone bone) {
        if (active == null || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        poses.pushPose();
        try {
            RenderUtils.prepMatrixForBone(poses, bone);
            RenderUtils.translateToPivotPoint(poses, bone);
            active.lens = new Matrix4f(poses.last().pose());
        } finally { poses.popPose(); }
    }

    private void drawLines(MultiBufferSource buffers) {
        var view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(lens);
        if (Math.abs(view.determinant()) < 1e-8f) return;
        var eye = view.invert().transformPosition(new Vector3f());
        boolean first = display.firstPerson();
        float radius = first ? 1.34f : 2.14f;
        float width = first ? .0097f : .012f;
        var out = buffers.getBuffer(LINES);
        for (int i = Math.max(0,(int)((ticks-13)/.86f)); i < 52; i++) {
            float born = 1.4f + i*.86f;
            if (born >= ticks) break;
            if ((i & 1) != 0 && born < 17.6f) continue;
            var random = RandomSource.create(19349663L*i + 71839L);
            float y = random.nextFloat()*2-1, angle = random.nextFloat()*Mth.TWO_PI;
            float flat = Mth.sqrt(1-y*y);
            var direction = new Vector3f(Mth.cos(angle)*flat,y,Mth.sin(angle)*flat);
            float start = radius*(.83f+.32f*random.nextFloat());
            float p = (ticks-born)/(8.4f+3*random.nextFloat());
            if (p>=1) continue;
            float head = start*(float)Math.pow(1-p,2.25);
            float prior = start*(float)Math.pow(1-Math.max(0,p-.25f),2.25);
            float tail = Math.min(start,head+(prior-head)*1.7f);
            var side = direction.cross(eye,new Vector3f());
            if (side.lengthSquared()<1e-8f) continue;
            side.normalize(width);
            float tint=random.nextFloat(), alpha=(float)Math.pow(1-p,.65);
            for (int corner=0;corner<4;corner++) {
                boolean atHead=corner==1 || corner==2;
                var v=direction.mul(atHead?head:tail,new Vector3f()).fma(corner<2?-1:1,side);
                out.vertex(lens,v.x,v.y,v.z).color(.27f+.39f*tint,.36f,1f,alpha)
                        .uv(atHead?.93f:.1f,corner<2?.29f:.71f).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
            }
        }
    }
}
