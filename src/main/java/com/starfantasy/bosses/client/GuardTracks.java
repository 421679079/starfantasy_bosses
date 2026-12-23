package com.starfantasy.bosses.client;

import com.google.gson.Gson;
import com.starfantasy.bosses.client.polearm.PolearmAnimation;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.item.StarsteelHalberdItem;
import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Joint;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GuardTracks {
    private GuardTracks() {}
    private static final float FRAMES_PER_TICK = 3, RAISE = 10, IMPACT = 18, LOWER = 14;
    private static final float STAFF_RAISE = 5.4f, STAFF_SETTLE = 2, STAFF_RETURN = 12;

    private record Bone(float[][] pos, float[][] rot) {}
    private record Curve(Map<String, Bone> bones, float[] pivot, float[][] slide, float scale) {}
    private record Tracks(Curve sword, Curve polearm) {}

    private record StaffRigs(StaffGuardTrack player, StaffGuardTrack ysm, StaffGuardTrack fox) {
        static final StaffRigs RIGS = read("staff", StaffRigs.class);
    }

    enum Weapon {
        SWORD(0, 0, 1), SPEAR(49.075f, 35.865f, .76f), HALBERD(49.075f, 35.865f, .73f),
        STARSTEEL(57.665f, 45.5f, .73f), STAFF(33.04f, 32.37f, .73f);

        final float tip, tail, display;
        Weapon(float tip, float tail, float display) {
            this.tip = tip;
            this.tail = tail;
            this.display = display;
        }

        static Weapon of(ItemStack stack) {
            if (!PolearmItems.hasMoveset(stack)) return SWORD;
            if (PolearmItems.isSpear(stack)) return SPEAR;
            if (PolearmItems.isStaff(stack)) return STAFF;
            if (stack.getItem() instanceof StarsteelHalberdItem) return STARSTEEL;
            return HALBERD;
        }
    }

    private static float component(float[][] points, int axis, float t) {
        float a = points[0][axis];
        if (points.length == 1 || t <= 0) return a;
        float b = points[points.length - 1][axis];
        if (t >= 1) return b;
        if (points.length == 2) return Mth.lerp(t, a, b);
        float u = 1 - t;
        return u*u*u*a + 3*u*t*(u*points[1][axis] + t*points[2][axis]) + t*t*t*b;
    }

    private static Vector3f sample(float[][] points, float t) {
        return new Vector3f(component(points, 0, t), component(points, 1, t), component(points, 2, t));
    }

    private static <T> T read(String rig, Class<T> type) {
        String path = "/assets/starfantasy_bosses/guard/" + rig + ".json";
        try (var in = new InputStreamReader(Objects.requireNonNull(GuardTracks.class.getResourceAsStream(path), path),
                StandardCharsets.UTF_8)) {
            return new Gson().fromJson(in, type);
        } catch (IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }

    private static final Tracks PLAYER = read("player", Tracks.class), DEFAULT = read("default", Tracks.class),
            FOX = read("wine_fox", Tracks.class);

    private static float smooth(float t) {
        t = Math.min(1, Math.max(0, t));
        return t*t*(3 - 2*t);
    }

    public record FirstPerson(float guard, float impact) {}

    static final class Clock {
        private static final float HAND_DURATION = 3.67f, HAND_SETTLE = 17f / 3;
        double handStart, staffStart;
        double start, end, hit = Double.NEGATIVE_INFINITY;
        void raise(double now, int age, Clock previous) {
            Pose pose = previous == null ? null : previous.sample(now, 0);
            float resume = pose == null ? 0 : pose.progress() * RAISE / FRAMES_PER_TICK;
            start = now - Math.max(age, resume);
            var staff = previous == null ? null : previous.staffPose(now, 0, 0);
            staffStart = now - Math.max(age, staff == null ? 0 : STAFF_RAISE * staff.progress());
            float hand = previous == null ? 0 : previous.handWeight(now, 0, HAND_DURATION, HAND_DURATION);
            handStart = now - Math.max(age, HAND_DURATION * hand);
        }

        private float handWeight(double now, float delay, float duration, float lower) {
            double release = Math.max(end, hit + HAND_SETTLE);
            double t = Math.min(now, release);
            float raised = smooth((float)((t - handStart - delay) / duration));
            if (Double.isFinite(hit)) raised = Math.max(raised, smooth((float)((t - hit) / (4d / 3))));
            return raised * (1 - smooth((float)((now - release) / lower)));
        }

        FirstPerson firstPerson(double now) {
            if (handWeight(now, 0, 4, 5) <= 0) return null;
            double f = (now - hit) * FRAMES_PER_TICK;
            float recoil = 0;
            if (f > 0 && f < 17) {
                if (f < 4) recoil = smooth((float)(f / 4));
                else if (f < 11) recoil = 1 - 1.14f * smooth((float)((f - 4) / 7));
                else recoil = -.14f * (1 - smooth((float)((f - 11) / 6)));
            }
            return new FirstPerson(handWeight(now, .5f, HAND_DURATION, HAND_DURATION), recoil);
        }

        double release() { return Math.max(end, hit + IMPACT / FRAMES_PER_TICK); }
        double finish() {
            return Math.max(release() + LOWER / FRAMES_PER_TICK, Math.max(end, hit + HAND_SETTLE) + 5);
        }

        double finish(Weapon weapon) {
            return weapon == Weapon.STAFF ? Math.max(finish(), end + STAFF_SETTLE + STAFF_RETURN) : finish();
        }

        private Pose staffPose(double now, float feet, float stance) {
            float raised = Mth.clamp((float)(Math.min(now, end) - staffStart) / STAFF_RAISE, 0, 1);
            float released = Math.max(0, (float)(now - end));
            if (raised < 1) {
                raised -= released / STAFF_RETURN;
                released = 0;
            }
            if (raised <= 0 || released >= STAFF_SETTLE + STAFF_RETURN) return null;
            return new Pose(raised * RAISE, 0, released, feet, Weapon.STAFF, stance);
        }

        Pose sample(double now, float feet) {
            return sample(now, feet, Weapon.SWORD);
        }

        Pose sample(double now, float feet, Weapon weapon) {
            return sample(now, feet, weapon, feet);
        }

        Pose sample(double now, float feet, Weapon weapon, float stance) {
            if (weapon == Weapon.STAFF) return staffPose(now, feet, stance);
            double release = release();
            float age = (float)(Math.min(now, release) - start) * FRAMES_PER_TICK;
            float impact = (float)(now - hit) * FRAMES_PER_TICK;
            if (impact >= IMPACT || impact < 0) impact = 0;
            float raised = Math.min(RAISE, Math.max(age, RAISE * smooth(impact / 4)));
            float lower = Math.max(0, (float)(now - release) * FRAMES_PER_TICK);
            if (raised <= 0 || lower >= LOWER) return null;
            if (raised < RAISE) {
                raised = Math.max(0, raised - lower * RAISE / LOWER);
                lower = 0;
            }
            if (raised <= 0) return null;
            return new Pose(raised, impact, lower, feet, weapon, stance);
        }
    }

    public record Pose(float raised, float impact, float lower, float feet, Weapon weapon, float stance) {
        Pose(float raised, float impact, float lower, float feet, Weapon weapon) {
            this(raised, impact, lower, feet, weapon, feet);
        }

        Pose(float raised, float impact, float lower, float feet) {
            this(raised, impact, lower, feet, Weapon.SWORD);
        }
        float progress() {
            if (weapon == Weapon.STAFF) return raised / RAISE - Math.max(0, lower - STAFF_SETTLE) / STAFF_RETURN;
            return raised / RAISE - lower / LOWER;
        }
        float weight() {
            if (weapon == Weapon.STAFF) return smooth(progress() * 5);
            return smooth(raised / 3) * smooth((LOWER - lower) / 4);
        }
        float sigil() {
            if (weapon != Weapon.STAFF) return 0;
            float age = raised * STAFF_RAISE / RAISE;
            return smooth((age - 1.15f) / (RAISE / FRAMES_PER_TICK - 1.15f)) * smooth(1 - lower / 3);
        }
        Frame player() { return new Frame(PLAYER, this); }
        Frame ysm(boolean fox) { return new Frame(fox ? FOX : DEFAULT, this); }
    }

    public static final class Frame implements PolearmAnimation.SkeletonPose {
        private final Curve data;
        private final StaffGuardTrack staff;
        private final Pose pose;
        private final float t;
        private final float recoil;

        private Frame(Tracks tracks, Pose pose) {
            this.pose = pose;
            if (pose.weapon == Weapon.STAFF) {
                var rigs = StaffRigs.RIGS;
                staff = tracks == PLAYER ? rigs.player : tracks == FOX ? rigs.fox : rigs.ysm;
                data = null;
            } else {
                staff = null;
                data = pose.weapon == Weapon.SWORD ? tracks.sword : tracks.polearm;
            }
            t = Mth.clamp(pose.progress(), 0, 1);
            float f = pose.impact;
            recoil = (f <= 4 ? smooth(f/4) : f <= 10 ? 1 - 1.14f*smooth((f-4)/6)
                    : -.14f*(1-smooth((f-10)/8))) * 5 * Mth.DEG_TO_RAD;
        }

        public float weight() { return pose.weight(); }
        public boolean spear() { return pose.weapon != Weapon.SWORD && staff == null; }
        public boolean hasTurnedStance() { return pose.weapon != Weapon.SWORD; }
        boolean staffGuard() { return staff != null; }
        public Set<String> bones() { return staff != null ? staff.bones().keySet() : data.bones.keySet(); }
        public float bodyStance() { return pose.stance; }
        public float legStance() { return pose.feet; }
        public float baseLegWeight(LivingEntity player, float walk) { return 1 - legStance(); }

        public Joint joint(String name) {
            return sampleJoint(name, 0, 0);
        }

        public Joint movingLeg(String name, float pitch) {
            return sampleJoint(name, pitch, 1 - legStance());
        }

        private Joint sampleJoint(String name, float pitch, float stride) {
            if (staff != null) return staff.joint(name, smooth(t), stride, pitch);
            Bone b = data.bones.get(name);
            Vector3f pos = sample(b.pos, t);
            Vector3f angles = sample(b.rot, t).mul(Mth.DEG_TO_RAD);
            if (stride > 0) angles.x = Mth.lerp(stride, angles.x, pitch);
            Quaternionf rot = new Quaternionf().rotationZYX(angles.z, angles.y, angles.x);
            boolean socket = name.equals("weapon") || name.equals("RightHandLocator");
            float scale = 1;
            if (socket && spear()) {
                Weapon item = pose.weapon;
                float unit = data.scale * 84.94f / (item.tip + item.tail);
                float offset = component(data.slide, 2, t) + item.tip*unit - 49.075f*data.scale;
                pos.add(new Vector3f(0, 0, offset).rotate(rot));
                scale = unit / item.display;
            }
            if (data.pivot != null && !socket && !name.equals("root")) {
                boolean hip = name.equals("body") || name.endsWith("_leg");
                Joint parent = joint(hip ? "root" : "body");
                pos.rotate(parent.rot()).add(parent.pos());
                if (hip) pos.add(data.pivot[0], data.pivot[1], data.pivot[2]);
                rot.premul(parent.rot());
            }
            if (recoil != 0 && (name.equals("body") || name.equals("UpBody"))) rot.rotateLocalX(recoil);
            return new Joint(pos, rot, scale, 0);
        }
    }
}
