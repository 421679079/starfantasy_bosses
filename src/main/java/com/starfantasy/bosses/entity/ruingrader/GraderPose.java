package com.starfantasy.bosses.entity.ruingrader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class GraderPose {
    private static final float RAD = (float)(Math.PI / 180);
    private static final double UNIT = RuinGraderEntity.SCALE / 16.0;
    private static final Vec3 ROOT = new Vec3(.11060,30.31506,.00001);
    private static final Vec3 HEAD = new Vec3(0,49.43171,.01781);
    private static final Vec3 LEFT = new Vec3(-27.18848,16.168,3.99508);
    private static final Vec3 RIGHT = new Vec3(27.18844,16.16791,3.98989);
    private static final Vec3 EYE = new Vec3(0,65.6,-18.445).subtract(HEAD).scale(UNIT);
    private static final Vec3 FRONT = new Vec3(0,0,-1);
    private static final Map<String, Clip> CLIPS = loadClips();

    private GraderPose() {}

    public static Vec3 world(Vec3 local, float yaw) {
        return new Vec3(-local.x, local.y, -local.z).yRot(-yaw * RAD);
    }
    static float yaw(Vec3 direction) {
        return (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }
    static Vec3 flat(Vec3 v) { return new Vec3(v.x, 0, v.z); }

    static Vec3 sole(boolean dash, int index) {
        if (dash) return index == 0 ? new Vec3(1.25118,0,-2.51160) : new Vec3(-1.31991,0,-2.63812);
        return index == 0 ? new Vec3(.65248,0,-1.82182) : new Vec3(1.12460,0,-1.35083);
    }

    public record Eye(Vec3 pivot, Vec3 origin, Vec3 direction) {
        public Eye tilt(float degrees) {
            float x = -degrees * RAD;
            return new Eye(pivot, pivot.add(origin.subtract(pivot).xRot(x)), direction.xRot(x));
        }
        public Eye place(Vec3 pos, float yaw) {
            return new Eye(pos.add(world(pivot,yaw)), pos.add(world(origin,yaw)), world(direction,yaw).normalize());
        }
        public Vec3 floor(double y) {
            double distance = (origin.y - y) / Math.max(.001, -direction.y);
            Vec3 p = origin.add(direction.scale(distance));
            return new Vec3(p.x, y, p.z);
        }
    }
    record Aim(float yaw, float tilt) {}

    static Aim aim(Eye eye, Vec3 delta) {
        double a = Math.atan2(-delta.x, delta.z), pitch = 0;
        Vec3 offset = eye.origin.subtract(eye.pivot);
        double z = offset.dot(eye.direction);
        for (int i=0; i<6; i++) {
            Vec3 d = new Vec3(-delta.x,delta.y,-delta.z).yRot((float)a).subtract(eye.pivot);
            double length = Math.sqrt(Math.max(0, d.lengthSqr() - offset.lengthSqr() + z*z)) - z;
            Vec3 line = offset.add(eye.direction.scale(Math.max(0,length)));
            pitch = Math.atan2(d.y,-d.z) - Math.atan2(line.y,-line.z);
            Vec3 dest = eye.pivot.add(line.xRot((float)-pitch));
            a = Math.atan2(-delta.x,delta.z) + Math.atan2(-dest.x,-dest.z);
        }
        return new Aim((float)Math.toDegrees(a), Mth.clamp((float)Math.toDegrees(pitch),-35,72));
    }

    public static Eye eye(GraderMove move, double t) {
        if (move.tracking()) {
            if (t < 59) return CLIPS.get("laser_start").eye(t);
            Clip loop = CLIPS.get("laser_loop");
            return loop.eye((t-59) % loop.length);
        }
        if (move==GraderMove.ENERGY) return CLIPS.get("combo_energyball").eye(t);
        return CLIPS.get(move == GraderMove.SWIPE ? "combo_swipe" : "combo_arm").eye(t);
    }
    public static Vec3 palm(GraderMove move, double t, boolean left) {
        String name = switch (move) {
            case ARM -> "combo_arm";
            case SWIPE -> "combo_swipe";
            case DESTROY_DASH -> t<84 ? "destroy_dash_start" : "destroy_dash_end";
            case DESTROY_ENHANCE -> "destroy_enhance_end";
            default -> throw new IllegalArgumentException(move.name());
        };
        Clip clip = CLIPS.get(name);
        double tick = move.clipTick(t);
        if (move==GraderMove.DESTROY_DASH && t>=84) tick-=144;
        if (move==GraderMove.DESTROY_ENHANCE) tick-=107;
        Point root = clip.root.sample(tick);
        Point p = (left ? clip.left : clip.right).sample(tick);
        Vec3 center = left ? new Vec3(-.122955,-.3345,.00046) : new Vec3(.122959,-.334492,.00095);
        return root.transform(p.transform(center));
    }
    static Vec3 strike(GraderMove move, int index, int tick) {
        if (move == GraderMove.STOMP || move == GraderMove.LEG) return sole(move == GraderMove.LEG,index);
        Vec3 right = palm(move,tick,false), left = palm(move,tick,true);
        return flat(move == GraderMove.SWIPE || index == 3 ? left.lerp(right,.5) : index == 1 ? left : right);
    }

    private record Point(Vec3 pos, Quaternionf rotation, Vec3 scale) {
        Vec3 rotate(Vec3 v) {
            Vector3f r = rotation.transform(v.toVector3f());
            return new Vec3(r);
        }
        Vec3 transform(Vec3 v) { return pos.add(rotate(v.multiply(scale))); }
    }

    private record Track(double[] times, Vec3[] values) {
        static Track read(JsonObject bone, String key) {
            boolean scale = key.equals("scale");
            if (bone == null || !bone.has(key))
                return new Track(new double[]{0},new Vec3[]{scale ? new Vec3(1,1,1) : Vec3.ZERO});
            JsonObject keys = bone.getAsJsonObject(key);
            double[] times = new double[keys.size()];
            Vec3[] values = new Vec3[keys.size()];
            int n=0;
            for (var entry : keys.entrySet()) {
                times[n] = 20 * Double.parseDouble(entry.getKey());
                var v = entry.getValue().getAsJsonArray();
                values[n++] = new Vec3((scale ? 1 : -1)*v.get(0).getAsDouble(), v.get(1).getAsDouble()
                        * ("rotation".equals(key) ? -1 : 1), v.get(2).getAsDouble());
            }
            return new Track(times,values);
        }
        Vec3 at(double t) {
            int last = times.length - 1;
            if (t <= times[0]) return values[0];
            if (t >= times[last]) return values[last];
            int k = java.util.Arrays.binarySearch(times,t);
            if (k>=0) return values[k];
            int next = -1-k;
            return values[next-1].lerp(values[next],(t-times[next-1])/(times[next]-times[next-1]));
        }
    }
    private record Bone(Vec3 offset, Track positions, Track rotations, Track scales) {
        Bone(Vec3 offset, JsonObject json) {
            this(offset,Track.read(json,"position"),Track.read(json,"rotation"),Track.read(json,"scale"));
        }
        Point sample(double t) {
            Vec3 r = rotations.at(t).scale(RAD);
            return new Point(offset.add(positions.at(t)).scale(UNIT),
                    new Quaternionf().rotationZYX((float)r.z,(float)r.y,(float)r.x),scales.at(t));
        }
    }
    private record Clip(double length, Bone root, Bone head, Bone left, Bone right, boolean freezeHead) {
        Eye eye(double t) {
            Point frame = root.sample(t), skull = head.sample(t);
            if (freezeHead) skull = new Point(skull.pos, head.sample(0).rotation, skull.scale);
            return new Eye(frame.pos,frame.transform(skull.transform(EYE)),frame.rotate(skull.rotate(FRONT)).normalize());
        }
    }

    private static Map<String, Clip> loadClips() {
        var result = new HashMap<String,Clip>();
        String path = "/assets/starfantasy_bosses/animations/entity/ruin_grader.animation.json";
        try (var in = GraderPose.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("Missing " + path);
            var animations = JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("animations");
            for (String name : new String[]{"laser_start","laser_loop","combo_swipe","combo_arm",
                    "combo_energyball","destroy_dash_start","destroy_dash_end","destroy_enhance_end"}) {
                var clip = animations.getAsJsonObject(name);
                var bones = clip.getAsJsonObject("bones");
                result.put(name,new Clip(clip.get("animation_length").getAsDouble()*20,
                        new Bone(ROOT,bones.getAsJsonObject("Bip001")),
                        new Bone(HEAD.subtract(ROOT),bones.getAsJsonObject("Bone_Spine_02")),
                        new Bone(LEFT.subtract(ROOT),bones.getAsJsonObject("Bone_HandL_09")),
                        new Bone(RIGHT.subtract(ROOT),bones.getAsJsonObject("Bone_HandR_09")),name.equals("laser_loop")));
            }
        } catch (IOException ex) { throw new IllegalStateException(ex); }
        return result;
    }
}
