package com.starfantasy.bosses.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ThrenodianLanceMesh extends SimplePreparableReloadListener<ThrenodianLanceMesh.Prepared> {
    private static final ResourceLocation RESOURCE = StarFantasyBossesMod.id("meshes/item/threnodian_lance.json");
    static final ResourceLocation MESH_MODEL = StarFantasyBossesMod.id("geo/item/threnodian_lance_mesh.geo.json");
    static final ResourceLocation EMISSIVE = StarFantasyBossesMod.id("textures/item/weapon/threnodian_lance_emissive.png");

    private static Prepared active = new Prepared(Map.of(), GlowMask.EMPTY);
    private static final Map<GeoBone, List<GeoCube>> cubeGlowCache = new IdentityHashMap<>();

    record Prepared(Map<String, BakedBone> meshes, GlowMask cubeGlow) {}
    record BakedBone(GeoCube base, GeoCube emissive) {}
    private record Model(Bone[] bones) {}
    private record Bone(String name, @SerializedName("poly_mesh") Mesh mesh) {}
    private record Mesh(float[][] positions, float[][] normals, float[][] uvs, int[][][] polys,
                        @SerializedName("normalized_uvs") boolean normalizedUVs) {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ThrenodianLanceMesh());
    }

    static boolean enabled() {
        return !active.meshes.isEmpty();
    }

    static GeoCube get(String boneName, boolean emissive) {
        BakedBone bone = active.meshes.get(boneName);
        return bone == null ? null : (emissive ? bone.emissive : bone.base);
    }

    static List<GeoCube> glowingCubes(GeoBone bone) {
        return cubeGlowCache.computeIfAbsent(bone, ThrenodianLanceMesh::selectGlowingCubes);
    }

    private static List<GeoCube> selectGlowingCubes(GeoBone bone) {
        var cubes = new ArrayList<GeoCube>();
        for (GeoCube cube : bone.getCubes()) {
            var faces = new ArrayList<GeoQuad>();
            for (GeoQuad face : cube.quads()) {
                if (face != null && active.cubeGlow.touches(face.vertices())) faces.add(face);
            }
            if (!faces.isEmpty()) {
                cubes.add(new GeoCube(faces.toArray(GeoQuad[]::new), cube.pivot(), cube.rotation(), cube.size(),
                        cube.inflate(), cube.mirror()));
            }
        }
        return cubes;
    }

    @Override
    protected Prepared prepare(ResourceManager manager, ProfilerFiller profiler) {
        var optional = manager.getResource(RESOURCE);
        if (optional.isPresent()) {
            try (var reader = optional.get().openAsReader()) {
                GlowMask glow = GlowMask.load(manager, EMISSIVE);
                Model model = new Gson().fromJson(reader, Model.class);
                Map<String, BakedBone> meshes = new HashMap<>();
                for (Bone bone : model.bones) meshes.put(bone.name, bake(bone.mesh, glow));
                if (!meshes.containsKey("lance") || !meshes.containsKey("tip_rotor")) {
                    throw new JsonParseException("Missing lance or tip_rotor mesh");
                }
                return new Prepared(Map.copyOf(meshes), GlowMask.EMPTY);
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Invalid optional lance mesh, using the cube model", exception);
            }
        }

        try {
            return new Prepared(Map.of(), GlowMask.load(manager, EMISSIVE));
        } catch (IOException | RuntimeException exception) {
            LogUtils.getLogger().warn("Could not load lance cube glow mask", exception);
            return new Prepared(Map.of(), GlowMask.EMPTY);
        }
    }

    @Override
    protected void apply(Prepared prepared, ResourceManager manager, ProfilerFiller profiler) {
        cubeGlowCache.clear();
        active = prepared;
    }

    private static BakedBone bake(Mesh mesh, GlowMask glow) {
        if (mesh.positions.length == 0 || mesh.polys.length == 0) throw new JsonParseException("Empty lance mesh");
        if (!mesh.normalizedUVs) throw new JsonParseException("Expected normalized UVs in " + RESOURCE);
        Vector3f[] positions = new Vector3f[mesh.positions.length];
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY), max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (int i = 0; i < positions.length; i++) {
            positions[i] = new Vector3f(mesh.positions[i]).mul(1F / 16F);
            min.min(positions[i]);
            max.max(positions[i]);
        }

        GeoQuad[] quads = new GeoQuad[mesh.polys.length];
        var emissive = new ArrayList<GeoQuad>();
        for (int i = 0; i < quads.length; i++) {
            int[][] corners = mesh.polys[i];
            if (corners.length != 3 && corners.length != 4) throw new JsonParseException("Expected triangle or quad in " + RESOURCE);
            GeoVertex[] vertices = new GeoVertex[4];
            for (int j = 0; j < corners.length; j++) {
                int[] corner = corners[j];
                float[] uv = mesh.uvs[corner[2]];
                vertices[j] = new GeoVertex(positions[corner[0]], uv[0], uv[1]);
            }
            if (corners.length == 3) vertices[3] = vertices[2];
            Vector3f normal = new Vector3f(mesh.normals[corners[0][1]]);
            quads[i] = new GeoQuad(vertices, normal, Direction.getNearest(normal.x, normal.y, normal.z));
            if (glow.touches(vertices)) emissive.add(quads[i]);
        }
        Vec3 size = new Vec3(max.x - min.x, max.y - min.y, max.z - min.z);
        return new BakedBone(new GeoCube(quads, Vec3.ZERO, Vec3.ZERO, size, 0, false),
                new GeoCube(emissive.toArray(GeoQuad[]::new), Vec3.ZERO, Vec3.ZERO, size, 0, false));
    }

    private record GlowMask(int width, int height, BitSet pixels) {
        private static final GlowMask EMPTY = new GlowMask(0, 0, new BitSet());

        static GlowMask load(ResourceManager manager, ResourceLocation texture) throws IOException {
            try (var stream = manager.open(texture); var image = NativeImage.read(stream)) {
                int width = image.getWidth(), height = image.getHeight();
                var pixels = new BitSet(width * height);
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if ((image.getPixelRGBA(x, y) >>> 24) != 0) pixels.set(y * width + x);
                    }
                }
                return new GlowMask(width, height, pixels);
            }
        }

        boolean touches(GeoVertex[] vertices) {
            float minU = 1, maxU = 0, minV = 1, maxV = 0;
            for (GeoVertex vertex : vertices) {
                minU = Math.min(minU, vertex.texU());
                maxU = Math.max(maxU, vertex.texU());
                minV = Math.min(minV, vertex.texV());
                maxV = Math.max(maxV, vertex.texV());
            }
            int xMin = Math.max(0, (int) Math.floor(minU * width - .5));
            int xMax = Math.min(width - 1, (int) Math.floor(maxU * width + .5));
            int yMin = Math.max(0, (int) Math.floor(minV * height - .5));
            int yMax = Math.min(height - 1, (int) Math.floor(maxV * height + .5));
            for (int y = yMin; y <= yMax; y++) {
                int next = pixels.nextSetBit(y * width + xMin);
                if (next >= 0 && next <= y * width + xMax) return true;
            }
            return false;
        }
    }
}
