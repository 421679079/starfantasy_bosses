package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.polearm.VanillaPolearmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class WeaponGuardModelPose {
    private record SavedPart(ModelPart part, PartPose pose) {
        SavedPart(ModelPart part) { this(part, part.storePose()); }
        void restore() {
            part.setPos(pose.x, pose.y, pose.z);
            part.setRotation(pose.xRot, pose.yRot, pose.zRot);
        }
    }
    private static final Map<PlayerModel<?>, SavedPart[]> SAVED = new IdentityHashMap<>();
    private WeaponGuardModelPose() {}

    public static void restore(PlayerModel<?> model) {
        var saved = SAVED.remove(model);
        if (saved != null) for (var part : saved) part.restore();
    }

    @SubscribeEvent public static void afterRender(RenderLivingEvent.Post<?, ?> e) {
        if (e.getRenderer().getModel() instanceof PlayerModel<?> model) restore(model);
    }

    public static void apply(PlayerModel<?> m, LivingEntity player, float speed, float partial) {
        float cast = StaffCastVisual.armWeight(player, partial);
        if (cast > 0) {
            var hand = player.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            var arm = hand == HumanoidArm.RIGHT ? m.rightArm : m.leftArm;
            var sleeve = hand == HumanoidArm.RIGHT ? m.rightSleeve : m.leftSleeve;
            SAVED.put(m, new SavedPart[]{new SavedPart(arm), new SavedPart(sleeve)});
            rotate(arm, cast, -125, hand == HumanoidArm.RIGHT ? 31 : -31, 0);
            copyPose(sleeve, arm);
            return;
        }
        var p = WeaponGuardAnimation.sample(player, partial);
        var slam = StarsteelSlamPose.sample(player, partial);
        var polearm = com.starfantasy.bosses.client.polearm.PolearmAnimation.frame(player, partial, false);
        if (p == null && slam == null && polearm == null) return;
        SAVED.put(m, new SavedPart[]{new SavedPart(m.body), new SavedPart(m.head), new SavedPart(m.hat),
                new SavedPart(m.rightArm), new SavedPart(m.leftArm), new SavedPart(m.rightLeg), new SavedPart(m.leftLeg),
                new SavedPart(m.jacket), new SavedPart(m.rightSleeve), new SavedPart(m.leftSleeve),
                new SavedPart(m.rightPants), new SavedPart(m.leftPants)});
        if (polearm != null && p == null && slam == null) {
            VanillaPolearmPose.apply(m, player, speed, polearm);
            return;
        }
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (slam != null) {
            float weight = slam.weight();
            rotate(m.body, weight, slam.torsoPitch(), side * slam.twist(), 0);
            rotate(side == 1 ? m.rightArm : m.leftArm, weight, -slam.mainPitch(), -side * 16, side * 6);
            rotate(side == 1 ? m.leftArm : m.rightArm, weight, -slam.supportPitch(), side * 34, -side * 12);
            copyPose(m.jacket, m.body);
            copyPose(m.rightSleeve, m.rightArm);
            copyPose(m.leftSleeve, m.leftArm);
            return;
        }
        VanillaPolearmPose.guard(m, side < 0, p.player());
    }

    private static float rad(float degrees) { return degrees*Mth.DEG_TO_RAD; }

    private static void copyPose(ModelPart target, ModelPart source) {
        target.setPos(source.x, source.y, source.z);
        target.setRotation(source.xRot, source.yRot, source.zRot);
    }

    private static void rotate(ModelPart arm, float weight, float x, float y, float z) {
        arm.xRot = rad(Mth.rotLerp(weight, arm.xRot*Mth.RAD_TO_DEG, x));
        arm.yRot = rad(Mth.rotLerp(weight, arm.yRot*Mth.RAD_TO_DEG, y));
        arm.zRot = rad(Mth.rotLerp(weight, arm.zRot*Mth.RAD_TO_DEG, z));
    }
}
