package com.starfantasy.mirrorboss.client.blade;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MirrorBladeAssets {
    private static final Map<String, List<Vertex[]>> GROUPS = new HashMap<>();
    public static final ResourceLocation TEXTURE = location("yamato.png");
    private record Vertex(Vector3f point, float u, float v, Vector3f normal) {}
    private MirrorBladeAssets() {}
    public static ResourceLocation location(String name) { return new ResourceLocation("starfantasy_bosses", "mirror_blade/" + name); }
    public static void clear() { GROUPS.clear(); MirrorBladeNativeAnimation.clear(); }
    private static InputStream open(String name) throws IOException { return Minecraft.getInstance().getResourceManager().open(location(name)); }

    private static void loadMesh() {
        List<Vector3f> positions = new ArrayList<>(), normals = new ArrayList<>();
        List<float[]> uv = new ArrayList<>();
        List<Vertex[]> group = null;
        try (var reader = new BufferedReader(new InputStreamReader(open("yamato.obj"), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] words = line.trim().split("\\s+");
                switch (words[0]) {
                    case "v" -> positions.add(new Vector3f(Float.parseFloat(words[1]), Float.parseFloat(words[2]), Float.parseFloat(words[3])));
                    case "vn" -> normals.add(new Vector3f(Float.parseFloat(words[1]), Float.parseFloat(words[2]), Float.parseFloat(words[3])));
                    case "vt" -> uv.add(new float[]{Float.parseFloat(words[1]), 1F - Float.parseFloat(words[2])});
                    case "g", "o" -> group = GROUPS.computeIfAbsent(words[1], key -> new ArrayList<>());
                    case "f" -> {
                        if (group == null) continue;
                        Vertex[] face = new Vertex[words.length - 1];
                        for (int i = 1; i < words.length; i++) {
                            String[] indices = words[i].split("/");
                            Vector3f p = positions.get(Integer.parseInt(indices[0]) - 1);
                            float[] t = uv.get(Integer.parseInt(indices[1]) - 1);
                            Vector3f n = normals.get(Integer.parseInt(indices[2]) - 1);
                            face[i - 1] = new Vertex(p, t[0], t[1], n);
                        }
                        for (int i = 1; i + 1 < face.length; i++) group.add(new Vertex[]{face[0], face[i], face[i+1], face[i+1]});
                    }
                    default -> {}
                }
            }
        } catch (IOException | RuntimeException e) { throw new IllegalStateException("Cannot load Yamato model", e); }
    }

    public static void draw(PoseStack pose, MultiBufferSource buffer, int light, String part) {
        if (GROUPS.isEmpty()) loadMesh();
        for (String group : new String[]{part, part + "_luminous"}) {
            boolean luminous = group.endsWith("_luminous");
            var consumer = buffer.getBuffer(luminous ? RenderType.eyes(TEXTURE) : RenderType.entityCutoutNoCull(TEXTURE));
            for (Vertex[] face : GROUPS.getOrDefault(group, List.of())) for (Vertex v : face) {
                consumer.vertex(pose.last().pose(), v.point.x, v.point.y, v.point.z).color(255,255,255,255)
                        .uv(v.u,v.v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luminous ? 15728880 : light)
                        .normal(pose.last().normal(),v.normal.x,v.normal.y,v.normal.z).endVertex();
            }
        }
    }
}
