package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.vfx.client.blade.SlashRibbonGeometry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HeroAttackCues {
    enum Kind { CUT, BEAM, RINGS, PLUNGE, SPIN }

    record Cue(float tick, float duration, Kind kind, Matrix4f basis, Arc arc, int line) {
        boolean active(float tickNow) {
            return tickNow >= tick && tickNow < tick + duration;
        }

        float progress(float age) {
            return kind == Kind.SPIN ? .72F : age / duration;
        }

        void place(PoseStack pose, float age) {
            Matrix4f matrix = pose.last().pose().mul(basis);
            if (kind == Kind.SPIN) matrix.rotateY(-age * 140 * Mth.DEG_TO_RAD);
            if (arc != null) matrix.scale(arc.radius / SlashRibbonGeometry.outerRadius(progress(age)));
        }
    }

    record Arc(float radius, float sweepTicks, float[] angles) implements SlashRibbonGeometry.ArcPath {
        private float angle(float time) {
            float u = Mth.clamp(time / sweepTicks, 0, 1) * (angles.length - 1);
            int i = Math.min((int) u, angles.length - 2);
            return Mth.lerp(u - i, angles[i], angles[i + 1]);
        }

        public float lead(float p) { return sweepTicks == 0 ? 0 : angle(p * 5) + 4; }
        public float tail(float p) { return sweepTicks == 0 ? 192 : angle(Math.max(0, p * 5 - 2.6F)) - 5; }
        public float shardAngle(int i, float birth, float age) { return lead(birth) - 8 - 3 * i + 4 * age; }
    }

    private static Cue cut(float start, float end, float radius,
                           float x, float y, float z, float fx, float fy, float fz,
                           float tx, float ty, float tz, float... angles) {
        Vector3f front = new Vector3f(fx, fy, fz).normalize();
        Vector3f normal = front.cross(new Vector3f(tx, ty, tz), new Vector3f()).normalize();
        Vector3f tangent = normal.cross(front, new Vector3f());
        Matrix4f basis = new Matrix4f().setColumn(0, new org.joml.Vector4f(tangent, 0))
                .setColumn(1, new org.joml.Vector4f(normal, 0))
                .setColumn(2, new org.joml.Vector4f(front, 0)).setTranslation(x, y, z);
        return new Cue(start, 5, Kind.CUT, basis, new Arc(radius, end - start, angles), -1);
    }

    private static Cue rings(int tick, float x, float y, float z) {
        return new Cue(tick, 10, Kind.RINGS, new Matrix4f().translation(x, y, z), null, -1);
    }

    private static Cue plunge(float tick, float end) {
        return new Cue(tick, end - tick, Kind.PLUNGE, null, null, -1);
    }

    private static Cue beam(float tick, float x, float y, float z, float dx, float dy, float dz,
                            float width, float length, int line) {
        Matrix4f basis = new Matrix4f().translation(x, y, z)
                .rotate(new Quaternionf().rotationTo(0, 0, 1, dx, dy, dz)).scale(width, width, length);
        return new Cue(tick, 4, Kind.BEAM, basis, null, line);
    }

    private static final Cue DOWN = plunge(12.9F, 15);
    private static final Cue SLAM = cut(28.87F, 30.18F, 4.58F, -.162F, 1.309F, -.539F,
            .040F, .477F, .878F, .342F, .819F, -.460F, 0, 11, 44, 78, 115, 151, 158);
    private static final Cue PUNCH = rings(11, .72F, 1.84F, -1.02F);
    private static final Cue UPPER = cut(22.15F, 24.86F, 3.93F, .839F, 3.251F, -.523F,
            .708F, .017F, .706F, .581F, -.583F, -.568F, 0, 37, 84, 133, 178, 219, 254);

    private static List<Cue> vortex() {
        List<Cue> result = new ArrayList<>();
        for (int tick = 10; tick < 30; tick += 4) {
            Matrix4f basis = new Matrix4f().translation(0, 4.18F, -.06F)
                    .rotateY((109 - (tick - 10) * 140) * Mth.DEG_TO_RAD);
            result.add(new Cue(tick, 4, Kind.SPIN, basis, new Arc(3.56F, 0, new float[0]), -1));
        }
        for (int i = 0; i < CorruptedHeroEntity.PHASE_RAGE_VORTEX_RECT_COUNT; i++) {
            result.add(beam(CorruptedHeroEntity.vortexLineHitTick(i) - .2F, 0, .48F, -8.7F,
                    0, 0, -1, 2.25F, 2.31F, i));
        }
        result.add(beam(CorruptedHeroEntity.PHASE_RAGE_VORTEX_CENTER_HIT_TICK - .35F,
                0, 2.9F, 0, 0, 1, 0, 2.4F, 1.36F, -1));
        return List.copyOf(result);
    }

    static final Map<String, List<Cue>> MOVES = Map.ofEntries(
            Map.entry("a1", List.of(cut(19.7F, 22.8F, 4.55F, .509F, 1.617F, -.496F,
                    -.729F, -.162F, .664F, -.662F, -.077F, -.746F, 0, 25, 51, 89, 146, 194, 244))),
            Map.entry("a2", List.of(cut(18.42F, 20.16F, 4.50F, .081F, .920F, -.628F,
                    .137F, .666F, .733F, .198F, .707F, -.679F, 0, 17, 38, 68, 102, 131, 145))),
            Map.entry("a3", List.of(cut(17.34F, 19.55F, 4.78F, .101F, 1.845F, -.419F,
                    .427F, .172F, .888F, .875F, .167F, -.454F, 0, 61, 121, 174, 216, 244, 260))),
            Map.entry("sk1", List.of(
                    beam(6.7F, -.165F, 1.294F, -1.866F, -.130F, -.040F, -.991F, 1.55F, 1, -1),
                    cut(19.25F, 21.05F, 4.84F, .150F, 1.640F, -.338F,
                            .669F, .157F, .727F, .707F, .168F, -.687F, 0, 49, 107, 155, 201, 241, 268),
                    cut(38.73F, 40.93F, 4.48F, .646F, 1.778F, -.176F,
                            -.844F, -.073F, .531F, -.521F, -.119F, -.845F, 0, 18, 56, 101, 153, 219, 270),
                    rings(52, .56F, 1.37F, -.95F),
                    cut(60.09F, 61.91F, 4.36F, .370F, 1.867F, -.049F,
                            -.770F, .311F, .557F, -.502F, .244F, -.830F, 0, 43, 98, 151, 194, 229, 256),
                    cut(81.1F, 83.06F, 4.57F, .024F, .858F, -.596F,
                            .178F, .523F, .834F, .176F, .816F, -.550F, 0, 11, 31, 58, 94, 131, 151))),
            Map.entry("sk2", List.of(cut(49.1F, 51.06F, 5.27F, -.094F, .623F, -.241F,
                    0, .502F, .865F, -.066F, .863F, -.500F, 0, 28, 62, 92, 121, 146, 161))),
            Map.entry("sk3", List.of(cut(34.2F, 36.95F, 3.85F, .847F, 3.319F, -.659F,
                    .824F, -.070F, .562F, .422F, -.586F, -.692F, 0, 33, 79, 130, 175, 217, 250))),
            Map.entry("sk4", List.of(PUNCH, UPPER)),
            Map.entry("sk4_kick", List.of(PUNCH, UPPER, rings(37, .70F, 1.50F, -1.81F))),
            Map.entry("lion_slash", List.of(DOWN, SLAM)),
            Map.entry("lion_slash_combo", List.of(DOWN, SLAM, cut(48.11F, 50.45F, 4.30F, .139F, 1.575F, -.133F,
                    -.748F, .399F, .530F, -.505F, .177F, -.845F, 0, 52, 108, 147, 179, 210, 231))),
            Map.entry("grab_finisher", List.of(
                    beam(31.3F, .146F, 3.025F, -1.632F, -.194F, .593F, -.782F, 1.55F, 1, -1),
                    cut(56.27F, 58.88F, 5.13F, 1.008F, 1.447F, -.661F,
                            .425F, .338F, .839F, -.058F, .936F, -.348F, 0, 53, 99, 146, 180, 182, 176))),
            Map.entry("spiral_slash", List.of(plunge(34.85F, 38))),
            Map.entry("rage_vortex", vortex()),
            Map.entry("gd", List.of(rings(3, .05F, 1.85F, -1.98F)))
    );

    private HeroAttackCues() {}
}
