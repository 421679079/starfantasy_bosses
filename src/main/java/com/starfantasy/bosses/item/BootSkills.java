package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.network.BootDashMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.library.combat.Invincibility;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class BootSkills {
    private static final double SLIDE_SPEED = .75;
    private static final int SLIDE_TICKS = 4;
    private static final double NORMAL_LANDING_DEPTH = 5;
    private record Slide(Vec3 velocity, int ticks) {}
    private static final Map<ServerPlayer, Slide> SLIDES = new WeakHashMap<>();

    private BootSkills() {}

    public static StarsteelSettings.BootSkill skill(ItemStack stack) {
        return stack.getItem() instanceof ConfiguredArmorItem armor ? armor.bootSkill() : null;
    }

    public static StarsteelSettings.BootSkill readySkill(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || player.isPassenger()) return null;
        var skill = skill(player.getItemBySlot(EquipmentSlot.FEET));
        if (skill == null || skill.dash() && (!player.onGround() || player.isFallFlying())) return null;
        return ArmorSkillCooldown.BOOTS.active(player) ? null : skill;
    }

    public static void use(ServerPlayer player, float forward, float left) {
        if (!Float.isFinite(forward) || !Float.isFinite(left)) return;
        var skill = readySkill(player);
        if (skill == null) return;
        ArmorSkillCooldown.BOOTS.start(player, skill.cooldownTicks());
        Invincibility.grant(player, skill.invincibilityTicks());
        if (skill.dash()) dash(player, Mth.clamp(forward, -1, 1), Mth.clamp(left, -1, 1));
        else teleport(player, skill.teleportDistance());
    }

    private static void dash(ServerPlayer player, float forward, float left) {
        boolean backstep = forward * forward + left * left < .01;
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 direction = backstep ? look.reverse()
                : look.scale(forward).add(look.z * left, 0, -look.x * left).normalize();
        SLIDES.put(player, new Slide(direction.scale(SLIDE_SPEED), SLIDE_TICKS));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, .7F, .8F);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new BootDashMessage(player.getUUID(), backstep));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) advance(player);
    }

    static void advance(ServerPlayer player) {
        var slide = SLIDES.remove(player);
        if (slide == null || !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()) return;
        var velocity = slide.velocity();
        player.setDeltaMovement(velocity.x, player.getDeltaMovement().y, velocity.z);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.hurtMarked = true;
        if (slide.ticks() > 1) SLIDES.put(player, new Slide(velocity, slide.ticks() - 1));
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { SLIDES.remove(event.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { SLIDES.remove(event.getEntity()); }

    private static void teleport(ServerPlayer player, double distance) {
        SLIDES.remove(player);
        var from = player.position();
        var to = destination(player, distance);
        player.teleportTo(to.x, to.y, to.z);
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(player, from, player.position(), player.getBbHeight() * .5F);
    }

    static Vec3 destination(ServerPlayer player, double distance) {
        Vec3 target = aimedDestination(player, distance);
        Vec3 offset = target.subtract(player.position());
        if (offset.lengthSqr() == 0) return target;
        double depth = player.isShiftKeyDown() ? distance : NORMAL_LANDING_DEPTH;
        var box = player.getBoundingBox().move(offset);
        double probe = -depth - .001;
        var blocks = player.serverLevel().getBlockCollisions(player, box.expandTowards(0, probe, 0));
        double dy = Shapes.collide(Direction.Axis.Y, box, blocks, probe);
        if (dy < -depth || dy >= 0 || !fits(player, offset.add(0, dy, 0))) return target;
        return target.add(0, dy, 0);
    }

    private static Vec3 aimedDestination(ServerPlayer player, double distance) {
        var level = player.serverLevel();
        Vec3 eyes = player.getEyePosition(), look = player.getLookAngle().normalize(), from = player.position();
        for (double d = 0; d < distance; d += 1) {
            var next = eyes.add(look.scale(Math.min(distance, d + 1)));
            if (!level.hasChunkAt(BlockPos.containing(next))) {
                distance = d;
                break;
            }
        }
        if (distance == 0) return from;
        var hit = level.clip(new ClipContext(eyes, eyes.add(look.scale(distance)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 offset = hit.getLocation().subtract(eyes);
        if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP) {
            offset = hit.getLocation().subtract(from);
            if (offset.lengthSqr() > distance * distance) offset = offset.normalize().scale(distance);
            if (offset.y > 0 && fits(player, offset)) {
                var rise = new Vec3(0, offset.y, 0);
                if (clearance(player, Vec3.ZERO, rise) == 1 && clearance(player, rise, offset.subtract(rise)) == 1)
                    return from.add(offset);
            }
        } else if (offset.y < 0 && player.onGround()) {
            var probe = hit.getLocation().subtract(look.scale(.001));
            var floor = level.clip(new ClipContext(probe, probe.add(0, -player.getEyeHeight(), 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (floor.getType() == HitResult.Type.BLOCK && floor.getDirection() == Direction.UP)
                offset = new Vec3(offset.x, Math.min(0, floor.getLocation().y - from.y), offset.z);
        }
        return from.add(offset.scale(clearance(player, Vec3.ZERO, offset)));
    }

    private static double clearance(ServerPlayer player, Vec3 startOffset, Vec3 offset) {
        int steps = Math.max(1, Mth.ceil(offset.length() * 4));
        for (int step = 1; step <= steps; step++) {
            double end = (double) step / steps;
            if (fits(player, startOffset.add(offset.scale(end)))) continue;
            double start = (double) (step - 1) / steps;
            for (int i = 0; i < 9; i++) {
                double mid = (start + end) * .5;
                if (fits(player, startOffset.add(offset.scale(mid)))) start = mid;
                else end = mid;
            }
            return start;
        }
        return 1;
    }

    private static boolean fits(ServerPlayer player, Vec3 offset) {
        var box = player.getBoundingBox().move(offset);
        var level = player.serverLevel();
        var border = level.getWorldBorder();
        return box.minY >= level.getMinBuildHeight() && box.maxY <= level.getMaxBuildHeight()
                && box.minX >= border.getMinX() && box.maxX <= border.getMaxX()
                && box.minZ >= border.getMinZ() && box.maxZ <= border.getMaxZ()
                && level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
                                      BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && level.noCollision(player, box);
    }
}
