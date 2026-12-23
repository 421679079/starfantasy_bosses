package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.WeaponProfiles;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.api.PolearmCombatEvent;
import com.starfantasy.bosses.effect.OppressionMobEffect;
import com.starfantasy.bosses.entity.voidworm.VoidWormHopeControl;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.item.WeaponGuard;
import com.starfantasy.bosses.network.PolearmNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class PolearmCombat {
    private static final int ACTIVE_TICKS = 3;
    private static final int SPEAR_DASH_BUFFER_TICKS = 5;
    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();
    private record GroundCharges(long start, int used) {}
    private static final Map<ServerPlayer, GroundCharges> GROUND_DASHES = new WeakHashMap<>();

    record ActiveHit(PolearmMove move, int index, double multiplier, long end, Set<Integer> targets, PolearmPlunge.Impact landing) {}

    private static final class Session {
        final ItemStack weapon;
        final WeaponProfiles.Type type;
        final int slot;
        final List<ActiveHit> activeHits = new ArrayList<>(ACTIVE_TICKS);
        final Set<Integer> struckThisTick = new HashSet<>();
        FlurryTiming flurry;
        Set<Integer> descentTargets;
        Vec3 lastPlungePosition;
        PolearmPlunge plunge;
        PolearmPlunge.Impact impact;
        long start, fallStart, lastStrikeTick = Long.MIN_VALUE;
        int windup, link, comboEnd, loops, nextHit;
        StaffRain rain;
        StaffView lastView;
        long lastViewTick;
        StaffView[] shotViews;
        StaffFieldStage fieldStage;
        boolean handoffSampled;
        boolean held, landed, repeatQueued, backward, roseOffGround;
        boolean sweepLift;
        PolearmMove move, buffered;

        Session(ServerPlayer player) {
            weapon = player.getMainHandItem();
            type = WeaponProfiles.type(weapon);
            slot = player.getInventory().selected;
        }

        boolean canChain(ServerPlayer player) {
            return move.staff() || player.onGround();
        }
    }

    private PolearmCombat() {}

    public static int landingRecovery(ServerPlayer player, long now) {
        Session s = SESSIONS.get(player);
        return s != null && s.move.landing() && s.landed && now < s.start + s.link ? s.link : 0;
    }

    private static int weaponUseLockTicks(Session session) {
        return switch (session.move) {
            case SPEAR_RISE, HALBERD_FALL_START, HALBERD_FALL_LOOP, SPEAR_FALL_START, SPEAR_FALL_LOOP,
                    B_START, B_LOOP, D_START, D_LOOP, STAFF_B_START, STAFF_B_LOOP,
                    SPEAR_B_START, SPEAR_B_LOOP -> Integer.MAX_VALUE;
            case SPEAR_D -> session.comboEnd - 1;
            case SPEAR_DASH_GROUND, SPEAR_DASH_AIR -> SpearDash.TICKS;
            default -> session.comboEnd;
        };
    }

    public static boolean blocksWeaponUse(ServerPlayer player) {
        var session = SESSIONS.get(player);
        return session != null && usable(player, session)
                && player.level().getGameTime() - session.start < weaponUseLockTicks(session);
    }

    static boolean isCurrent(ServerPlayer player, PolearmMove move, ItemStack weapon) {
        Session s = SESSIONS.get(player);
        return s != null && s.move == move && s.weapon == weapon && usable(player, s);
    }

    static boolean canStrike(ServerPlayer player, List<ActiveHit> hits, ItemStack weapon) {
        Session s = SESSIONS.get(player);
        return s != null && s.activeHits == hits && s.weapon == weapon && usable(player, s);
    }

    private static boolean usable(ServerPlayer player, Session s) {
        return s.type == WeaponProfiles.type(s.weapon) && canUseWeapon(player, s.weapon, s.slot);
    }

    public static void onInventoryInput(ServerPlayer player) {
        SpearLanding.onInventoryInput(player);
        Session s = SESSIONS.get(player);
        if (s != null && (s.move.staff() || s.move.buffersComboAttack() || s.move.dash()
                || s.move.flurry() || s.move == PolearmMove.SPEAR_B_START || s.move == PolearmMove.D_LOOP)
                && (player.getInventory().selected != s.slot || player.getMainHandItem() != s.weapon))
            cancel(player);
    }

    public static boolean canUseWeapon(ServerPlayer player, ItemStack weapon, int slot) {
        return mayAct(player)
                && player.getMainHandItem() == weapon && PolearmItems.hasMoveset(weapon)
                && player.getInventory().selected == slot;
    }

    private static boolean mayAct(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isPassenger()
                && !OppressionMobEffect.immobilized(player) && !VoidWormHopeControl.locked(player);
    }

    public static boolean isDescending(ServerPlayer player) {
        Session s = SESSIONS.get(player);
        return s != null && s.move.descending() && mayAct(player);
    }

    public static void input(ServerPlayer player, boolean held) {
        input(player, held, player.level().getGameTime());
    }

    public static void press(ServerPlayer player, boolean uppercut, StaffView view) {
        long now = player.level().getGameTime();
        Session previous = SESSIONS.get(player);
        rememberView(player, previous, view, now);
        input(player, true, now, uppercut, view);
        Session current = SESSIONS.get(player);
        if (current != previous) rememberView(player, current, view, now);
    }

    private static StaffView currentView(ServerPlayer player, Session s, long now) {
        return s.lastView != null && now - s.lastViewTick <= 20 ? s.lastView : StaffView.fromPlayer(player, StaffView.FIRST_PERSON);
    }

    private static void rememberView(ServerPlayer player, Session s, StaffView view, long now) {
        if (view != null && view.valid() && s != null && s.move.staff() && usable(player, s)) {
            s.lastView = view;
            s.lastViewTick = now;
        }
    }

    public static int staffShotTick(String motion, int index, int windup) {
        PolearmMove move = switch (motion) {
            case "staff_a_1" -> PolearmMove.STAFF_A1;
            case "staff_a_2" -> PolearmMove.STAFF_A2;
            case "staff_a_3" -> PolearmMove.STAFF_A3;
            case "staff_combo_c" -> PolearmMove.STAFF_C;
            default -> null;
        };
        return move != null && index >= 0 && index < move.hits.length ? move.hitAt(index, windup) : -1;
    }

    public static void updateShotAim(ServerPlayer player, long start, int index, StaffView view) {
        Session s = SESSIONS.get(player);
        if (index == StaffFieldStage.HANDOFF_SAMPLE) {
            if (s != null && s.start == start && !s.handoffSampled && s.move.staff()
                    && StaffForm.current(s.weapon) == StaffForm.BEAM && view.valid() && usable(player, s)) {
                s.handoffSampled = true;
                rememberView(player, s, view, player.level().getGameTime());
            }
            return;
        }
        if (s != null && s.start == start && s.shotViews != null && index >= s.nextHit && index < s.shotViews.length
                && s.shotViews[index] == null && view.valid() && usable(player, s))
            s.shotViews[index] = view;
    }

    public static void backward(ServerPlayer player, boolean down) {
        Session s = SESSIONS.get(player);
        if (s != null && (s.move == PolearmMove.SPEAR_UPPERCUT || s.buffered == PolearmMove.SPEAR_UPPERCUT))
            s.backward = down;
    }

    public static boolean isDashing(ServerPlayer player) { return SpearDash.get(player) != null || StaffDash.get(player) != null; }

    private static PolearmMove dashMove(ServerPlayer player) {
        return GroundDashMovement.startsOnGround(player) ? PolearmMove.SPEAR_DASH_GROUND : PolearmMove.SPEAR_DASH_AIR;
    }

    private static boolean available(ServerPlayer player, PolearmMove move, long now) {
        return switch (move) {
            case SPEAR_A1, SPEAR_UPPERCUT -> player.onGround();
            case SPEAR_DASH_GROUND -> {
                var charges = GROUND_DASHES.get(player);
                yield charges == null || now >= charges.start + 40 || charges.used < 3;
            }
            case SPEAR_DASH_AIR -> SpearAirDashes.available(player, now);
            case SPEAR_SWEEP -> PolearmItems.inSweepAir(player) && SpearSweep.ready(player, now);
            case SPEAR_FALL_START -> PolearmItems.inPlungeAir(player);
            default -> false;
        };
    }

    private static boolean duringDash(ServerPlayer player, long now, PolearmMove requested) {
        Session s = SESSIONS.get(player);
        if (s == null || !s.move.dash() || !usable(player, s)) return false;
        long remaining = s.start + s.link - now;
        if (remaining <= 0) return false;
        if (remaining <= SPEAR_DASH_BUFFER_TICKS && !player.isUsingItem() && available(player, requested, now)) {
            s.buffered = requested;
            s.held = true;
            s.backward = requested == PolearmMove.SPEAR_UPPERCUT;
        }
        return true;
    }

    public static void dash(ServerPlayer player, long now) {
        var move = dashMove(player);
        if (duringDash(player, now, move) || !canStartSpearSkill(player, now, move) || !available(player, move, now)) return;
        if (move == PolearmMove.SPEAR_DASH_GROUND) {
            var charges = GROUND_DASHES.get(player);
            if (charges == null || now >= charges.start + 40) charges = new GroundCharges(now, 0);
            GROUND_DASHES.put(player, new GroundCharges(charges.start, charges.used + 1));
        } else {
            SpearAirDashes.spend(player, now);
            SpearSweep.reset(player);
        }
        WeaponGuard.onAttack(player);
        Session s = new Session(player);
        s.held = true;
        SESSIONS.put(player, s);
        SpearDash.begin(player, now, player.getYRot(), move == PolearmMove.SPEAR_DASH_GROUND);
        start(player, s, move, now);
        if (SESSIONS.get(player) == s && isDashing(player)) dashTick(player, s, 0);
    }

    private static boolean canStartSpearSkill(ServerPlayer player, long now, PolearmMove move) {
        if (!mayAct(player) || player.isUsingItem() || !PolearmItems.isSpear(player.getMainHandItem())
                || landingRecovery(player, now) > 0) return false;
        Session previous = SESSIONS.get(player);
        return previous == null || !previous.move.descending() && (!usable(player, previous)
                || previous.move == PolearmMove.SPEAR_RISE || now - previous.start >= previous.link
                || (move == PolearmMove.SPEAR_DASH_GROUND ? previous.move.spearGroundCombo()
                        : !player.onGround() && previous.move.sweep()));
    }

    public static void spearPlunge(ServerPlayer player, long now) {
        if (duringDash(player, now, PolearmMove.SPEAR_FALL_START)) return;
        if (!canStartSpearSkill(player, now, PolearmMove.SPEAR_FALL_START) || !PolearmItems.inPlungeAir(player)) return;
        if (SpearDash.get(player) != null) finishDash(player);
        WeaponGuard.onAttack(player);
        Session s = new Session(player);
        s.held = true;
        SESSIONS.put(player, s);
        startPlunge(player, s, PolearmPlunge.SPEAR, now);
    }

    private static void finishDash(ServerPlayer player) {
        SpearDash.clear(player);
        if (player.connection != null && player.isAlive() && !player.isRemoved())
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(),
                    Set.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT));
    }

    private static void dashTick(ServerPlayer player, Session s, int age) {
        var dash = SpearDash.get(player);
        long now = s.start + age;
        if (age >= SpearDash.TICKS) {
            dash.confirmGround(player);
            PolearmMove attack = s.buffered;
            s.buffered = null;
            if (age == s.link && attack != null && (!attack.dash() || attack == dashMove(player))
                    && available(player, attack, now)) {
                if (attack.dash()) dash(player, now);
                else if (attack == PolearmMove.SPEAR_FALL_START) spearPlunge(player, now);
                else input(player, true, now, attack == PolearmMove.SPEAR_UPPERCUT);
                Session next = SESSIONS.get(player);
                if (next != s) {
                    if (next != null && next.move == attack && next.start == now) {
                        next.held = s.held;
                        next.backward = s.backward;
                    }
                    return;
                }
            }
            finishDash(player);
            SESSIONS.remove(player);
            return;
        }
        if (s.lastStrikeTick == now) return;
        s.lastStrikeTick = now;
        if (s.activeHits.isEmpty()) {
            s.activeHits.add(new ActiveHit(s.move, 0, s.move.hits[0], s.start + SpearDash.TICKS, new HashSet<>(), null));
            PolearmStrike.sound(player, s.move, 1);
            MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Active(player, s.weapon, s.move.id, 1));
            if (!isCurrent(player, s.move, s.weapon)) return;
        }
        Vec3 previous = player.position();
        if (age % 2 == 0) PolearmStrike.dashRing(player, dash.forward);
        dash.moveThrough(player, age);
        s.struckThisTick.clear();
        PolearmStrike.scanPath(player, s.weapon, s.activeHits, previous, s.struckThisTick, dash.forward);
    }

    public static void staffDash(ServerPlayer player, long now) {
        if (!mayAct(player) || player.isUsingItem() || !PolearmItems.isStaff(player.getMainHandItem())) return;
        Session old = SESSIONS.get(player);
        if (old != null && !usable(player, old)) {
            cancel(player);
            old = null;
        }
        if (old != null && old.move == PolearmMove.STAFF_DASH && now - old.start < old.link) {
            old.held = true;
            if (now - old.start >= StaffDash.BUFFER_START && StaffDash.available(player, now))
                old.buffered = PolearmMove.STAFF_DASH;
            return;
        }
        if (old != null && old.move == PolearmMove.STAFF_SLAM && now - old.start < old.link) {
            old.held = true;
            if (now - old.start >= old.move.bufferStart(old.link) && StaffDash.available(player, now))
                old.buffered = PolearmMove.STAFF_DASH;
            return;
        }
        if (old != null && !StaffDash.interrupts(old.move) && now - old.start < old.comboEnd) return;
        startStaffDash(player, now, true);
    }

    private static boolean startStaffDash(ServerPlayer player, long now, boolean held) {
        if (!StaffDash.tryStart(player, now)) return false;
        WeaponGuard.onAttack(player);
        Session s = new Session(player);
        s.held = held;
        SESSIONS.put(player, s);
        start(player, s, PolearmMove.STAFF_DASH, now);
        if (SESSIONS.get(player) == s) staffDashTick(player, s, now);
        return true;
    }

    private static void queueStaffInput(Session s, long now, boolean uppercut) {
        s.held = true;
        if (now - s.start >= StaffDash.BUFFER_START)
            s.buffered = uppercut ? PolearmMove.STAFF_SLAM : PolearmMove.STAFF_A1;
    }

    private static void staffDashTick(ServerPlayer player, Session s, long now) {
        var flight = StaffDash.get(player);
        int age = (int)(now - s.start);
        if (age >= s.link) {
            if (s.buffered == PolearmMove.STAFF_DASH) {
                s.buffered = null;
                if (age == s.link && startStaffDash(player, now, s.held)) return;
            }
            StaffDash.finish(player);
            PolearmMove next = s.buffered != null ? s.buffered : s.held ? PolearmMove.STAFF_A1 : null;
            if (next == null) SESSIONS.remove(player);
            else start(player, s, next, now);
            return;
        }
        if (flight == null || s.lastStrikeTick == now) return;
        s.lastStrikeTick = now;
        if (s.activeHits.isEmpty()) {
            s.activeHits.add(new ActiveHit(s.move, 0, s.move.hits[0], s.start + s.link, new HashSet<>(), null));
            PolearmStrike.sound(player, s.move, 1);
            MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Active(player, s.weapon, s.move.id, 1));
            if (SESSIONS.get(player) != s || !usable(player, s)) return;
        }
        Vec3 previous = player.position();
        if (age % 2 == 0) PolearmStrike.dashRing(player, flight.forward);
        flight.moveThrough(player, age);
        s.struckThisTick.clear();
        PolearmStrike.scanPath(player, s.weapon, s.activeHits, previous, s.struckThisTick, flight.forward);
    }

    static void input(ServerPlayer player, boolean held, long now) {
        input(player, held, now, false);
    }

    static void input(ServerPlayer player, boolean held, long now, boolean uppercut) {
        input(player, held, now, uppercut, null);
    }

    private static void input(ServerPlayer player, boolean held, long now, boolean uppercut, StaffView view) {
        Session s = SESSIONS.get(player);
        if (!held) {
            if (s != null) s.held = false;
            return;
        }
        if (landingRecovery(player, now) > 0 || s != null && s.move.descending()) return;
        if (s != null && s.move.landing() && now - s.start >= s.link) {
            SESSIONS.remove(player);
            s = null;
        }
        if (s != null && !usable(player, s)) {
            cancel(player);
            s = null;
        }
        if (!PolearmItems.hasMoveset(player.getMainHandItem()) || !mayAct(player) || player.isUsingItem()) return;
        if (s != null && s.move == PolearmMove.STAFF_DASH) {
            queueStaffInput(s, now, uppercut);
            if (now - s.start >= s.link) staffDashTick(player, s, now);
            return;
        }
        if (s != null && s.move.dash()) {
            if (duringDash(player, now, uppercut ? PolearmMove.SPEAR_UPPERCUT
                    : player.onGround() ? PolearmMove.SPEAR_A1 : PolearmMove.SPEAR_SWEEP)) return;
            finishDash(player);
            SESSIONS.remove(player);
            s = null;
        }
        if (s != null && !s.held && (s.link < s.comboEnd || s.move == PolearmMove.STAFF_A3 || s.move.staffFinisher()
                || s.move.spearFinisher() || s.move == PolearmMove.SPEAR_UPPERCUT)
                && now - s.start >= s.comboEnd) {
            SESSIONS.remove(player);
            s = null;
        }
        if (s != null && s.move == PolearmMove.STAFF_SLAM && now - s.start < s.link) {
            s.held = true;
            if (now - s.start >= s.move.bufferStart(s.link))
                s.buffered = uppercut ? PolearmMove.STAFF_SLAM : PolearmMove.STAFF_A1;
            return;
        }
        if (s != null && (s.move == PolearmMove.STAFF_B_END || s.move == PolearmMove.STAFF_C)
                && now - s.start < s.link) {
            s.held = true;
            return;
        }
        if (s != null && uppercut && (player.onGround() && s.move.spearGroundCombo()
                || s.move.staff() && s.move != PolearmMove.STAFF_SLAM)) {
            s = null;
        }
        if (s != null && s.move == PolearmMove.SPEAR_RISE && !uppercut && !player.onGround()) {
            s = null;
        }
        if (s == null) {
            boolean staff = PolearmItems.isStaff(player.getMainHandItem());
            boolean spear = !staff && PolearmItems.isSpear(player.getMainHandItem());
            boolean sweep = spear && !player.onGround();
            if (sweep && (uppercut || !PolearmItems.inSweepAir(player) || !SpearSweep.spend(player, now))) return;
            boolean plunge = !staff && !spear && !player.onGround();
            if (plunge && !PolearmItems.canPlunge(player)) return;
            WeaponGuard.onAttack(player);
            s = new Session(player);
            SESSIONS.put(player, s);
            s.held = true;
            PolearmMove opener = staff ? PolearmMove.STAFF_A1 : spear ? PolearmMove.SPEAR_A1 : PolearmMove.A1;
            if (staff && uppercut) opener = PolearmMove.STAFF_SLAM;
            if (staff && view != null && view.valid()) {
                s.lastView = view;
                s.lastViewTick = now;
            }
            if (spear && uppercut && player.onGround()) {
                opener = PolearmMove.SPEAR_UPPERCUT;
                s.backward = true;
            }
            if (sweep) start(player, s, PolearmMove.SPEAR_SWEEP, now);
            else if (plunge) startPlunge(player, s, PolearmPlunge.HALBERD, now);
            else start(player, s, opener, now);
            return;
        }
        if (s.held || s.move.aerial() || s.move == PolearmMove.SPEAR_RISE) return;
        s.held = true;
        if (s.move == PolearmMove.SPEAR_UPPERCUT) s.backward = uppercut;
        long age = now - s.start;
        int bufferStart = s.move.bufferStart(s.link);
        if (s.move.buffersComboAttack() && s.canChain(player) && age >= bufferStart && age < s.link)
            s.buffered = s.move.next();
        if ((s.flurry != null && age >= s.flurry.thrustTick(s.move, 2)
                || s.move == PolearmMove.STAFF_B_LOOP && age * 3 >= s.link * 2
                || s.move == PolearmMove.D_LOOP && age >= s.link - 4) && age <= s.link)
            s.repeatQueued = true;
        if (age >= s.link) advance(player, now, true);
    }

    public static void jump(ServerPlayer player) {
        if (landingRecovery(player, player.level().getGameTime()) > 0) return;
        Session s = SESSIONS.get(player);
        if (s == null && PolearmItems.isStaff(player.getMainHandItem())) return;
        if (s != null && (s.move.staff() || s.move.dash())) return;
        if (s == null || !s.move.descending() && s.move != PolearmMove.SPEAR_RISE) cancel(player);
    }

    public static void cancel(ServerPlayer player) {
        if (SpearDash.get(player) != null) finishDash(player);
        StaffDash.finish(player);
        SESSIONS.remove(player);
        PolearmNetwork.stop(player);
    }

    private static void startPlunge(ServerPlayer player, Session s, PolearmPlunge sequence, long now) {
        s.plunge = sequence;
        s.impact = sequence.impact(player);
        s.fallStart = now;
        s.descentTargets = new HashSet<>();
        s.lastPlungePosition = player.position();
        start(player, s, sequence.start, now);
    }

    private static void start(ServerPlayer player, Session s, PolearmMove move, long now) {
        if (move.staff()) s.activeHits.clear();
        s.fieldStage = move.staff() && StaffForm.current(s.weapon) == StaffForm.BEAM ? StaffFieldStage.of(move) : null;
        s.handoffSampled = false;
        s.shotViews = s.fieldStage == null && move.staff() && move != PolearmMove.STAFF_DASH && move.hits.length > 0 ? new StaffView[move.hits.length] : null;
        s.move = move;
        s.start = now;
        s.nextHit = 0;
        s.buffered = null;
        s.repeatQueued = false;
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        int duration;
        if (move.flurry()) {
            double scale = Math.max(1.0 / move.duration, move.timeScale(speed));
            s.flurry = s.flurry == null ? new FlurryTiming(0, scale) : s.flurry.next(move.duration, scale);
            s.loops++;
            s.windup = s.flurry.thrustTick(move, 0);
            duration = s.flurry.tickAt(move.duration);
            s.link = s.comboEnd = duration;
        } else {
            s.flurry = null;
            s.windup = move.windupAt(speed);
            int change = s.windup - move.windup;
            s.link = move.link + change;
            s.comboEnd = move.comboEnd() + change;
            duration = move.duration + change;
        }
        if (move == PolearmMove.B_START || move == PolearmMove.SPEAR_B_START
                || move == PolearmMove.STAFF_B_START || move == PolearmMove.D_START) s.loops = 0;
        if (move == PolearmMove.D_LOOP || move == PolearmMove.STAFF_B_LOOP) s.loops++;
        if (move.startsPlunge()) {
            PolearmStrike.sound(player, move, 1);
            s.plunge.begin(player);
        }
        if (move.landing()) {
            if (s.landed) s.impact.play(player);
            s.activeHits.clear();
            s.lastStrikeTick = Long.MIN_VALUE;
        }
        if (move == PolearmMove.SPEAR_RISE) {
            SpearRise.launch(player);
            duration = Integer.MAX_VALUE;
        }
        if (s.fieldStage != null) StaffFieldAttack.cast(player, s.fieldStage, currentView(player, s, now), now);
        if (move == PolearmMove.STAFF_SLAM) StaffSlam.cast(player, currentView(player, s, now), now);
        PolearmNetwork.RainField field = null;
        if (move == PolearmMove.STAFF_B_START) {
            s.rain = new StaffRain(player, s.weapon, currentView(player, s, now));
        } else if (move == PolearmMove.STAFF_B_LOOP || move == PolearmMove.STAFF_B_END) {
            if (move == PolearmMove.STAFF_B_LOOP && s.loops == 1) s.rain.beginLoop(now);
            field = s.rain.field();
            PolearmStrike.sound(player, move, 1);
        } else s.rain = null;
        PolearmNetwork.play(player, move.id, now, s.windup, duration, s.flurry, weaponUseLockTicks(s), field);
        MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.ComboStart(player, s.weapon, move.id));
        if (!isCurrent(player, move, s.weapon)) return;
        if (move == PolearmMove.STAFF_A1 || move == PolearmMove.STAFF_A2
                || move == PolearmMove.STAFF_A3 || move == PolearmMove.STAFF_B_START) {
            s.activeHits.add(new ActiveHit(move, 0, .2, now + 1, new HashSet<>(), null));
            PolearmStrike.scan(player, s.weapon, s.activeHits, null, false, new HashSet<>(), false);
        } else if (move.startsPlunge() || move.landing() && s.landed || s.flurry != null && s.windup == 0) {
            strikeTick(player, s, 0);
        }
    }

    private static void strikeTick(ServerPlayer player, Session s, int age) {
        if (s.move.staff()) {
            if (s.fieldStage != null) return;
            if (s.rain != null) {
                s.rain.tick(player, s.move, s.weapon, s.start + age, s.loops);
                return;
            }
            if (s.nextHit < s.move.hits.length && age == s.move.hitAt(s.nextHit, s.windup)) {
                int index = s.nextHit++;
                long now = s.start + age;
                if (s.shotViews[index] != null) {
                    s.lastView = s.shotViews[index];
                    s.lastViewTick = now;
                }
                StaffView view = currentView(player, s, now);
                StaffBeam beam = StaffBeam.aim(player, s.weapon, s.move, index, now, view);
                if (index == 0) PolearmStrike.sound(player, s.move, 1);
                beam.fire(player);
            }
            return;
        }
        if (s.move.landing() && !s.landed) return;
        long now = s.start + age;
        boolean vortex = s.move == PolearmMove.D_LOOP;
        boolean vortexTick = vortex && age > 0 && age <= s.link && s.lastStrikeTick != now;
        boolean due = vortex ? vortexTick && age % 2 == 1 : s.nextHit < s.move.hits.length && age >= (s.flurry == null
                ? s.move.hitAt(s.nextHit, s.windup) : s.flurry.thrustTick(s.move, s.nextHit));
        if (s.lastStrikeTick == now && !due) return;
        if (s.lastStrikeTick != now) s.struckThisTick.clear();
        s.lastStrikeTick = now;
        s.activeHits.removeIf(hit -> now >= hit.end());
        while (due) {
            PolearmMove move = s.move;
            boolean descending = move.descending();
            int index = vortex ? 0 : s.nextHit++;
            double multiplier = move.hits[index];
            var landing = move.landing() ? s.impact : null;
            long end = descending ? s.start + s.comboEnd
                    : now + (vortex || move.spear() || move.landing() ? 1 : ACTIVE_TICKS);
            s.activeHits.add(new ActiveHit(move, index, multiplier, end,
                    descending ? s.descentTargets : new HashSet<>(), landing));
            if (!move.aerial()) PolearmStrike.sound(player, move, index + 1);
            MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Active(player, s.weapon, s.move.id, index + 1));
            if (!isCurrent(player, move, s.weapon)) return;
            due = s.flurry != null && s.nextHit < move.hits.length && age >= s.flurry.thrustTick(move, s.nextHit);
        }
        if (!s.activeHits.isEmpty() && canStrike(player, s.activeHits, s.weapon)
                && (!s.move.descending() || player.position().equals(s.lastPlungePosition))) {
            boolean hit = PolearmStrike.scan(player, s.weapon, s.activeHits, null, false, s.struckThisTick, vortex);
            if (SESSIONS.get(player) != s) return;
            if (hit && s.move.sweep() && age == SpearSweep.HIT_TICK
                    && !PolearmItems.inSustainedFlightOrWater(player)) {
                s.sweepLift = true;
                PolearmNetwork.confirmSweepLift(player, s.start);
            }
        }
        if (s.sweepLift && age >= SpearSweep.HIT_TICK && age < SpearSweep.HIT_TICK + SpearSweep.LIFT_TICKS)
            SpearSweep.lift(player);
        if (vortexTick && isCurrent(player, PolearmMove.D_LOOP, s.weapon)) PolearmStrike.pullVortexTargets(player);
    }

    private static void refreshAirDashesOnLanding(ServerPlayer player) {
        if (!player.onGround()) return;
        if ((SpearAirDashes.used(player) > 0 || SpearSweep.used(player)) && PolearmPlunge.hasLanded(player)) {
            SpearAirDashes.reset(player);
            SpearSweep.reset(player);
            Session s = SESSIONS.get(player);
            if (s != null && s.move.sweep()) cancel(player);
        }
    }

    public static void onAcceptedMovement(ServerPlayer player) {
        onAcceptedMovement(player, player.level().getGameTime());
    }

    static void onAcceptedMovement(ServerPlayer player, long now) {
        refreshAirDashesOnLanding(player);
        Session s = SESSIONS.get(player);
        if (s != null && s.move == PolearmMove.SPEAR_RISE) {
            if (!player.onGround()) {
                s.roseOffGround = true;
                return;
            }
            if (!s.roseOffGround) {
                long age = now - s.start;
                boolean blockedAbove = age > 2 && !player.level().noCollision(player, player.getBoundingBox().move(0, .05, 0));
                boolean settled = age > 40 && PolearmPlunge.hasLanded(player);
                if (!blockedAbove && !settled) return;
            }
            SESSIONS.remove(player);
            PolearmNetwork.play(player, SpearRise.LAND, now, 0, 5);
            return;
        }
        if (s == null || !s.move.descending() || !mayAct(player)) return;
        boolean landed = PolearmPlunge.hasLanded(player);
        Vec3 previous = s.lastPlungePosition;
        s.lastPlungePosition = player.position();
        if (!s.lastPlungePosition.equals(previous) && !s.activeHits.isEmpty() && usable(player, s)) {
            PolearmStrike.scan(player, s.weapon, s.activeHits, previous,
                    landed && s.plunge.skipDescentAtImpact(), new HashSet<>(), false);
            if (SESSIONS.get(player) != s) return;
        }
        if (landed) {
            s.landed = usable(player, s);
            start(player, s, s.plunge.end, now);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof ServerPlayer player)) return;
        long now = player.level().getGameTime();
        if (e.phase == TickEvent.Phase.END) advance(player, now);
        else {
            Session s = SESSIONS.get(player);
            if (s != null && s.move.sweep() && usable(player, s) && !player.isUsingItem() && now - s.start < s.link)
                SpearSweep.slowFall(player, now - s.start);
        }
    }

    static void advance(ServerPlayer player, long now) {
        StaffFieldAttack.tick(player, now);
        StaffSlam.tick(player, now);
        StaffBeam.tick(player, now);
        SpearAirDashes.tick(player, now);
        if (player.onGround() && !isDescending(player)) refreshAirDashesOnLanding(player);
        advance(player, now, false);
    }

    private static void advance(ServerPlayer player, long now, boolean freshPress) {
        Session s = SESSIONS.get(player);
        if (s == null) {
            PolearmNetwork.tickRecovery(player, now);
            return;
        }
        if (!mayAct(player) || s.type != WeaponProfiles.type(s.weapon)
                || !s.move.descending() && (!usable(player, s) || player.isUsingItem())) {
            cancel(player);
            return;
        }
        int age = (int)(now - s.start);
        if (s.move == PolearmMove.STAFF_DASH) {
            staffDashTick(player, s, now);
            return;
        }
        if (s.move.dash()) {
            dashTick(player, s, age);
            return;
        }
        if (!s.canChain(player)) s.buffered = null;
        if (s.move == PolearmMove.SPEAR_RISE) return;
        if (s.move.sweep()) {
            if (player.onGround()) { cancel(player); return; }
            strikeTick(player, s, age);
            if (!isCurrent(player, s.move, s.weapon)) return;
            if (age >= s.comboEnd) SESSIONS.remove(player);
            return;
        }
        if (s.move.descending()) {
            if (now - s.fallStart >= s.plunge.timeout()) {
                start(player, s, s.plunge.end, now);
            } else {
                if (s.move == s.plunge.start && age >= s.link) start(player, s, s.plunge.loop, now);
                if (s.move == s.plunge.loop) s.plunge.accelerate(player);
                if (usable(player, s)) strikeTick(player, s, (int)(now - s.start));
            }
            return;
        }
        strikeTick(player, s, age);
        if (s.move == PolearmMove.SPEAR_UPPERCUT && SESSIONS.get(player) == s
                && age == SpearRise.TAKEOFF_TICK && s.held && s.backward && player.onGround()) {
            start(player, s, PolearmMove.SPEAR_RISE, now);
            return;
        }
        if (SESSIONS.get(player) != s || age < s.link) return;
        PolearmMove next = null;
        if (s.move == PolearmMove.D_START) next = PolearmMove.D_LOOP;
        else if (s.move == PolearmMove.B_START) next = PolearmMove.B_LOOP;
        else if (s.move == PolearmMove.SPEAR_B_START) next = PolearmMove.SPEAR_B_LOOP;
        else if (s.move == PolearmMove.STAFF_B_START) next = PolearmMove.STAFF_B_LOOP;
        else if (s.move.flurry() || s.move == PolearmMove.D_LOOP || s.move == PolearmMove.STAFF_B_LOOP) {
            int limit = s.move.repeatLimit();
            boolean repeat = s.loops < limit && (s.repeatQueued || age == s.link && s.held);
            if (!repeat && s.loops < limit && age == s.link) return;
            PolearmMove end = switch (s.move) {
                case D_LOOP -> PolearmMove.D_END;
                case STAFF_B_LOOP -> PolearmMove.STAFF_B_END;
                case SPEAR_B_LOOP -> PolearmMove.SPEAR_B_END;
                default -> PolearmMove.B_END;
            };
            start(player, s, repeat ? s.move : end, s.start + s.link);
            return;
        } else if (s.buffered != null && age == s.link && s.canChain(player)) {
            next = s.buffered;
            if (next == PolearmMove.STAFF_DASH) {
                if (startStaffDash(player, now, s.held)) return;
                next = s.held ? PolearmMove.STAFF_A1 : null;
            }
        } else if (!s.move.landing() && s.held && s.canChain(player)) {
            next = s.move.comboFollowUp(age - s.windup + s.move.windup, freshPress);
        }
        if (next != null) start(player, s, next, now);
        else if (age >= s.comboEnd) SESSIONS.remove(player);
    }

    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Session s = SESSIONS.get(player);
            if (s != null && s.move.landing()) {
                PolearmNetwork.stop(player);
            } else jump(player);
        }
    }
    @SubscribeEvent public static void use(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && (isDescending(player) || isDashing(player))) event.setCanceled(true);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { StaffBeam.remove(p); StaffSlam.remove(p); StaffFieldAttack.remove(p); cancel(p); }
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { StaffBeam.remove(p); StaffSlam.remove(p); StaffFieldAttack.remove(p); cancel(p); }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { StaffBeam.remove(p); StaffSlam.remove(p); StaffFieldAttack.remove(p); cancel(p); }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { SESSIONS.clear(); GROUND_DASHES.clear(); StaffBeam.clear(); StaffSlam.clear(); StaffFieldAttack.clear(); }
}
