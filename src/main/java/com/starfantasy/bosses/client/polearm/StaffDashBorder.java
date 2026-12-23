package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.combat.polearm.StaffDash;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class StaffDashBorder {
    private static final int STAR_READY = 0xFFA6DDFF, BEAM_READY = 0xFFFFD373, EMPTY = 0xFF242D3E;
    private static final int PERIMETER = 4 * 15;
    private static long readyAt;

    private StaffDashBorder() {}

    static void onDash(long start) {
        if (start >= readyAt) readyAt = start + StaffDash.COOLDOWN;
    }

    static void reset() {
        readyAt = 0;
    }

    static int pixels(long now) {
        long remaining = Math.max(0, Math.min(readyAt - now, StaffDash.COOLDOWN));
        return (int)((StaffDash.COOLDOWN - remaining) * PERIMETER / StaffDash.COOLDOWN);
    }

    public static void render(GuiGraphics graphics, ItemStack staff) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        int color = StaffForm.current(staff) == StaffForm.BEAM ? BEAM_READY : STAR_READY;
        int n = pixels(level.getGameTime());
        var pose = graphics.pose();
        var matrix = pose.last().pose();
        var buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        edge(buffer, matrix, color,  0, -8,  1,  0,  8, n);
        edge(buffer, matrix, color,  7, -7,  0,  1, 15, n - 8);
        edge(buffer, matrix, color,  6,  7, -1,  0, 15, n - 23);
        edge(buffer, matrix, color, -8,  6,  0, -1, 15, n - 38);
        edge(buffer, matrix, color, -7, -8,  1,  0,  7, n - 53);
        pose.scale(14f / 16, 14f / 16, 14f / 16);
    }

    private static void edge(VertexConsumer buffer, Matrix4f matrix, int color, int x, int y, int dx, int dy, int length, int lit) {
        int split = Mth.clamp(lit, 0, length);
        if (split > 0) strip(buffer, matrix, x, y, dx, dy, split, color);
        if (split < length) strip(buffer, matrix, x + dx * split, y + dy * split, dx, dy, length - split, EMPTY);
    }

    private static void strip(VertexConsumer buffer, Matrix4f matrix, int x, int y, int dx, int dy, int length, int color) {
        int endX = x + dx * (length - 1), endY = y + dy * (length - 1);
        int left = Math.min(x, endX), right = Math.max(x, endX) + 1;
        int top = Math.min(y, endY), bottom = Math.max(y, endY) + 1;
        buffer.vertex(matrix, right, bottom, 0).color(color).endVertex();
        buffer.vertex(matrix, right, top, 0).color(color).endVertex();
        buffer.vertex(matrix, left, top, 0).color(color).endVertex();
        buffer.vertex(matrix, left, bottom, 0).color(color).endVertex();
    }
}
