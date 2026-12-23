package com.starfantasy.bosses.client.polearm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.combat.polearm.PolearmCombat;
import com.starfantasy.bosses.combat.polearm.StaffView;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.combat.polearm.StaffFieldStage;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.network.PolearmNetwork;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffCrosshair {
    private static final Matrix4f clipFromWorld = new Matrix4f();
    private static LocalPlayer renderedPlayer;
    private static CameraType renderedType;
    private static Vec3 cameraOffset;
    private static long renderedTick;
    private static PolearmNetwork.Motion motion;
    private static int slot, index, fireTick, handoffTick;

    private StaffCrosshair() {}

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || !PolearmItems.isStaff(mc.player.getMainHandItem())
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        renderedPlayer = mc.player;
        renderedType = mc.options.getCameraType();
        renderedTick = mc.level.getGameTime();
        cameraOffset = event.getCamera().getPosition().subtract(mc.player.getEyePosition(event.getPartialTick()));
        clipFromWorld.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
    }

    static StaffView sample(Minecraft mc) {
        CameraType type = mc.options.getCameraType();
        float offset = type.isFirstPerson() ? StaffView.FIRST_PERSON
                : Mth.clamp(Mth.wrapDegrees(mc.player.yBodyRot - mc.player.getYRot()), -90, 90);
        if (mc.player == renderedPlayer && renderedType == type && Math.abs(mc.level.getGameTime() - renderedTick) <= 2) {
            Matrix4f inverse = new Matrix4f(clipFromWorld).invert();
            Vector3f near = inverse.transformProject(0, 0, -1, new Vector3f());
            Vector3f middle = inverse.transformProject(0, 0, 0, new Vector3f());
            Vec3 direction = new Vec3(middle.sub(near)).normalize();
            Vector4f center = inverse.transform(new Vector4f(0, 0, 1, 0));
            Vec3 origin = Math.abs(center.w) > 1e-6
                    ? new Vec3(center.x / center.w, center.y / center.w, center.z / center.w) : new Vec3(near);
            StaffView view = new StaffView(cameraOffset.add(origin), direction, offset);
            if (view.valid()) return view;
        }
        var camera = mc.gameRenderer.getMainCamera();
        if (camera.isInitialized() && camera.getEntity() == mc.player && camera.isDetached() == !type.isFirstPerson()) {
            StaffView view = new StaffView(camera.getPosition().subtract(mc.player.getEyePosition(mc.getFrameTime())),
                    new Vec3(camera.getLookVector()).normalize(), offset);
            if (view.valid()) return view;
        }
        return StaffView.fromPlayer(mc.player, offset);
    }

    static void begin(Minecraft mc, PolearmNetwork.Motion packet) {
        if (motion != null && motion.start() == packet.start() && motion.comboId().equals(packet.comboId())) return;
        motion = packet;
        slot = mc.player.getInventory().selected;
        index = 0;
        fireTick = PolearmCombat.staffShotTick(packet.comboId(), index, packet.windup());
        boolean beam = StaffForm.current(mc.player.getMainHandItem()) == StaffForm.BEAM;
        handoffTick = beam ? StaffFieldStage.handoffTick(packet.comboId()) : -1;
        if (beam && packet.comboId().startsWith("staff_a_")) fireTick = -1;
        sendDue(mc);
    }

    static void sendDue(Minecraft mc) {
        if (motion == null || fireTick < 0 && handoffTick < 0) return;
        if (mc.player == null || !motion.dimension().equals(mc.player.level().dimension().location())
                || mc.player.getInventory().selected != slot || !PolearmItems.isStaff(mc.player.getMainHandItem())) {
            motion = null;
            return;
        }
        var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        int lead = 2 + (info == null ? 0 : Mth.clamp(Mth.ceil(info.getLatency() / 50f), 0, 20));
        long age = mc.level.getGameTime() - motion.start();
        if (handoffTick >= 0 && age + lead >= handoffTick) {
            BossClientConnection.send(new PolearmNetwork.ShotAim(motion.start(), StaffFieldStage.HANDOFF_SAMPLE, sample(mc)));
            handoffTick = -1;
        }
        while (fireTick >= 0 && age + lead >= fireTick) {
            BossClientConnection.send(new PolearmNetwork.ShotAim(motion.start(), index, sample(mc)));
            fireTick = PolearmCombat.staffShotTick(motion.comboId(), ++index, motion.windup());
        }
    }

    static void clear() {
        renderedPlayer = null;
        motion = null;
    }
}
