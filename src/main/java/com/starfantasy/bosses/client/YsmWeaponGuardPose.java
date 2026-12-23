package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.client.polearm.PolearmAnimation;
import com.starfantasy.bosses.client.polearm.PolearmGrip;
import com.starfantasy.bosses.client.polearm.SpearAttackEffects;
import com.starfantasy.bosses.combat.polearm.SpearRise;
import com.starfantasy.bosses.combat.polearm.SpearSweep;
import com.starfantasy.bosses.combat.polearm.SpearDash;
import com.starfantasy.bosses.item.PolearmItems;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class YsmWeaponGuardPose {
    private static final String PACKAGE = "com.elfmcys.yesstevemodel.";
    private static final Runnable NONE = () -> {};
    private static final Map<Object, Rig> RIGS = new WeakHashMap<>();
    private static Access api;
    private static boolean warned;
    private YsmWeaponGuardPose() {}

    private static DashContext dashContext;
    private static boolean dashUnavailable;

    public static void alignDash(Object context) {
        if (dashUnavailable || !PolearmAnimation.hasMotions()) return;
        try {
            if (dashContext == null) dashContext = new DashContext(context.getClass());
            Object model = dashContext.model.invoke(context);
            if (!(dashContext.entity.invoke(model) instanceof Player player)) return;
            Float yaw = PolearmAnimation.dashYaw(player);
            if (yaw == null) return;
            Object state = dashContext.state.invoke(context);
            dashContext.body.setFloat(state, yaw);
            for (Field field : dashContext.look) field.setFloat(state, 0);
        } catch (ReflectiveOperationException | RuntimeException error) {
            dashUnavailable = true;
            LogUtils.getLogger().warn("Cannot align spear dash in YSM", error);
        }
    }

    private static final class DashContext {
        final Method model, entity, state;
        final Field body;
        final Field[] look;

        DashContext(Class<?> context) throws ReflectiveOperationException {
            model = context.getMethod("o0OOooo0o0OO00OoOOOo0o0O");
            entity = model.getReturnType().getMethod("OO00OOOOo0Ooo0oo0o0Oo0OO");
            state = context.getMethod("O0OooOo0oOOoOoOoOooO000o");
            var type = state.getReturnType();
            body = type.getField("oooooooOOoOOoO00OooOo00O");
            look = new Field[]{type.getField("oOOOo0OOO0ooooo0O00OO0o0"), type.getField("O00OOOooOoooOoo0o0o0oO0O"),
                    type.getField("Ooooo0oooO0oooOOOoO0000O"), type.getField("OOOOo0O0oO0OOo0O0O0Oo0O0")};
        }
    }

    private record Arm(Object shoulder, Object elbow, List<?> handChain,
                       List<?> parentChain, List<?> locatorChain) {
        Object locator() { return locatorChain.get(locatorChain.size() - 1); }
    }
    private record Rig(Arm right, Arm left, boolean longForearm) {}
    private record Saved(Object bone, Vector3f rotation, Vector3f position, Float scaleZ) {
        Saved(Object bone, Vector3f rotation, Vector3f position) { this(bone, rotation, position, null); }
    }

    public static Runnable apply(Object model, float partial) {
        var saved = new ArrayList<Saved>(6);
        try {
            if (api == null) api = new Access();
            if (!(api.entity.invoke(model) instanceof Player player)) return NONE;
            float cast = StaffCastVisual.armWeight(player, partial);
            var polearm = PolearmAnimation.frame(player, partial, true);
            boolean spear = PolearmItems.isSpear(player.getMainHandItem());
            if (!spear) AIR.remove(player);
            var staffAir = PolearmAnimation.ysmStaffAir(player, partial);
            var idle = polearm == null || polearm.weight < 1 ? PolearmAnimation.ysmStaffIdle(player, partial) : null;
            var slam = StarsteelSlamPose.sample(player, partial);
            boolean pose = spear || staffAir != null || idle != null || cast > 0 || polearm != null || slam != null;
            if (!pose && !WeaponGuardAnimation.hasActiveMotion()) return NONE;
            var p = WeaponGuardAnimation.sample(player, partial);
            if (!pose && p == null) return NONE;
            Object baked = api.baked.invoke(model);
            if (baked == null) return NONE;
            boolean attackingOrIdle = cast <= 0 && p == null && slam == null;
            boolean fadingStaff = p != null && p.weapon() == GuardTracks.Weapon.STAFF && p.weight() < 1;
            if ((attackingOrIdle || fadingStaff) && idle != null) applyBones(baked, player, idle, saved);
            if (staffAir != null) applyBones(baked, player, staffAir, saved);
            if (attackingOrIdle) {
                if (polearm != null) {
                    if (SpearRise.MOTION.equals(polearm.id()) || SpearDash.AIR.equals(polearm.id()) || SpearSweep.activeTicks(polearm.id()) > 0)
                        airPose(model, baked, player, partial, saved);
                    else AIR.remove(player);
                    applyBones(baked, player, polearm, saved);
                    SpearAttackEffects.markYsmPose(player);
                } else if (spear && !player.isUsingItem() && player.isAlive() && !player.isSpectator()) {
                    airPose(model, baked, player, partial, saved);
                } else AIR.remove(player);
                return saved.isEmpty() ? NONE : () -> restore(saved);
            }
            AIR.remove(player);
            Rig rig = RIGS.get(baked);
            if (rig == null) {
                List<?> right = (List<?>)api.right.invoke(baked), left = (List<?>)api.left.invoke(baked);
                int shared = 0;
                while (shared < Math.min(right.size(), left.size()) && right.get(shared) == left.get(shared)) shared++;
                Arm main = arm(right.subList(shared, right.size()), "Right");
                rig = new Rig(main, arm(left.subList(shared, left.size()), "Left"), longForearm(main));
                RIGS.put(baked, rig);
            }
            Arm main = rig.right, support = rig.left;
            if (cast > 0) {
                boolean right = player.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND;
                Arm arm = right ? main : support;
                rotate(saved, arm.shoulder, cast, 125, right ? -31 : 31, right ? 18 : -18);
                rotate(saved, arm.elbow, cast, 0, 0, 0);
                placeCastingGrip(saved, arm, player, right, cast);
                return () -> restore(saved);
            }
            if (main.shoulder == null) return NONE;
            if (slam != null) {
                float weight = slam.weight();
                float bend = Mth.lerp(slam.strike(), 24 + 13 * slam.raised(), 9);
                rotate(saved, main.shoulder, weight, slam.mainPitch() - bend, -16, 6);
                rotate(saved, main.elbow, weight, bend, 0, 0);
                orientSlamGrip(saved, main, player, weight, slam);
                return () -> restore(saved);
            }
            applyBones(baked, player, p.ysm(rig.longForearm), saved);
            return () -> restore(saved);
        } catch (ReflectiveOperationException | RuntimeException e) {
            restore(saved);
            warn(e);
            return NONE;
        }
    }

    private static final Map<Object, Map<String,Object>> SKELETONS = new WeakHashMap<>();

    private static final Map<Player, AirBlend> AIR = new WeakHashMap<>();
    private static AirAccess airAccess;

    private record AirBlend(String target, float start, float jumpFrom, float flyFrom) {
        float weight(String pose, float now) {
            float from = pose.equals("spear_fly") ? flyFrom : jumpFrom;
            return Mth.lerp(Mth.clamp((now - start) / 2, 0, 1), from, pose.equals(target) ? 1 : 0);
        }
    }

    private static void airPose(Object model, Object baked, Player player, float partial, List<Saved> saved)
            throws ReflectiveOperationException {
        String target = null;
        if (PolearmAnimation.ysmAirborne(player)) {
            if (airAccess == null) airAccess = new AirAccess();
            target = airAccess.select(model, player);
        }
        float now = player.tickCount + partial;
        AirBlend blend = AIR.get(player);
        if (blend == null) {
            if (target == null) return;
            blend = new AirBlend(target, now, 0, 0);
            AIR.put(player, blend);
        } else if (!java.util.Objects.equals(target, blend.target)) {
            blend = new AirBlend(target, now, blend.weight("spear_jump", now), blend.weight("spear_fly", now));
            AIR.put(player, blend);
        }
        float fly = blend.weight("spear_fly", now), jump = blend.weight("spear_jump", now);
        if (fly > 0) applyBones(baked, player, PolearmAnimation.ysmAirPose("spear_fly", now, fly), saved);
        if (jump > 0) applyBones(baked, player, PolearmAnimation.ysmAirPose("spear_jump", now, jump), saved);
        if (target == null && fly == 0 && jump == 0) AIR.remove(player);
    }

    private static void applyBones(Object baked, Player player,
            PolearmAnimation.SkeletonPose frame, List<Saved> saved)
            throws ReflectiveOperationException {
        Map<String,Object> bones = SKELETONS.get(baked);
        if (bones == null) {
            bones = new java.util.LinkedHashMap<>();
            var all = (Map<?,?>)api.bones.invoke(baked);
            for (Object bone : all.values())
                bones.put((String)api.name.invoke(bone), bone);
            SKELETONS.put(baked,bones);
        }
        float walking = frame.baseLegWeight(player, player.walkAnimation.speed(Minecraft.getInstance().getFrameTime()));
        boolean staffLegs = walking > 0 && frame instanceof PolearmAnimation.Frame attack && attack.staff();
        GuardTracks.Frame guardFrame = frame instanceof GuardTracks.Frame g ? g : null;
        boolean guard = guardFrame != null;
        boolean polearmGuard = guard && guardFrame.hasTurnedStance();
        boolean staffGuard = guard && guardFrame.staffGuard();
        float torsoWalk = staffGuard ? 0 : guard ? 1 - guardFrame.bodyStance() : walking;
        Object head = guard ? bones.get("Head") : null;
        List<?> path = head == null ? List.of() : (List<?>)api.head.invoke(baked);
        boolean solveHead = !path.isEmpty() && path.get(path.size() - 1) == head;
        Quaternionf priorHead = solveHead && frame.weight() < 1 ? chainRotation(path, path.size()) : null;
        Quaternionf skirtCorrection = null;
        if (guard && walking > 0 && bones.containsKey("clothe") && bones.containsKey("UpBody")
                && frame.bones().contains("clothe")) {
            var old = angles(bones.get("UpBody"));
            var torso = new Quaternionf().rotationZYX(old.z, old.y, old.x);
            skirtCorrection = guardTorso(frame.joint("UpBody").rot(), torso, torsoWalk).conjugate();
            if (polearmGuard) skirtCorrection.mul(frame.joint("DownBody").rot());
            skirtCorrection.mul(torso);
        }
        for (String name : frame.bones()) {
            Object bone = bones.get(name);
            if (bone == null) continue;
            boolean leg = name.endsWith("Leg") || name.endsWith("Foot");
            boolean lowerBody = leg || name.equals("DownBody");
            float weight = frame.weight();
            boolean staffPelvis = staffLegs && name.equals("DownBody") && bones.containsKey("AllBody");
            if (lowerBody && !polearmGuard && !staffPelvis) weight *= 1 - walking;
            if (guard && (name.endsWith("Skirt") || name.endsWith("Clothe"))) weight *= 1 - walking;
            if (guard && (name.equals("AllBody") || name.startsWith("Tail"))) weight *= 1 - torsoWalk;
            if (weight <= 0) continue;
            var old = angles(bone);
            var joint = polearmGuard && leg ? guardFrame.movingLeg(name, old.x) : frame.joint(name);
            Vector3f position = new Vector3f(joint.pos());
            Quaternionf rot = new Quaternionf(joint.rot());
            if ("RightHandLocator".equals(name)) {
                var correct = PolearmGrip.displayCorrection(player,false,true);
                if (correct != null) {
                    if (guard && frame.usesSpearRig()) correct.m32(correct.m32() * joint.scaleZ());
                    position.add(correct.getTranslation(new Vector3f()).mul(16).rotate(rot));
                    rot.mul(correct.getNormalizedRotation(new Quaternionf()));
                }
            }
            position.x = -position.x;
            if (!guard && name.equals("AllBody")) {
                position.y *= 1 - walking;
                if (frame.usesSpearRig() && bones.get("LeftLeg") != null) {
                    float hip = (float)api.pivotY.invoke(bones.get("LeftLeg"));
                    float pelvis = (float)api.pivotY.invoke(bone);
                    float tilt = 2 * (rot.x * rot.x + rot.z * rot.z);
                    position.y -= (hip - 12.079f) * joint.stanceDrop() + (pelvis - hip + .079f) * tilt;
                }
            }
            var previous = position(bone);
            if (staffGuard && name.equals("AllBody")) position.lerp(previous, walking);
            if (staffLegs && name.equals("Root")) position.y = Mth.lerp(walking, position.y, previous.y);
            if (polearmGuard && leg) position.lerp(previous, walking);
            boolean spearGrip = frame.usesSpearRig() && name.equals("RightHandLocator");
            Float previousScale = spearGrip ? (Float)api.sz.invoke(bone) : null;
            saved.add(new Saved(bone, old, previous, previousScale));
            if (spearGrip) api.setSz.invoke(bone, Mth.lerp(weight, previousScale, joint.scaleZ()));
            var rotation = new Quaternionf().rotationZYX(old.z, old.y, old.x);
            if (staffPelvis) {
                var nativePelvis = new Quaternionf(frame.joint("AllBody").rot()).conjugate().mul(rotation);
                rot.slerp(nativePelvis, walking);
                position.lerp(previous, walking);
            }
            if (guard && name.equals("UpBody")) rot = guardTorso(rot, rotation, torsoWalk);
            if (skirtCorrection != null && name.equals("clothe")) {
                rot.slerp(skirtCorrection.mul(rotation), walking);
                position.lerp(previous, walking);
            }
            setPosition(bone, new Vector3f(previous).lerp(position, weight));
            if (solveHead && bone == head) continue;
            rotation.slerp(rot, weight);
            set(bone, boneAngles(rotation));
        }
        if (solveHead) {
            var parent = chainRotation(path, path.size() - 1);
            var local = guardHead((GuardTracks.Frame)frame, parent, priorHead);
            set(head, boneAngles(local));
        }
    }

    private static Quaternionf chainRotation(List<?> path, int count) throws ReflectiveOperationException {
        var result = new Quaternionf();
        for (int i = 0; i < count; i++) {
            var r = angles(path.get(i));
            result.rotateZYX(r.z, r.y, r.x);
        }
        return result.normalize();
    }

    static Quaternionf guardHead(GuardTracks.Frame frame, Quaternionf parent, Quaternionf prior) {
        var target = new Quaternionf(frame.joint("AllBody").rot())
                .mul(frame.joint("UpBody").rot()).mul(frame.joint("Head").rot()).normalize();
        if (prior != null) target = new Quaternionf(prior).slerp(target, frame.weight());
        return new Quaternionf(parent).conjugate().mul(target).normalize();
    }

    static Quaternionf guardTorso(Quaternionf target, Quaternionf base, float walking) {
        return new Quaternionf(target).slerp(base, .12f * walking);
    }

    private static boolean longForearm(Arm arm) throws ReflectiveOperationException {
        if (arm.shoulder == null || arm.elbow == null || arm.handChain.isEmpty()) return false;
        float shoulder = (float)api.pivotY.invoke(arm.shoulder);
        float elbow = (float)api.pivotY.invoke(arm.elbow);
        float hand = (float)api.pivotY.invoke(arm.handChain.get(arm.handChain.size() - 1));
        return Math.abs(elbow - hand) > 1.12f * Math.abs(shoulder - elbow);
    }

    private static Arm arm(List<?> chain, String side) throws ReflectiveOperationException {
        Object shoulder = null, elbow = null;
        List<?> handChain = List.of(), parent = List.of(), locator = List.of();
        for (int i = 0; i < chain.size(); i++) {
            Object bone = chain.get(i);
            String name = (String)api.name.invoke(bone);
            if (name.equals(side + "Arm")) shoulder = bone;
            if (name.equals(side + "ForeArm")) elbow = bone;
            if (name.equals(side + "Hand")) handChain = chain.subList(0, i + 1);
            if (i > 0 && name.equals(side + "HandLocator")) {
                parent = chain.subList(0, i);
                locator = chain.subList(0, i + 1);
            }
        }
        return new Arm(shoulder, elbow, handChain, parent, locator);
    }

    private static Matrix4f evaluated(List<?> chain) throws ReflectiveOperationException {
        var poses = new PoseStack();
        api.chain.invoke(null, poses, chain);
        return poses.last().pose();
    }

    private static Vector3f socket(Arm arm, Matrix4f parent) throws ReflectiveOperationException {
        Vector3f offset = position(arm.locator()).mul(-1f/16, 1f/16, 1f/16);
        parent.transformDirection(offset);
        return evaluated(arm.locatorChain).getTranslation(new Vector3f()).sub(offset);
    }

    private static void placeCastingGrip(List<Saved> saved, Arm arm, Player player, boolean right, float weight)
            throws ReflectiveOperationException {
        if (arm.locatorChain.isEmpty()) return;
        Vector3f palm = socket(arm, evaluated(arm.parentChain));
        if (!arm.handChain.isEmpty()) rotate(saved, arm.handChain.get(arm.handChain.size() - 1), weight, 0, 0, 0);
        var held = player.getUseItem();
        var model = Minecraft.getInstance().getItemRenderer().getModel(held, player.level(), player, player.getId());
        var itemPose = new PoseStack();
        itemPose.translate(0, -.0625, -.1);
        itemPose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        model.applyTransform(right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                itemPose, !right);
        Vector3f itemGrip = itemPose.last().pose().transformPosition(new Vector3f(0, .01f, 0));
        evaluated(arm.locatorChain).transformPosition(itemGrip);
        Matrix3f axes = new Matrix3f(evaluated(arm.parentChain));
        if (Math.abs(axes.determinant()) < 1e-8f) return;
        Vector3f correction = axes.invert().transform(palm.sub(itemGrip)).mul(-16 * weight, 16 * weight, 16 * weight);
        if (!correction.isFinite()) return;
        Object locator = arm.locator();
        Vector3f original = position(locator);
        saved.add(new Saved(locator, angles(locator), original));
        setPosition(locator, new Vector3f(original).add(correction));
    }

    private static void orientSlamGrip(List<Saved> saved, Arm main, Player player, float weight, StarsteelSlamPose slam)
            throws ReflectiveOperationException {
        if (main.locatorChain.isEmpty()) return;
        Object locator = main.locator();
        Vector3f grip = socket(main, evaluated(main.parentChain));
        Vector3f aim = slam.bladeDirection();
        Vector3f face = new Vector3f(-1, 0, 0).fma(aim.x, aim);
        if (face.lengthSquared() < 1e-8f) return;

        turnWrist(saved, main, grip, aim, face, weight);
        Vector3f scale = size(locator);
        if (Math.min(Math.abs(scale.x), Math.min(Math.abs(scale.y), Math.abs(scale.z))) < 1e-6f) return;
        Matrix3f axes = new Matrix3f(evaluated(main.parentChain));
        if (Math.abs(axes.determinant()) < 1e-8f) return;
        Matrix4f heldLocator = evaluated(main.locatorChain);
        if (Math.abs(heldLocator.determinant()) < 1e-8f) return;
        Vector3f localGrip = heldLocator.invert().transformPosition(new Vector3f(grip));

        var held = player.getMainHandItem();
        var model = Minecraft.getInstance().getItemRenderer().getModel(held, player.level(), player, player.getId());
        var display = new PoseStack();
        display.translate(0, -.0625, -.1);
        display.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        var handModel = model.applyTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, display, false);
        var modelAxes = PolearmGrip.axes(held, handModel.isCustomRenderer());
        Matrix4f item = display.last().pose();
        Matrix3f itemAxes = new Matrix3f(item);
        if (Math.abs(itemAxes.determinant()) < 1e-8f) return;
        Vector3f blade = modelAxes.blade();
        Vector3f normal = modelAxes.face();
        itemAxes.transform(blade).mul(scale);
        itemAxes.invert().transpose().transform(normal).div(scale);
        if (modelAxes != PolearmGrip.Axes.HANDHELD) {
            localGrip.lerp(item.transformPosition(modelAxes.grip()), weight);
        }

        Matrix3f inverse = new Matrix3f(axes).invert();
        Vector3f oldPosition = position(locator);
        aimBone(saved, locator, inverse.transform(aim), axes.transpose().transform(face), blade, normal, weight, oldPosition);

        Vector3f posedGrip = evaluated(main.locatorChain).transformPosition(localGrip);
        Vector3f correction = inverse.transform(grip.sub(posedGrip)).mul(-16, 16, 16);
        if (correction.isFinite()) setPosition(locator, new Vector3f(oldPosition).add(correction));
    }

    private static void turnWrist(List<Saved> saved, Arm arm, Vector3f grip, Vector3f aim, Vector3f face, float weight)
            throws ReflectiveOperationException {
        int wristIndex = arm.handChain.size() - 1;
        if (wristIndex < 1) return;
        Object wrist = arm.handChain.get(wristIndex);
        Matrix3f parent = new Matrix3f(evaluated(arm.handChain.subList(0, wristIndex)));
        Vector3f scale = size(wrist);
        if (Math.abs(parent.determinant()) < 1e-8f || Math.abs(scale.x * scale.y * scale.z) < 1e-8f) return;
        Matrix3f inverse = new Matrix3f(parent).invert();
        float tilt = 10 * Mth.DEG_TO_RAD;
        Vector3f blade = new Vector3f(0, -Mth.sin(tilt), -Mth.cos(tilt)).mul(scale);
        Vector3f normal = new Vector3f(-1, 0, 0).div(scale);
        Vector3f oldPosition = position(wrist);
        aimBone(saved, wrist, inverse.transform(new Vector3f(aim)), parent.transpose().transform(new Vector3f(face)),
                blade, normal, weight, oldPosition);

        Vector3f shifted = socket(arm, evaluated(arm.parentChain));
        Vector3f correction = inverse.transform(new Vector3f(grip).sub(shifted)).mul(-16, 16, 16);
        if (correction.isFinite()) setPosition(wrist, new Vector3f(oldPosition).add(correction));
    }

    private static void aimBone(List<Saved> saved, Object bone, Vector3f aim, Vector3f face,
                                Vector3f blade, Vector3f normal, float weight, Vector3f position)
            throws ReflectiveOperationException {
        Quaternionf target = basis(aim, face).mul(basis(blade, normal).transpose()).getNormalizedRotation(new Quaternionf());
        Vector3f old = angles(bone);
        saved.add(new Saved(bone, old, position));
        var blended = new Quaternionf().rotationZYX(old.z, old.y, old.x).slerp(target, weight);
        set(bone, boneAngles(blended));
    }

    static Vector3f boneAngles(Quaternionf rotation) {
        var m = new Matrix3f().rotation(rotation);
        double cosY = Math.hypot(m.m00, m.m01);
        float y = (float)Math.atan2(-m.m02, cosY);
        if (cosY < 1e-6) return new Vector3f(0, y, (float)Math.atan2(-m.m10, m.m11));
        return new Vector3f((float)Math.atan2(m.m12, m.m22), y, (float)Math.atan2(m.m01, m.m00));
    }

    private static Vector3f angles(Object bone) throws ReflectiveOperationException {
        return new Vector3f((float)api.x.invoke(bone), (float)api.y.invoke(bone), (float)api.z.invoke(bone));
    }

    private static Matrix3f basis(Vector3f axis, Vector3f normal) {
        axis.normalize();
        normal.normalize();
        return new Matrix3f().setColumn(0, axis).setColumn(1, new Vector3f(normal).cross(axis).normalize()).setColumn(2, normal);
    }

    private static Vector3f size(Object bone) throws ReflectiveOperationException {
        return new Vector3f((float)api.sx.invoke(bone), (float)api.sy.invoke(bone), (float)api.sz.invoke(bone));
    }
    private static void set(Object bone, Vector3f r) throws ReflectiveOperationException {
        api.setX.invoke(bone, r.x); api.setY.invoke(bone, r.y); api.setZ.invoke(bone, r.z);
    }

    private static Vector3f position(Object bone) throws ReflectiveOperationException {
        return new Vector3f((float)api.px.invoke(bone), (float)api.py.invoke(bone), (float)api.pz.invoke(bone));
    }

    private static void setPosition(Object bone, Vector3f p) throws ReflectiveOperationException {
        api.setPx.invoke(bone, p.x); api.setPy.invoke(bone, p.y); api.setPz.invoke(bone, p.z);
    }

    private static void rotate(List<Saved> saved, Object bone, float weight, float x, float y, float z) throws ReflectiveOperationException {
        if (bone == null || weight <= 0) return;
        var old = angles(bone);
        saved.add(new Saved(bone, old, null));
        api.setX.invoke(bone, blend(old.x, x, weight));
        api.setY.invoke(bone, blend(old.y, y, weight));
        api.setZ.invoke(bone, blend(old.z, z, weight));
    }

    private static float blend(float radians, float degrees, float weight) {
        return Mth.DEG_TO_RAD * Mth.rotLerp(weight, radians*Mth.RAD_TO_DEG, degrees);
    }

    private static void restore(List<Saved> saved) {
        try {
            for (int i = saved.size() - 1; i >= 0; i--) {
                Saved s = saved.get(i);
                set(s.bone, s.rotation);
                if (s.position != null) setPosition(s.bone, s.position);
                if (s.scaleZ != null) api.setSz.invoke(s.bone, s.scaleZ);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { warn(e); }
    }

    private static void warn(Exception e) {
        if (!warned) LogUtils.getLogger().warn("Could not pose the YSM weapon guard", e);
        warned = true;
    }

    private static final class AirAccess {
        final Class<?> mainWrapper, codedController, playerModel;
        final Method controllers, controller, currentClip, playerData, flying;
        final Field activeController, track, clipName, requested;
        AirAccess() throws ReflectiveOperationException {
            Class<?> model = Class.forName(PACKAGE+"o0O0oOooOo0OoOo0oOo00O00");
            controllers = model.getMethod("ooOoooooO0OoOOOO0oO0OooO");
            controller = controllers.getReturnType().getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", String.class);
            mainWrapper = Class.forName(PACKAGE + "oO00oooOoOo0O0oOo000o0Oo");
            activeController = mainWrapper.getDeclaredField("Ooooo0oooO0oooOOOoO0000O");
            activeController.setAccessible(true);
            codedController = Class.forName(PACKAGE + "oo000oooo0OOoo00O0o0OOOO");
            track = codedController.getDeclaredField("O00OOOooOoooOoo0o0o0oO0O");
            track.setAccessible(true);
            currentClip = track.getType().getMethod("O00OOOooOoooOoo0o0o0oO0O");
            requested = track.getType().getDeclaredField("O0OooOo0oOOoOoOoOooO000o");
            requested.setAccessible(true);
            clipName = currentClip.getReturnType().getField("Oo0Oo0o00O00Oo0OOoOOoooo");
            playerModel = Class.forName(PACKAGE + "o0OOO0o0o0OOo000oO00o00O");
            playerData = playerModel.getMethod("Oo0Oo0o00O00Oo0OOoOOoooo");
            flying = playerData.getReturnType().getMethod("o0OOooo0o0OO00OoOOOo0o0O");
        }
        String select(Object model, Player player) throws ReflectiveOperationException {
            Object main = controller.invoke(controllers.invoke(model), "player.main");
            if (mainWrapper.isInstance(main)) main = activeController.get(main);
            if (codedController.isInstance(main)) {
                Object state = track.get(main);
                Object clip = currentClip.invoke(state);
                String name;
                if (clip != null) name = (String)clipName.get(clip);
                else if (requested.get(state) instanceof com.mojang.datafixers.util.Pair<?, ?> pair
                        && pair.getSecond() instanceof String id && id.startsWith("slashblade:")) name = id;
                else return null;
                if ("jump".equals(name) || name.endsWith(":jump")) return "spear_jump";
                if ("fly".equals(name) || name.endsWith(":fly")) return "spear_fly";
                return null;
            }
            boolean inFlight = playerModel.isInstance(model)
                    ? (boolean)flying.invoke(playerData.invoke(model)) : player.getAbilities().flying;
            return inFlight ? "spear_fly" : "spear_jump";
        }
    }

    private static final class Access {
        final Method bones, entity, baked, right, left, head, name, x, y, z, setX, setY, setZ;
        final Method chain, sx, sy, sz, setSz, px, py, pz, setPx, setPy, setPz, pivotY;
        Access() throws ReflectiveOperationException {
            Class<?> model = Class.forName(PACKAGE+"o0O0oOooOo0OoOo0oOo00O00");
            entity = model.getMethod("OO00OOOOo0Ooo0oo0o0Oo0OO");
            baked = model.getMethod("OOOoOO000000o0o0oOooo0o0");
            bones = baked.getReturnType().getMethod("O00OOOooOoooOoo0o0o0oO0O");
            head = baked.getReturnType().getMethod("oOOOooO00oo0oOooooOO0Oo0");
            right = baked.getReturnType().getMethod("oo0OoO00oOoo000O0000o0oo");
            left = baked.getReturnType().getMethod("OOOOo0O0oO0OOo0O0O0Oo0O0");
            Class<?> bone = Class.forName(PACKAGE+"Oo0o00oOOo0OO000000O0oO0");
            name = bone.getMethod("oOOo0Ooo0oOoo0O0OOOOo0oo");
            pivotY = bone.getMethod("O0OooOo0oOOoOoOoOooO000o");
            x = bone.getMethod("Oo0Oo0o00O00Oo0OOoOOoooo");
            y = bone.getMethod("o0OOooo0o0OO00OoOOOo0o0O");
            z = bone.getMethod("O00OOOooOoooOoo0o0o0oO0O");
            setX = bone.getMethod(x.getName(), float.class);
            setY = bone.getMethod(y.getName(), float.class);
            setZ = bone.getMethod(z.getName(), float.class);
            sx = bone.getMethod("oo0OoO00oOoo000O0000o0oo");
            sy = bone.getMethod("oooooooOOoOOoO00OooOo00O");
            sz = bone.getMethod("Oo00o0OooOOo0ooOoo0oO0o0");
            setSz = bone.getMethod(sz.getName(), float.class);
            px = bone.getMethod("oOOOo0OOO0ooooo0O00OO0o0");
            py = bone.getMethod("OOOOo0O0oO0OOo0O0O0Oo0O0");
            pz = bone.getMethod("Ooooo0oooO0oooOOOoO0000O");
            setPx = bone.getMethod(px.getName(), float.class);
            setPy = bone.getMethod(py.getName(), float.class);
            setPz = bone.getMethod(pz.getName(), float.class);
            chain = Class.forName(PACKAGE + "o000OO00oooOo00000ooo0Oo")
                    .getMethod("Oo0Oo0o00O00Oo0OOoOOoooo", PoseStack.class, List.class);
        }
    }
}
