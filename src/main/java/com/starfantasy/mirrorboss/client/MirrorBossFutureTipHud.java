package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class MirrorBossFutureTipHud {
    private static final ResourceLocation BACKGROUND =
            StarFantasyMirrorBossMod.id("textures/gui/future_tip_final_eclipse.png");
    private static final int TEXTURE_WIDTH = 480;
    private static final int TEXTURE_HEIGHT = 161;
    private static final int TEXT_AREA_X = 164;
    private static final int TEXT_AREA_Y = 55;
    private static final int TEXT_AREA_WIDTH = 286;
    private static final int TEXT_AREA_HEIGHT = 62;
    private static final float TEXT_SCALE = 2.9F;
    private static final float HUD_SCALE = 0.25F;
    private static final int HUD_Y = 24;

    private static String translationKey = "";
    private static boolean active;
    private static int durationTicks;
    private static int fadeTicks;
    private static int tick;
    private static int previousTick;
    private static int verticalOffsetPixels;
    private static int minimumTopScreenPixels;

    private MirrorBossFutureTipHud() {
    }

    public static void show(String key, int duration, int fade) {
        show(key, duration, fade, 0);
    }

    public static void show(String key, int duration, int fade, int verticalOffset) {
        show(key, duration, fade, verticalOffset, 0);
    }

    public static void show(String key, int duration, int fade, int verticalOffset, int minimumTop) {
        if (key == null || key.isBlank() || duration <= 0) {
            clear();
            return;
        }
        translationKey = key;
        durationTicks = Math.max(1, duration);
        fadeTicks = Mth.clamp(fade, 0, durationTicks / 2);
        tick = 0;
        previousTick = 0;
        verticalOffsetPixels = verticalOffset;
        minimumTopScreenPixels = Math.max(0, minimumTop);
        active = true;
    }

    public static void clear() {
        active = false;
        translationKey = "";
        durationTicks = 0;
        fadeTicks = 0;
        tick = 0;
        previousTick = 0;
        verticalOffsetPixels = 0;
        minimumTopScreenPixels = 0;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        previousTick = tick;
        tick++;
        if (tick >= durationTicks) {
            clear();
        }
    }

    public static void render(GuiGraphics guiGraphics, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!active || minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        float alpha = alpha(partialTick);
        if (alpha <= 0.0F) {
            return;
        }

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        float uiScale = Math.min(HUD_SCALE, Math.max(0.35F, (screenWidth - 16) / (float) TEXTURE_WIDTH));
        int scaledWidth = Math.round(TEXTURE_WIDTH * uiScale);
        int x = (screenWidth - scaledWidth) / 2;
        int y = HUD_Y + verticalOffsetPixels;
        if (minimumTopScreenPixels > 0) {
            y = Math.max(y, (int) Math.ceil(minimumTopScreenPixels / minecraft.getWindow().getGuiScale()));
        }

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0F);
        guiGraphics.pose().scale(uiScale, uiScale, 1.0F);
        RenderSystem.enableBlend();
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        guiGraphics.blit(BACKGROUND, 0, 0, 0, 0, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        renderText(guiGraphics, minecraft.font, alpha);
        guiGraphics.pose().popPose();
    }

    private static void renderText(GuiGraphics guiGraphics, Font font, float alpha) {
        int textAlpha = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        int glowColor = (textAlpha << 24) | 0xFF2A98;
        int shadowColor = (Math.min(255, textAlpha + 20) << 24) | 0x1C002E;
        int textColor = (textAlpha << 24) | 0xFFE2FA;
        int maxTextWidth = Math.round(TEXT_AREA_WIDTH / TEXT_SCALE);
        List<FormattedCharSequence> lines = splitLines(font, Component.translatable(translationKey), maxTextWidth);
        int lineHeight = font.lineHeight + 1;
        int totalHeight = Math.min(lines.size(), 3) * lineHeight;
        int textY = TEXT_AREA_Y + Math.max(0, (TEXT_AREA_HEIGHT - Math.round(totalHeight * TEXT_SCALE)) / 2);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(TEXT_AREA_X, textY, 0.0F);
        guiGraphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
        int count = Math.min(lines.size(), 3);
        for (int i = 0; i < count; i++) {
            FormattedCharSequence line = lines.get(i);
            int y = i * lineHeight;
            guiGraphics.drawString(font, line, 1, y + 1, shadowColor, false);
            guiGraphics.drawString(font, line, -1, y, glowColor, false);
            guiGraphics.drawString(font, line, 1, y, glowColor, false);
            guiGraphics.drawString(font, line, 0, y, textColor, false);
        }
        guiGraphics.pose().popPose();
    }

    private static List<FormattedCharSequence> splitLines(Font font, Component component, int maxTextWidth) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        String localized = component.getString();
        String[] hardLines = localized.split("\\n", -1);
        for (String hardLine : hardLines) {
            if (hardLine.isEmpty()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(font.split(FormattedText.of(hardLine), maxTextWidth));
            }
        }
        return lines;
    }

    private static float alpha(float partialTick) {
        float renderTick = Mth.lerp(partialTick, previousTick, tick);
        if (fadeTicks > 0 && renderTick < fadeTicks) {
            return Mth.clamp(renderTick / fadeTicks, 0.0F, 1.0F);
        }
        if (fadeTicks > 0 && renderTick > durationTicks - fadeTicks) {
            return Mth.clamp((durationTicks - renderTick) / fadeTicks, 0.0F, 1.0F);
        }
        return 1.0F;
    }
}
