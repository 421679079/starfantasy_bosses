package com.starfantasy.bosses.combat;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.api.PolearmCombatEvent;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.combat.polearm.PolearmDamage;
import com.starfantasy.bosses.entity.denia.DeniaIllusionEntity;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.network.DeniaClawSlashMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DreamMakerClaw {
    private static final int RADIUS = 7;
    private static final String READY = "StarFantasyDreamMakerReady";
    private static final String STAGE = "StarFantasyDreamMakerStage";

    private DreamMakerClaw() {}

    @SubscribeEvent
    public static void onPolearmHit(PolearmCombatEvent.Hit event) {
        if (event.getWeapon().is(StarFantasyBossItemRegistry.DREAM_MAKER.get()))
            onStaffHit(event.getPlayer(), event.getTarget());
    }

    public static void onStaffHit(Player player, LivingEntity target) {
        onStaffHit(player, target, player.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    public static void onStaffHit(Player player, LivingEntity target, double attack) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive()
                || player == target || player.isAlliedTo(target)) return;
        var data = player.getPersistentData();
        long now = level.getServer().overworld().getGameTime();
        if (now < data.getLong(READY)) return;
        int stage = Mth.clamp(data.getInt(STAGE), 1, 3);
        float damage = (float)(attack * StarsteelSettings.staffClawMultiplier());
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 origin = player.position();
        AABB box = target.getBoundingBox();
        if (box.maxY < origin.y - .5 || box.minY > origin.y + player.getBbHeight() + .5
                || !inFrontHalfDisc(box, origin, forward)) {
            Vec3 delta = target.position().subtract(origin).multiply(1, 0, 1);
            if (delta.lengthSqr() > 1e-8) forward = delta.normalize();
            origin = target.position().subtract(forward.scale(5));
        }
        if (DeniaIllusionEntity.spawnStaffClaw(level, player, stage, damage, origin, forward)) {
            data.putLong(READY, now + Math.max(1, StarsteelSettings.staffClawCooldown()));
            data.putInt(STAGE, stage % 3 + 1);
        }
    }

    public static void strike(ServerLevel level, Player owner, DeniaIllusionEntity hand, Vec3 forward, int stage, float damage) {
        Vec3 origin = hand.position();
        boolean cross = stage == 3;
        StarFantasyBossNetwork.showDeniaClawSlash(hand, origin.add(0, 1.9, 0).add(forward.scale(2)), forward, stage - 1, 1.5F);
        level.playSound(null, origin.x, origin.y + 1.5, origin.z, DeniaClawSlashMessage.attackForStyle(stage - 1).sound(),
                SoundSource.PLAYERS, 1.5F, .92F + level.random.nextFloat() * .16F);
        if (damage <= 0) return;

        AABB area = new AABB(origin.x - RADIUS, origin.y - .5, origin.z - RADIUS,
                origin.x + RADIUS, origin.y + owner.getBbHeight() + .5, origin.z + RADIUS);
        var source = new DamageSource(level.damageSources().playerAttack(owner).typeHolder(), hand, owner);
        Vec3 pull = Vec3.directionFromRotation(0, hand.syncedYaw() + (stage == 1 ? -30 : stage == 2 ? 30 : 0));
        for (var target : level.getEntitiesOfClass(LivingEntity.class, area, t -> PlayerAreaTargeting.canTarget(owner, t))) {
            if (!inFrontHalfDisc(target.getBoundingBox(), origin, forward)) continue;
            Vec3 motion = target.getDeltaMovement();
            boolean hit = PolearmDamage.hurt(target, source, damage * (cross ? 1.5F : 1F));
            if (!hit || !target.isAlive()) continue;
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
            if (!PlayerAreaTargeting.canBePulled(target)) continue;
            double distance = Mth.clamp(target.position().subtract(origin).dot(pull), cross ? 3 : 2, cross ? 6 : 5);
            Vec3 to = origin.add(pull.scale(distance));
            target.teleportTo(to.x, to.y, to.z);
            target.setDeltaMovement(Vec3.ZERO);
            target.fallDistance = 0;
        }
    }

    static boolean inFrontHalfDisc(AABB box, Vec3 origin, Vec3 forward) {
        double x = Mth.clamp(origin.x, box.minX, box.maxX) - origin.x;
        double z = Mth.clamp(origin.z, box.minZ, box.maxZ) - origin.z;
        if (x*x + z*z > RADIUS*RADIUS) return false;
        if (x*forward.x + z*forward.z >= 0) return true;
        Vec3 side = new Vec3(forward.z, 0, -forward.x).scale(RADIUS);
        Vec3 middle = new Vec3(origin.x, box.getCenter().y, origin.z);
        Vec3 a = middle.subtract(side), b = middle.add(side);
        AABB inclusive = box.inflate(1e-7);
        return inclusive.contains(a) || inclusive.contains(b) || inclusive.clip(a, b).isPresent();
    }
}
