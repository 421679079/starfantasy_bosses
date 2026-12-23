package com.starfantasy.bosses.client.bossbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.library.posture.client.PostureHudClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;

public final class CorruptedHeroBossBarRenderer {
    private static final ResourceLocation BOSS_BAR_TEXTURE =
            StarFantasyBossesMod.id("textures/gui/corrupted_hero_bossbar.png");
    private static final ResourceLocation HEALTH_FILL_TEXTURE =
            StarFantasyBossesMod.id("textures/gui/corrupted_hero_bossbar_fill.png");
    private static final ResourceLocation POSTURE_BEADS_TEXTURE =
            StarFantasyLibraryMod.id("textures/gui/posture/posture_beads.png");

    private static final int HEALTH_BAR_WIDTH = 182;
    private static final int HEALTH_BAR_HEIGHT = 10;
    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int ART_WIDTH = 256;
    private static final int ART_HEIGHT = 33;
    private static final float BOSS_BAR_SCALE = 0.8F;
    private static final int ART_X_OFFSET_FROM_VANILLA_BAR = 37;
    private static final float HEALTH_BAR_X_OFFSET = 1.625F;
    private static final float HEALTH_BAR_Y_OFFSET = 15.0F;
    private static final int BAR_ART_Y_OFFSET = -2;
    private static final int NAME_Y_OFFSET = -9;
    private static final int POSTURE_Y_OFFSET = 35;
    private static final int EVENT_INCREMENT_WITH_POSTURE = 56;
    private static final int EVENT_INCREMENT_WITHOUT_POSTURE = 38;

    private static final int TEXTURE_BEAD_SIZE = 32;
    private static final int DISPLAY_BEAD_SIZE = 16;
    private static final int BEAD_TEXTURE_WIDTH = 64;
    private static final int BEAD_TEXTURE_HEIGHT = 32;
    private static final int BEAD_FULL_U = 0;
    private static final int BEAD_EMPTY_U = 32;
    private static final int BEAD_BASE_GAP = 2;
    private static final int BEAD_MAX_ROW_WIDTH = 160;

    private CorruptedHeroBossBarRenderer() {
    }

    public static void onBossEventProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        CorruptedHeroEntity boss = CorruptedHeroBossBarClientState.get(event.getBossEvent().getId());
        if (boss == null) {
            return;
        }

        event.setCanceled(true);

        Minecraft minecraft = Minecraft.getInstance();
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int artX = screenWidth / 2 - Math.round(ART_WIDTH * BOSS_BAR_SCALE) / 2;
        int artY = Math.max(0, event.getY() + BAR_ART_Y_OFFSET);
        GuiGraphics guiGraphics = event.getGuiGraphics();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(artX, artY, 0.0F);
        pose.scale(BOSS_BAR_SCALE, BOSS_BAR_SCALE, 1.0F);
        drawHealthFill(guiGraphics, ART_X_OFFSET_FROM_VANILLA_BAR + HEALTH_BAR_X_OFFSET,
                HEALTH_BAR_Y_OFFSET, boss);
        guiGraphics.blit(BOSS_BAR_TEXTURE, 0, 0, 0.0F, 0.0F,
                ART_WIDTH, ART_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        pose.popPose();
        drawName(guiGraphics, minecraft.font, screenWidth, artY, boss);

        boolean drewPosture = drawPosture(guiGraphics, screenWidth,
                artY + Math.round(POSTURE_Y_OFFSET * BOSS_BAR_SCALE),
                event.getBossEvent().getId());
        event.setIncrement(drewPosture
                ? Math.round(EVENT_INCREMENT_WITH_POSTURE * BOSS_BAR_SCALE)
                : Math.round(EVENT_INCREMENT_WITHOUT_POSTURE * BOSS_BAR_SCALE));
    }

    private static void drawHealthFill(GuiGraphics guiGraphics, float bossBarX, float bossBarY,
                                       CorruptedHeroEntity boss) {
        float maxHealth = Math.max(1.0F, boss.getMaxHealth());
        float progress = Mth.clamp(boss.getHealth() / maxHealth, 0.0F, 1.0F);
        int filledWidth = Mth.ceil(progress * HEALTH_BAR_WIDTH);
        if (filledWidth <= 0) {
            return;
        }

        guiGraphics.blit(HEALTH_FILL_TEXTURE, Math.round(bossBarX), Math.round(bossBarY), 0.0F, 0.0F,
                filledWidth, HEALTH_BAR_HEIGHT, HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT);
    }

    private static void drawName(GuiGraphics guiGraphics, Font font, int screenWidth, int artY,
                                 CorruptedHeroEntity boss) {
        int nameWidth = font.width(boss.getDisplayName());
        int nameX = screenWidth / 2 - nameWidth / 2;
        int nameY = Math.max(0, artY + Math.round(NAME_Y_OFFSET * BOSS_BAR_SCALE));
        guiGraphics.drawString(font, boss.getDisplayName(), nameX, nameY, 0xFFFFFF);
    }

    private static boolean drawPosture(GuiGraphics guiGraphics, int screenWidth, int y, java.util.UUID bossEventId) {
        PostureHudClientState.HudState state = PostureHudClientState.get(bossEventId);
        if (state == null) {
            return false;
        }

        int maxPosture = Math.max(1, state.maxPosture());
        int gap = maxPosture > 16 ? 2 : BEAD_BASE_GAP;
        int rowWidth = maxPosture * DISPLAY_BEAD_SIZE + Math.max(0, maxPosture - 1) * gap;
        float scale = rowWidth > BEAD_MAX_ROW_WIDTH ? (float) BEAD_MAX_ROW_WIDTH / rowWidth : 1.0F;
        int scaledWidth = Math.round(rowWidth * scale);
        int x = screenWidth / 2 - scaledWidth / 2;
        float textureToDisplayScale = (float) DISPLAY_BEAD_SIZE / TEXTURE_BEAD_SIZE;
        float totalScale = textureToDisplayScale * scale;
        int rawGap = Math.max(1, Math.round((float) gap / textureToDisplayScale));

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(totalScale, totalScale, 1.0F);
        int fullStart = maxPosture - Math.max(0, Math.min(state.currentPosture(), maxPosture));
        for (int i = 0; i < maxPosture; i++) {
            int u = i >= fullStart ? BEAD_FULL_U : BEAD_EMPTY_U;
            int beadX = i * (TEXTURE_BEAD_SIZE + rawGap);
            guiGraphics.blit(POSTURE_BEADS_TEXTURE, beadX, 0, (float) u, 0.0F,
                    TEXTURE_BEAD_SIZE, TEXTURE_BEAD_SIZE, BEAD_TEXTURE_WIDTH, BEAD_TEXTURE_HEIGHT);
        }
        pose.popPose();
        return true;
    }
}
