package com.starfantasy.bosses.client.polearm;

import com.starfantasy.library.vfx.client.polearm.PolearmTracks;
import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Clip;
import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Joint;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.combat.polearm.FlurryTiming;
import com.starfantasy.bosses.combat.polearm.PolearmPlunge;
import com.starfantasy.bosses.combat.polearm.SpearDash;
import com.starfantasy.bosses.combat.polearm.StaffDash;
import com.starfantasy.bosses.combat.polearm.SpearRise;
import com.starfantasy.bosses.combat.polearm.SpearSweep;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.joml.Quaternionf;

public final class PolearmAnimation {
    private PolearmAnimation() {}
    private static final PolearmTracks HALBERD = new PolearmTracks(PolearmAnimation.class, "starfantasy_bosses",
            "vanilla", "ysm", "halberd_first_person", "combo_a_1");
    private static final PolearmTracks STAFF = new PolearmTracks(PolearmAnimation.class, "starfantasy_bosses",
            "staff_vanilla", "staff_ysm", "staff_first_person", "staff_a_1");
    private static final float RISE_RELEASE_START = 6;
    private static final float RISE_RELEASE_END = 8;

    private record Motion(String id,long start,int windup,int duration,FlurryTiming flurry) {
        PolearmPlunge plunge() { return PolearmPlunge.forMotion(id); }

        PolearmTracks tracks() {
            if (id.startsWith("staff_")) return STAFF;
            return id.startsWith("spear_") ? PolearmTracks.SPEAR : HALBERD;
        }

        Clip clip(boolean ysm) {
            String key = switch (id) {
                case "spear_falling_start" -> "combo_falling_start";
                case "spear_falling_loop" -> "combo_falling_loop";
                case "spear_falling_end" -> "combo_falling_end";
                default -> id;
            };
            return tracks().clip(key, ysm);
        }

        String wheelCamera() {
            return switch (id) {
                case "combo_d_start" -> "wind_wheel_start";
                case "combo_d_loop" -> "wind_wheel_loop";
                case "combo_d_end" -> "wind_wheel_end";
                default -> null;
            };
        }

        boolean hasCamera(PolearmTracks tracks) {
            return wheelCamera() != null || tracks.hasCamera(id);
        }

        Joint camera(PolearmTracks tracks, float time) {
            String wheel = wheelCamera();
            return wheel == null ? tracks.sampleCamera(id, time) : PolearmTracks.SPEAR.sampleCamera(wheel, time);
        }

        boolean awaitingRepeat() {
            return switch (id) {
                case "combo_b_start", "combo_b_loop", "combo_d_start", "combo_d_loop",
                        "spear_combo_b_start", "spear_combo_b_loop",
                        "staff_combo_b_start", "staff_combo_b_loop" -> true;
                default -> false;
            };
        }
        boolean connectsTo(Motion next) {
            if (start + duration != next.start) return false;
            return switch (id) {
                case "combo_b_start", "combo_b_loop" -> next.id.equals("combo_b_loop") || next.id.equals("combo_b_end");
                case "spear_combo_b_start", "spear_combo_b_loop" ->
                        next.id.equals("spear_combo_b_loop") || next.id.equals("spear_combo_b_end");
                case "staff_combo_b_start", "staff_combo_b_loop" ->
                        next.id.equals("staff_combo_b_loop") || next.id.equals("staff_combo_b_end");
                case "combo_d_start", "combo_d_loop" -> next.id.equals("combo_d_loop") || next.id.equals("combo_d_end");
                default -> false;
            };
        }
        int displayDuration() {
            return awaitingRepeat() ? duration + HANDOFF_GRACE + HANDOFF_FADE : duration;
        }
        float endWeight(float age, Clip clip, float ticks, View view) {
            if (StaffDash.MOTION.equals(id))
                return 1 - VanillaSpearPose.ease(StaffDash.TICKS, StaffDash.ANIMATION_TICKS, age);
            if (view != View.FIRST_PERSON && SpearRise.MOTION.equals(id))
                return 1 - VanillaSpearPose.ease(RISE_RELEASE_START, RISE_RELEASE_END, age);
            if (view == View.VANILLA && SpearRise.LAND.equals(id)) return 0;
            if (awaitingRepeat()) return Mth.clamp((displayDuration() - age) / HANDOFF_FADE, 0, 1);
            return clip.attackWeight(ticks);
        }
        float clock(float elapsed, Clip clip) {
            if (SpearSweep.MOTION.equals(id)) return Math.min(clip.length(), elapsed);
            if (plunge() != null && plunge().loops(id)) return elapsed % clip.length();
            if (SpearRise.MOTION.equals(id)) {
                float ascent = RISE_RELEASE_END;
                return elapsed < ascent ? elapsed : ascent + (elapsed - ascent) % (clip.length() - ascent);
            }
            if (flurry != null) {
                float age = flurry.animationAge(elapsed);
                if (id.equals("spear_combo_b_loop")) return Math.min(clip.length(), age);
                age = Math.min(FlurryTiming.LENGTH, age);
                if (age <= FlurryTiming.FIRST_THRUST) return clip.windup() * age / FlurryTiming.FIRST_THRUST;
                float progress = (age - FlurryTiming.FIRST_THRUST) / (FlurryTiming.LENGTH - FlurryTiming.FIRST_THRUST);
                return Mth.lerp(progress, clip.windup(), clip.length());
            }
            if(clip.windup()>0 && windup>0 && elapsed<=windup) return clip.windup()*elapsed/windup;
            float sinceHit = Math.max(0, elapsed - windup);
            if (clip.link() > 0) return Math.min(clip.length(), clip.windup() + sinceHit);
            float trackAfterHit = clip.length() - clip.windup();
            int playbackTicks = Math.max(1, duration - windup);
            int authoredTicks = Mth.ceil(clip.length()) - Mth.ceil(clip.windup());
            if (playbackTicks > authoredTicks && clip.recovery() > clip.windup() && clip.recovery() < clip.length()) {
                float recoveryStart = authoredTicks * (clip.recovery() - clip.windup()) / trackAfterHit;
                if (sinceHit >= recoveryStart) {
                    float progress = (sinceHit - recoveryStart) / (playbackTicks - recoveryStart);
                    return Mth.clampedLerp(clip.recovery(), clip.length(), progress);
                }
                playbackTicks = authoredTicks;
            }
            return Math.min(clip.length(), clip.windup() + sinceHit * trackAfterHit / playbackTicks);
        }
    }
    private static final int HANDOFF_GRACE = 4;
    private static final int HANDOFF_FADE = 2;
    private record Playback(Motion current, Motion previous, float blendStart, Item item, int slot, StaffAir staffAir) {}
    private enum View { VANILLA, YSM, FIRST_PERSON }
    private static final Map<Player,Playback> ACTIVE=new WeakHashMap<>();

    public static boolean hasMotions() { return !ACTIVE.isEmpty(); }

    public static boolean staffAttackSince(Player player, double release, double now) {
        var state = ACTIVE.get(player);
        if (state == null || state.current.tracks() != STAFF) return false;
        long start = state.current.start;
        return start >= Math.floor(release) && start <= now && now < start + state.current.displayDuration();
    }

    public static boolean ysmAirborne(LivingEntity player) {
        return !player.onGround() && !player.isPassenger() && !player.isFallFlying() && !player.isSwimming()
                && !player.isInWaterOrBubble() && !player.isInLava() && !player.onClimbable() && !player.isSleeping();
    }

    public static boolean usesStaffAir(Player player) {
        return PolearmItems.isStaff(player.getMainHandItem()) && player.isAlive() && !player.isSpectator()
                && ysmAirborne(player);
    }

    private static final class StaffAir {
        private double changed = Double.NaN;
        private float from, target;

        float sample(boolean airborne, double now) {
            float next = airborne ? 1 : 0;
            if (Double.isNaN(changed)) {
                from = target = next;
                changed = now;
            } else if (target != next) {
                from = weight(now);
                target = next;
                changed = now;
            }
            return weight(now);
        }

        private float weight(double now) {
            return Mth.lerp(VanillaSpearPose.ease(0, 2, (float)(now - changed)), from, target);
        }
    }

    public static Float dashYaw(Player player) {
        var flight = StaffDash.get(player);
        if (flight != null && flight.travelling(player)) return flight.yaw;
        var dash = SpearDash.get(player);
        return dash != null && dash.showing(player) ? dash.yaw : null;
    }

    public static void play(Player actor,String id,long start,int windup,int duration) {
        play(actor, id, start, windup, duration, null);
    }
    public static void play(Player actor,String id,long start,int windup,int duration,FlurryTiming flurry) {
        play(actor, id, start, windup, duration, flurry, false);
    }
    public static void play(Player actor,String id,long start,int windup,int duration,FlurryTiming flurry,boolean ink) {
        var next=new Motion(id,start,windup,duration,flurry);
        if (duration < 1 || next.clip(true) == null) return;
        var old=ACTIVE.get(actor);
        Motion from=old==null || old.item != actor.getMainHandItem().getItem()
                || old.slot != actor.getInventory().selected ? null : old.current;
        if(from!=null && (from.equals(next) || from.start>start)) return;
        if(from!=null && from.start+from.duration<start) from=null;
        float blendStart=0;
        if(from!=null && from.connectsTo(next)) {
            long late=actor.level().getGameTime()-start;
            if(late>HANDOFF_GRACE) from=null;
            else if(late>0) blendStart=late+Minecraft.getInstance().getFrameTime();
            else if(!next.id.equals("spear_combo_b_end")) blendStart=-1;
        }
        var stack=actor.getMainHandItem();
        StaffAir air = null;
        if (next.tracks() == STAFF) air = from != null && old.staffAir != null ? old.staffAir : new StaffAir();
        ACTIVE.put(actor,new Playback(next,from,blendStart,PolearmItems.hasMoveset(stack)?stack.getItem():null,actor.getInventory().selected,air));
        SpearAttackEffects.play(actor, id, start, windup, flurry, ink);
    }
    public static void stop(Player actor) { ACTIVE.remove(actor); SpearAttackEffects.stop(actor); }
    public interface SkeletonPose {
        Joint joint(String name);
        java.util.Set<String> bones();
        float weight();
        boolean spear();
        default boolean usesSpearRig() { return spear(); }
        default float baseLegWeight(LivingEntity player, float walk) { return 0; }
    }

    private record LoopPose(Clip clip, float age, float weight, boolean spear) implements SkeletonPose {
        public Joint joint(String name) { return clip.joint(name, age % clip.length()); }
        public java.util.Set<String> bones() { return clip.data().keySet(); }
    }

    public static SkeletonPose ysmAirPose(String id, float age, float weight) {
        return new LoopPose(PolearmTracks.SPEAR.clip(id, true), age, weight, true);
    }

    public static SkeletonPose ysmStaffAir(Player player, float partial) {
        if (!usesStaffAir(player)) return null;
        return new LoopPose(STAFF.clip("staff_air", true), player.tickCount + partial, 1, false);
    }

    public static SkeletonPose ysmStaffIdle(Player player, float partial) {
        if (!PolearmItems.isStaff(player.getMainHandItem()) || !player.isAlive() || player.isSpectator()
                || player.isUsingItem() || player.isPassenger() || player.isSleeping() || player.isSwimming()
                || player.isFallFlying() || player.onClimbable()) return null;
        if (player.onGround() ? player.isCrouching() : !ysmAirborne(player)) return null;
        float weight = player.onGround() ? 1 - VanillaSpearPose.ease(.01f, .25f, player.walkAnimation.speed(partial)) : 1;
        if (weight <= 0) return null;
        return new LoopPose(STAFF.clip("staff_idle", true), player.tickCount + partial, weight, false);
    }

    public static final class Frame implements SkeletonPose {
        private final Motion motion, previous;
        private final Clip clip, old;
        private final float ticks, oldTicks, mix, staffAir;
        private final boolean authoredEntry;
        private final PolearmTracks tracks;
        private final boolean verticalWeapon;
        public final float weight;
        private Frame(Playback state,float age,View view,PolearmTracks tracks,float staffAir) {
            motion=state.current;previous=state.previous;
            this.tracks = tracks;
            this.staffAir = staffAir;
            boolean vertical = motion.plunge() == PolearmPlunge.SPEAR;
            verticalWeapon = vertical && view != View.YSM;
            clip = motion.clip(view == View.YSM);
            old = previous == null || previous.tracks() != tracks ? null : previous.clip(view == View.YSM);
            float clock = motion.clock(age, clip);
            ticks = clip.poseTime(clock);
            float entry = Mth.clamp((age-state.blendStart)/Math.max(.25f,Math.min(1f,motion.windup)),0,1);
            if (tracks == STAFF && old != null && !previous.connectsTo(motion)) {
                entry = Mth.clamp(age / 2, 0, 1);
                entry *= entry * (3 - 2 * entry);
            }
            boolean earliestLink = old != null && old.link() > 0
                    && motion.start - previous.start == old.link() + previous.windup - (int)old.windup();
            authoredEntry = earliestLink && clip.entry() != null
                    && (tracks != STAFF || previous.id.equals("staff_combo_b_start"));
            if (StaffDash.MOTION.equals(motion.id)) entry = VanillaSpearPose.ease(0, 1.5f, age);
            if (vertical || authoredEntry || earliestLink && clip.bakedEntry()) entry = 1;
            if (view == View.FIRST_PERSON && earliestLink && motion.id.equals("staff_a_3")
                    && previous.id.equals("staff_a_2")) entry = 1;
            if (view == View.FIRST_PERSON && (motion.id.equals("combo_d_loop") || motion.id.equals("combo_d_end"))) entry = 1;
            float incoming = vertical ? 1 : entry * motion.endWeight(age, clip, clock, view);
            if (old == null) {
                oldTicks = 0;
                mix = 1;
                weight = incoming;
            } else {
                float previousAge = motion.start - previous.start + (tracks == STAFF ? age : 0);
                float previousClock = previous.clock(previousAge, old);
                oldTicks = old.poseTime(previousClock);
                float outgoing = (1 - entry) * previous.endWeight(previousAge, old, previousClock, view);
                weight = outgoing + incoming;
                mix = weight > 0 ? incoming / weight : 1;
            }
        }
        Joint restGrip() { return tracks.restGrip(); }
        public Joint joint(String name) {
            Joint now = authoredEntry && ticks < (staff() ? 4 : 1)
                    ? Clip.interpolate(clip.entry().get(name), ticks) : clip.joint(name,ticks);
            if (verticalWeapon && name.equals("weapon"))
                return new Joint(now.pos(), new Quaternionf().rotationX(-Mth.HALF_PI), now.scaleZ(), now.stanceDrop());
            return old==null||mix>=1||!old.data().containsKey(name)?now:old.joint(name,oldTicks).blend(now,mix);
        }
        public float baseLegWeight(LivingEntity player, float walk) {
            if (staff()) {
                if (!player.onGround() && !ysmAirborne(player)) return 0;
                float contact = staffContact();
                if (old != null && mix < 1)
                    contact = Mth.lerp(mix, staffGround(previous.id, oldTicks), contact);
                float stride = VanillaSpearPose.ease(.01f, .25f, walk);
                return contact * Mth.lerp(staffAir, stride, 1);
            }
            if (spear() || !player.onGround() || motion.id.equals("combo_d") || motion.plunge() != null) return 0;
            float gait = Mth.clamp(walk * 3, 0, 1);
            float still = 1 - Mth.clamp(walk / .12f, 0, 1);
            return Mth.lerp(still * still * (3 - 2 * still), gait, 2f / 3f);
        }
        private float staffContact() {
            if (authoredEntry && motion.id.equals("staff_combo_b_loop"))
                return staffGround("staff_combo_b_start", 15 + ticks);
            return staffGround(motion.id, ticks);
        }
        float staffChannelGait() {
            if (StaffDash.MOTION.equals(motion.id)) return 0;
            return motion.id.startsWith("staff_combo_b_") ? staffContact() : 1;
        }
        private static float staffGround(String id, float t) {
            return switch (id) {
                case "staff_a_1", "staff_combo_c", "staff_slam", "staff_combo_b_loop", "staff_combo_b_end" -> 1;
                case "staff_combo_b_start" -> 1 - VanillaSpearPose.ease(3.5f, 6.5f, t)
                        + VanillaSpearPose.ease(13.67f, 16.67f, t);
                case "staff_a_2" -> 1 - VanillaSpearPose.ease(0, 3, t) + VanillaSpearPose.ease(19, 22, t);
                case "staff_a_3" -> VanillaSpearPose.ease(11.33f, 14.33f, t);
                default -> 0;
            };
        }
        public boolean staff() { return tracks == STAFF; }
        public boolean spear() { return tracks == PolearmTracks.SPEAR; }
        @Override public boolean usesSpearRig() { return spear() && motion.plunge() == null; }
        public float weight() { return weight; }
        float authoredTicks() { return ticks; }
        Quaternionf fadeReference(String bone) {
            if (SpearRise.MOTION.equals(motion.id) && ticks >= RISE_RELEASE_START)
                return clip.joint(bone, RISE_RELEASE_END).rot();
            return clip.joint(bone, ticks > clip.length() - 3 ? clip.length() : 0).rot();
        }
        private static final float CAMERA_TAKEOVER_TICKS = 4;

        Joint projectedFirstPersonGrip() {
            if (old != null && ticks < CAMERA_TAKEOVER_TICKS
                    && motion.hasCamera(tracks) && !previous.hasCamera(tracks))
                return old.joint("weapon", oldTicks);
            return joint("weapon");
        }

        Joint firstPersonGrip() {
            if (!motion.hasCamera(tracks)) return previous.camera(tracks, oldTicks);
            Joint now = motion.camera(tracks, ticks);
            return old == null || mix >= 1 || !previous.hasCamera(tracks) ? now
                    : previous.camera(tracks, oldTicks).blend(now, mix);
        }
        private float cameraWeight(Clip clip, Motion motion, float time) {
            if (StaffDash.MOTION.equals(motion.id)) return 1;
            if (staff()) return 1 - VanillaSpearPose.ease(clip.link() + 2, clip.link() + 10, time);
            if (SpearRise.MOTION.equals(motion.id) || motion.wheelCamera() != null) return 1;
            if (clip.link() > 0) return 1 - VanillaSpearPose.ease(clip.link() + 4, clip.link() + 14, time);
            return tracks.hasCamera(motion.id) ? VanillaSpearPose.ease(0, CAMERA_TAKEOVER_TICKS, time) : 0;
        }
        float firstPersonWeight() {
            float now = cameraWeight(clip, motion, ticks);
            float before = old == null ? now : cameraWeight(old, previous, oldTicks);
            return weight * Mth.lerp(mix, before, now);
        }
        public boolean airborne() { return motion.plunge() != null && !motion.plunge().ends(motion.id); }
        boolean verticalPlunge() { return verticalWeapon; }
        public java.util.Set<String> bones(){return clip.data().keySet();}
        public String id(){return motion.id;}
    }
    public static Frame frame(LivingEntity entity,float partial,boolean ysm) {
        return frame(entity, partial, ysm ? View.YSM : View.VANILLA);
    }

    static Frame firstPersonFrame(LivingEntity entity, float partial) {
        return frame(entity, partial, View.FIRST_PERSON);
    }

    private static Frame frame(LivingEntity entity, float partial, View view) {
        if(!(entity instanceof Player player)) return null;
        var state=ACTIVE.get(player);
        if(state==null) return null;
        var stack=player.getMainHandItem();
        if(!player.isAlive()||!PolearmItems.hasMoveset(stack)||state.item!=null && !stack.is(state.item)
                || player.getInventory().selected!=state.slot) {
            ACTIVE.remove(player);return null;
        }
        long now=player.level().getGameTime();
        float age=(now-state.current.start)+partial;
        if(age<0) {
            if(state.previous==null) return null;
            state=new Playback(state.previous,null,0,state.item,state.slot,state.staffAir);
            age=(now-state.current.start)+partial;
        }
        int expires=state.current.displayDuration();
        if(age>=expires) {
            if(now>=state.current.start+expires && state==ACTIVE.get(player)) ACTIVE.remove(player);
            return null;
        }
        var tracks = state.current.tracks();
        if ((tracks == STAFF) != PolearmItems.isStaff(stack) || (tracks == PolearmTracks.SPEAR) != PolearmItems.isSpear(stack)
                || state.current.clip(view == View.YSM) == null) return null;
        float air = view == View.YSM && state.staffAir != null
                ? state.staffAir.sample(!player.onGround(), now + (double)partial) : 0;
        var frame = new Frame(state, Math.max(0,age), view, tracks, air);
        if (frame.weight == 0 && view != View.FIRST_PERSON &&
                (SpearRise.MOTION.equals(frame.id()) || view == View.VANILLA && SpearRise.LAND.equals(frame.id())))
            return null;
        return frame;
    }
}
