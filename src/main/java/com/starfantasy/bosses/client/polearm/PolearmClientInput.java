package com.starfantasy.bosses.client.polearm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient;
import com.starfantasy.bosses.combat.polearm.PolearmPlunge;
import com.starfantasy.bosses.combat.polearm.SpearRise;
import com.starfantasy.bosses.combat.polearm.SpearDash;
import com.starfantasy.bosses.combat.polearm.StaffDash;
import com.starfantasy.bosses.combat.polearm.SpearSweep;
import com.starfantasy.bosses.effect.OppressionMobEffect;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.item.StarFantasyMeleeWeaponItem;
import com.starfantasy.bosses.network.PolearmNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class PolearmClientInput {
    private static final Map<UUID, PolearmNetwork.Motion> pending = new HashMap<>();
    private static ClientLevel level;
    private static boolean down, sent, jumpDown, backward;
    private static PolearmNetwork.Button pressedButton;
    private static long lastRiseStart = Long.MIN_VALUE;
    private static int slot;
    private static Player useLockOwner;
    private static long useLockEnd;
    private static int useLockSlot;
    private static Item useLockItem;

    public static boolean blocksWeaponUse(Player player) {
        return player == useLockOwner && player.level().getGameTime() < useLockEnd
                && player.getInventory().selected == useLockSlot && player.getMainHandItem().is(useLockItem);
    }

    private static PolearmPlunge plunge;
    private static long plungeLoopStart, plungeUntil;
    private static long sweepStart, sweepUntil;
    private static int sweepSlot;
    private static int sweepLiftTicks;

    private PolearmClientInput() {}

    private static boolean activePlayer(Minecraft mc) {
        return BossClientConnection.isPlaying(mc) && mc.player.isAlive() && !mc.player.isSpectator();
    }

    private static boolean equipped(Minecraft mc) {
        return activePlayer(mc) && PolearmItems.hasMoveset(mc.player.getMainHandItem());
    }

    private static boolean vanillaTarget(Minecraft mc) {
        return mc.hitResult instanceof EntityHitResult hit && !PolearmItems.comboTarget(hit.getEntity());
    }

    private static boolean descending(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.player.isAlive() && !mc.player.isSpectator()
                && plunge != null && mc.level.getGameTime() < plungeUntil;
    }

    private static void sample(boolean pressed) {
        Minecraft mc = Minecraft.getInstance();
        boolean eligible = equipped(mc) && mc.screen == null && mc.isWindowActive()
                && !mc.player.isUsingItem() && !OppressionMobEffect.immobilized(mc.player)
                && !VoidWormHopeSceneClient.locked();

        if (sent && (!eligible || !pressed || mc.player.getInventory().selected != slot)) {
            BossClientConnection.send(new PolearmNetwork.Input(PolearmNetwork.Button.RELEASE, slot));
            sent = false;
        }
        boolean back = mc.options.keyDown.isDown();
        boolean staff = eligible && PolearmItems.isStaff(mc.player.getMainHandItem());
        boolean chord = eligible && back && mc.options.keyShift.isDown()
                && (staff || PolearmItems.isSpear(mc.player.getMainHandItem()));
        boolean dash = eligible && mc.options.keyUp.isDown() && mc.options.keyShift.isDown()
                && (staff || PolearmItems.isSpear(mc.player.getMainHandItem()));
        if (eligible && pressed && !down && !descending(mc) && (dash || chord || !vanillaTarget(mc))) {
            slot = mc.player.getInventory().selected;
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
            if (dash) mc.getConnection().send(new ServerboundMovePlayerPacket.Rot(
                    mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround()));
            pressedButton = PolearmNetwork.Button.PRESS;
            if (dash) pressedButton = staff ? PolearmNetwork.Button.STAFF_DASH_PRESS : PolearmNetwork.Button.DASH_PRESS;
            else if (chord) pressedButton = staff || mc.player.onGround()
                    ? PolearmNetwork.Button.UPPERCUT_PRESS : PolearmNetwork.Button.SPEAR_PLUNGE_PRESS;
            if (pressedButton == PolearmNetwork.Button.SPEAR_PLUNGE_PRESS || pressedButton == PolearmNetwork.Button.PRESS
                    && PolearmItems.isSpear(mc.player.getMainHandItem()) && PolearmItems.inSweepAir(mc.player)) {
                mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false));
            }
            var view = staff && (pressedButton == PolearmNetwork.Button.PRESS || pressedButton == PolearmNetwork.Button.UPPERCUT_PRESS) ? StaffCrosshair.sample(mc) : null;
            BossClientConnection.send(new PolearmNetwork.Input(pressedButton, slot, view));
            backward = pressedButton == PolearmNetwork.Button.UPPERCUT_PRESS;
            sent = true;
        }
        if (sent && !staff && back != backward && (pressedButton == PolearmNetwork.Button.UPPERCUT_PRESS
                || pressedButton == PolearmNetwork.Button.PRESS && PolearmItems.isSpear(mc.player.getMainHandItem()))) {
            backward = back;
            BossClientConnection.send(new PolearmNetwork.Input(back ? PolearmNetwork.Button.BACK_DOWN : PolearmNetwork.Button.BACK_UP, slot));
        }
        down = pressed;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.keyAttack.matchesMouse(event.getButton()))
            sample(event.getAction() != GLFW.GLFW_RELEASE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void key(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.keyAttack.matches(event.getKey(), event.getScanCode()))
            sample(event.getAction() != GLFW.GLFW_RELEASE);
    }

    @SubscribeEvent
    public static void vanillaAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!activePlayer(mc)) return;
        var stack = mc.player.getMainHandItem();
        boolean intercept = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK
                ? StarFantasyMeleeWeaponItem.blocksBlockAttack(stack)
                : PolearmItems.hasMoveset(stack) && (sent || !vanillaTarget(mc));
        if (intercept || descending(mc)) {
            event.setSwingHand(false);
            event.setCanceled(true);
            if (mc.gameMode != null && mc.gameMode.isDestroying()) mc.gameMode.stopDestroyBlock();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attackBlock(PlayerInteractEvent.LeftClickBlock event) {
        var mc = Minecraft.getInstance();
        if (event.getLevel().isClientSide() && event.getEntity() == mc.player && (descending(mc) || sent && pressedButton != PolearmNetwork.Button.PRESS)) {
            event.setCanceled(true);
            event.setUseItem(Event.Result.DENY);
            event.setUseBlock(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void move(MovementInputUpdateEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getEntity() != mc.player) return;
        long now = mc.level.getGameTime();
        if (now >= sweepStart && (now < sweepUntil || sweepLiftTicks > 0) && equipped(mc) && !mc.player.isUsingItem()
                && !mc.player.onGround() && mc.player.getInventory().selected == sweepSlot && PolearmItems.isSpear(mc.player.getMainHandItem())) {
            if (sweepLiftTicks > 0) {
                SpearSweep.lift(mc.player);
                sweepLiftTicks--;
            } else SpearSweep.slowFall(mc.player, now - sweepStart);
        } else sweepLiftTicks = 0;
        var dash = SpearDash.get(mc.player);
        boolean falling = descending(mc);
        var flight = StaffDash.get(mc.player);
        if (dash != null && dash.travelling(mc.player) || flight != null && flight.travelling(mc.player))
            event.getInput().jumping = false;
        if (falling) {
            if (PolearmPlunge.hasLanded(mc.player)) plungeUntil = 0;
            else if (now >= plungeLoopStart) plunge.accelerate(mc.player);
        }
        boolean jumping = event.getInput().jumping;
        if (jumping && !jumpDown && equipped(mc) && mc.player.onGround())
            BossClientConnection.send(new PolearmNetwork.Input(PolearmNetwork.Button.JUMP, mc.player.getInventory().selected));
        jumpDown = jumping;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (level != mc.level) {
            level = mc.level;
            plungeUntil = 0;
            sweepUntil = 0;
            sweepLiftTicks = 0;
            lastRiseStart = Long.MIN_VALUE;
            StaffCrosshair.clear();
            sent = down = jumpDown = false;
            pending.values().removeIf(packet -> level == null || !level.dimension().location().equals(packet.dimension()));
        }
        if (mc.player != null && mc.player.isDeadOrDying()) StaffDashBorder.reset();
        sample(mc.options.keyAttack.isDown());
        if (activePlayer(mc)) StaffCrosshair.sendDue(mc);
        if (level != null) pending.values().removeIf(packet -> apply(level, packet));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        sent = down = jumpDown = false;
        StaffDashBorder.reset();
        StaffCrosshair.clear();
        pending.clear();
        useLockOwner = null;
        level = null;
        sweepLiftTicks = 0;
        sweepUntil = 0;
        plungeUntil = 0;
        lastRiseStart = Long.MIN_VALUE;
    }

    public static void confirmSweepLift(long start) {
        if (start == sweepStart && sweepUntil > start) sweepLiftTicks = SpearSweep.LIFT_TICKS;
    }

    public static void receive(PolearmNetwork.Motion packet) {
        var current = Minecraft.getInstance().level;
        if (current == null || !current.dimension().location().equals(packet.dimension())) return;
        StaffRainEffects.receive(packet);
        var local = Minecraft.getInstance().player;
        if (local != null && local.getUUID().equals(packet.player())) {
            if (StaffDash.MOTION.equals(packet.comboId())) StaffDashBorder.onDash(packet.start());
            StaffCrosshair.begin(Minecraft.getInstance(), packet);
            useLockOwner = packet.weaponUseTicks() > 0 && PolearmItems.hasMoveset(local.getMainHandItem()) ? local : null;
            useLockEnd = packet.start() + packet.weaponUseTicks();
            useLockSlot = local.getInventory().selected;
            useLockItem = local.getMainHandItem().getItem();
            if (sweepStart != packet.start() || !SpearSweep.MOTION.equals(packet.comboId())) sweepLiftTicks = 0;
            sweepStart = packet.start();
            sweepUntil = sweepStart + SpearSweep.activeTicks(packet.comboId());
            sweepSlot = local.getInventory().selected;
            if (SpearRise.MOTION.equals(packet.comboId()) && lastRiseStart != packet.start()) {
                lastRiseStart = packet.start();
                SpearRise.launch(local);
            }
            var sequence = PolearmPlunge.forMotion(packet.comboId());
            if (sequence != null && sequence.starts(packet.comboId())) {
                long until = packet.start() + sequence.timeout();
                if (!local.onGround() && current.getGameTime() < until && (sequence != plunge || plungeUntil != until))
                    sequence.begin(local);
                plungeLoopStart = packet.start() + packet.duration();
                plungeUntil = until;
            } else if (sequence != null && sequence.loops(packet.comboId())) {
                plungeLoopStart = packet.start();
                plungeUntil = packet.start() + packet.duration() - sequence.startTicks();
            } else plungeUntil = 0;
            plunge = sequence;
        }
        pending.remove(packet.player());
        if (!apply(current, packet)) pending.put(packet.player(), packet);
    }

    private static boolean apply(ClientLevel current, PolearmNetwork.Motion packet) {
        if (!packet.comboId().isEmpty() && current.getGameTime() >= packet.start() + packet.duration()) return true;
        var player = current.getPlayerByUUID(packet.player());
        if (player == null) return packet.comboId().isEmpty();
        var flight = StaffDash.get(player);
        if (flight != null && flight.start > packet.start()) return true;
        if (StaffDash.MOTION.equals(packet.comboId())) {
            if (flight != null && player.isLocalPlayer() && packet.start() == flight.start + StaffDash.TICKS)
                flight.moveThrough(player, StaffDash.TICKS - 1);
            if (flight == null || flight.start != packet.start())
                StaffDash.begin(player, packet.start(), packet.facing(), packet.groundStart());
        } else StaffDash.clear(player);
        if (SpearDash.motion(packet.comboId())) {
            var old = SpearDash.get(player);
            if (old != null && old.start > packet.start()) return true;
            if (old != null && player.isLocalPlayer() && packet.start() == old.start + SpearDash.TICKS)
                old.moveThrough(player, SpearDash.TICKS - 1);
            if (old == null || old.start != packet.start())
                SpearDash.begin(player, packet.start(), packet.facing(), SpearDash.GROUND.equals(packet.comboId()));
        } else SpearDash.clear(player);
        if (packet.comboId().isEmpty()) PolearmAnimation.stop(player);
        else PolearmAnimation.play(player, packet.comboId(), packet.start(), packet.windup(), packet.duration(), packet.flurry());
        return true;
    }
}
