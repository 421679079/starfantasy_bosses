package com.starfantasy.bosses.client.yaya;

import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.entity.yaya.YayaMenu;
import com.starfantasy.bosses.mixin.client.CreationHudAccessor;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

public final class YayaScreen extends AbstractContainerScreen<YayaMenu> {
    private static final ResourceLocation CONTAINER = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    private static final int HEADER_HEIGHT = 17, FOOTER_Y = 215, FOOTER_HEIGHT = 7;
    private static final int DIVIDER_Y = 126, DIVIDER_HEIGHT = 8;
    private static final int DEFAULT_LABEL_COLOR = 0x404040;
    private static final int SELECTED = 0xFFFFA0;
    private static final int WHITE = 0xFFFFFF;
    private static final int ENABLED = 0xD1FFAD;
    private static final int ICON_SIZE = 8, ICON_GAP = 3, BUTTON_PADDING = 4;
    private static final String KEY = "gui.starfantasy_bosses.yaya.";
    private static final int DRAWER_Y = 35, DRAWER_GAP = 5, BUTTON_HEIGHT = 14, DRAWER_STEP = 16;
    private static final int XP_BAR_X = 9, XP_BAR_Y = 61, XP_BAR_WIDTH = 51, XP_TEXTURE_END = 181;
    private static final int XP_BUTTON_Y = 69, XP_BUTTON_WIDTH = 26, XP_BUTTON_HEIGHT = 11;
    private static final float XP_BUTTON_TEXT_SCALE = 0.8F;
    private static final int XP_GREEN = 0x80FF20;
    private static final Component ON = key("toggle.on"), OFF = key("toggle.off");
    private static final String[] SETTING_KEYS = {
            "pickup_items", "pickup_xp", "open_doors", "allow_sleep", "search_chests", "replace_tools"
    };

    private final Map<YayaEntity.Job, ItemButton> jobs = new EnumMap<>(YayaEntity.Job.class);
    private ItemButton bag, behavior, work, settings, pickupItems, pickupXp, openDoors, sleep, searchChests, replaceTools;
    private Button storeExperience, takeExperience;
    private boolean settingsOpen;
    private int drawerWidth;
    private Language labelLanguage;
    private int labelColor;

    public YayaScreen(YayaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = YayaMenu.WIDTH;
        imageHeight = YayaMenu.HEIGHT;
    }

    @Override protected void init() {
        super.init();
        int widestLabel = 0;
        for (String label : SETTING_KEYS) widestLabel = Math.max(widestLabel, font.width(key(label)));
        drawerWidth = widestLabel + Math.max(font.width(ON), font.width(OFF)) + ICON_SIZE + ICON_GAP + BUTTON_PADDING * 3;
        if (settingsOpen) leftPos = Math.max(leftPos, drawerWidth + DRAWER_GAP + BUTTON_PADDING);
        bag = button(7, 18, 52, key("backpack"), YayaMenu.BAG_TAB);
        behavior = button(62, 18, 52, modeName(), YayaMenu.CYCLE_MODE);
        work = button(117, 18, 52, key("work"), YayaMenu.WORK_TAB);
        settings = addRenderableWidget(new ItemButton(leftPos + 7, topPos + DRAWER_Y, 76,
                key("behavior_settings"), this::toggleSettings));
        storeExperience = xpButton(7, "store_xp", YayaMenu.STORE_XP);
        takeExperience = xpButton(36, "take_xp", YayaMenu.TAKE_XP);
        pickupItems = setting(0, YayaMenu.PICKUP_ITEMS);
        pickupXp = setting(1, YayaMenu.PICKUP_XP);
        openDoors = setting(2, YayaMenu.OPEN_DOORS);
        sleep = setting(3, YayaMenu.SLEEP);
        searchChests = setting(4, YayaMenu.SEARCH_CHESTS);
        replaceTools = setting(5, YayaMenu.REPLACE_TOOLS);
        for (YayaEntity.Job job : YayaEntity.Job.values()) {
            int index = job.ordinal();
            var option = button(7 + index % 3 * 55, 50 + index / 3 * 18, 52, jobName(job), YayaMenu.FIRST_JOB + index);
            option.setTooltip(Tooltip.create(key("job." + enumKey(job) + ".tip")));
            jobs.put(job, option);
        }
        updateButtons();
    }

    private ItemButton button(int x, int y, int width, Component label, int action) {
        return addRenderableWidget(new ItemButton(leftPos + x, topPos + y, width, label, () -> press(action)));
    }

    private Button xpButton(int x, String label, int action) {
        return addRenderableWidget(new Button(Button.builder(key(label), button -> press(action))
                .bounds(leftPos + x, topPos + XP_BUTTON_Y, XP_BUTTON_WIDTH, XP_BUTTON_HEIGHT)) {
            @Override public void renderString(GuiGraphics graphics, Font font, int color) {
                float centerX = getX() + getWidth() / 2F, centerY = getY() + getHeight() / 2F;
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(centerX, centerY, 0);
                pose.scale(XP_BUTTON_TEXT_SCALE, XP_BUTTON_TEXT_SCALE, 1);
                pose.translate(-centerX, -centerY, 0);
                super.renderString(graphics, font, color);
                pose.popPose();
            }
        });
    }

    private ItemButton setting(int row, int action) {
        String label = SETTING_KEYS[row];
        var option = button(-drawerWidth - DRAWER_GAP, DRAWER_Y + row * DRAWER_STEP, drawerWidth, key(label), action);
        option.setTooltip(Tooltip.create(key(label + ".tip")));
        return option;
    }

    private void toggleSettings() {
        settingsOpen = !settingsOpen;
        int centered = (width - imageWidth) / 2;
        int nextLeft = settingsOpen ? Math.max(centered, drawerWidth + DRAWER_GAP + BUTTON_PADDING) : centered;
        int delta = nextLeft - leftPos;
        leftPos = nextLeft;
        for (var widget : children()) {
            if (widget instanceof Button button) button.setX(button.getX() + delta);
        }
        updateButtons();
    }

    private void press(int action) {
        if (minecraft.gameMode == null) return;
        if (action == YayaMenu.WORK_TAB || action == YayaMenu.BAG_TAB) {
            menu.showWork(action == YayaMenu.WORK_TAB);
            if (menu.workTab() && settingsOpen) toggleSettings();
            updateButtons();
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private void updateButtons() {
        settings.visible = !menu.workTab();
        storeExperience.visible = takeExperience.visible = !menu.workTab();
        storeExperience.active = menu.canStoreExperience();
        takeExperience.active = menu.experiencePoints() > 0;
        pickupItems.visible = pickupXp.visible = openDoors.visible = sleep.visible =
                searchChests.visible = replaceTools.visible = settingsOpen;
        settings.display(null, settingsOpen);
        jobs.forEach((job, button) -> button.visible = menu.workTab());
        behavior.setMessage(modeName());
        bag.display(Items.CHEST, !menu.workTab());
        behavior.display(switch (menu.mode()) {
            case FOLLOW -> Items.LEAD;
            case ROAM -> Items.OAK_BOAT;
            case STAY -> Items.ANVIL;
        }, false);
        work.display(Items.IRON_PICKAXE, menu.workTab());
        jobs.forEach((job, button) -> button.display(switch (job) {
            case NONE -> null;
            case FARM -> Items.IRON_HOE;
            case FISH -> Items.FISHING_ROD;
            case MINE -> Items.IRON_PICKAXE;
        }, menu.job() == job));
        pickupItems.displayToggle(Items.STICK, menu.pickupItems());
        pickupXp.displayToggle(Items.EXPERIENCE_BOTTLE, menu.pickupXp());
        openDoors.displayToggle(Items.OAK_DOOR, menu.openDoors());
        sleep.displayToggle(Items.PINK_BED, menu.sleep());
        searchChests.displayToggle(Items.CHEST, menu.searchChests());
        replaceTools.displayToggle(Items.IRON_PICKAXE, menu.replaceTools());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateButtons();
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMiningNotice(graphics, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (!menu.workTab() && hoveredSlot != null && hoveredSlot.index < 2 && !hoveredSlot.hasItem()) {
            graphics.renderTooltip(font, key(hoveredSlot.index == 0 ? "main_hand" : "off_hand"), mouseX, mouseY);
        }
    }

    private void renderMiningNotice(GuiGraphics graphics, float partialTick) {
        var hud = (CreationHudAccessor)minecraft.gui;
        Component notice = hud.starfantasy$overlayMessage();
        int alpha = Mth.clamp((int)((hud.starfantasy$overlayMessageTime() - partialTick) * 255 / 20), 0, 255);
        if (alpha > 8 && notice != null && notice.getContents() instanceof TranslatableContents text
                && text.getKey().equals(KEY + "mining_paused")) {
            int y = Math.max(4, topPos - font.lineHeight - 5);
            graphics.drawCenteredString(font, notice, width / 2, y, (alpha << 24) | WHITE);
        }
    }

    private final class ItemButton extends Button {
        private ItemStack icon = ItemStack.EMPTY;
        private boolean selected;
        private Component switchState;

        ItemButton(int x, int y, int width, Component label, Runnable onPress) {
            super(x, y, width, BUTTON_HEIGHT, label, button -> onPress.run(), DEFAULT_NARRATION);
        }

        void display(Item item, boolean selected) {
            if (item != icon.getItem()) icon = item == null ? ItemStack.EMPTY : item.getDefaultInstance();
            this.selected = selected;
        }

        void displayToggle(Item icon, boolean enabled) {
            display(icon, enabled);
            switchState = enabled ? ON : OFF;
        }

        @Override protected net.minecraft.network.chat.MutableComponent createNarrationMessage() {
            if (switchState == null) return super.createNarrationMessage();
            return wrapDefaultNarrationMessage(getMessage().copy().append(" ").append(switchState));
        }

        @Override public void renderString(GuiGraphics graphics, Font font, int color) {
            int x = getX(), y = getY(), width = getWidth();
            int inset = icon.isEmpty() ? 0 : ICON_SIZE + ICON_GAP;
            int textColor = selected ? SELECTED : color;
            int start = x + BUTTON_PADDING;
            int end = x + width - BUTTON_PADDING;
            if (switchState != null) {
                int stateX = end - font.width(switchState);
                graphics.drawString(font, switchState, stateX, y + (getHeight() - font.lineHeight) / 2 + 1,
                        selected ? ENABLED : WHITE, true);
                end = stateX - BUTTON_PADDING;
                textColor = WHITE;
            } else {
                int labelWidth = Math.min(font.width(getMessage()), end - start - inset);
                start = x + (width - inset - labelWidth) / 2;
                end = start + inset + labelWidth;
            }
            if (inset != 0) drawIcon(graphics, icon, start, y + (getHeight() - ICON_SIZE) / 2);
            if (switchState != null && font.width(getMessage()) <= end - start - inset) {
                graphics.drawString(font, getMessage(), start + inset, y + (getHeight() - font.lineHeight) / 2 + 1,
                        textColor, true);
            } else {
                renderScrollingString(graphics, font, getMessage(), start + inset, y, end, y + getHeight(), textColor);
            }
        }
    }

    private void drawIcon(GuiGraphics graphics, ItemStack icon, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(ICON_SIZE / 16f, ICON_SIZE / 16f, 1);
        graphics.renderItem(icon, 0, 0);
        graphics.pose().popPose();
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        int footer = imageHeight - FOOTER_HEIGHT;
        graphics.blit(CONTAINER, x, y, 0, 0, imageWidth, HEADER_HEIGHT);
        for (int offset = HEADER_HEIGHT; offset < footer; offset += DIVIDER_HEIGHT) {
            int height = Math.min(DIVIDER_HEIGHT, footer - offset);
            graphics.blit(CONTAINER, x, y + offset, 0, DIVIDER_Y, imageWidth, height);
        }
        graphics.blit(CONTAINER, x, y + footer, 0, FOOTER_Y, imageWidth, FOOTER_HEIGHT);
        graphics.blit(CONTAINER, x + 7, y + YayaMenu.PLAYER_Y - 1, 7, 17, 162, 54);
        graphics.blit(CONTAINER, x + 7, y + YayaMenu.HOTBAR_Y - 1, 7, 17, 162, 18);

        if (menu.showsMiningBlocks())
            graphics.blit(CONTAINER, x + 7, y + YayaMenu.MINING_Y - 1, 7, 17, 162, 18);
        if (!menu.workTab()) {
            graphics.blit(CONTAINER, x + 7, y + YayaMenu.BAG_Y - 1, 7, 17, 162, 54);
            graphics.blit(CONTAINER, x + YayaMenu.HAND_X - 1, y + YayaMenu.MAIN_Y - 1, 7, 17, 18, 18);
            graphics.blit(CONTAINER, x + YayaMenu.HAND_X - 1, y + YayaMenu.OFF_Y - 1, 7, 17, 18, 18);
            graphics.blit(CONTAINER, x + YayaMenu.SNACK_X - 1, y + YayaMenu.SNACK_Y - 1, 7, 17, 18, 18);
            renderPet(graphics, x, y);
        }
    }

    @Override protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        if (settingsOpen && x >= left - drawerWidth - DRAWER_GAP && x < left && y >= top + DRAWER_Y
                && y < top + DRAWER_Y + (SETTING_KEYS.length - 1) * DRAWER_STEP + BUTTON_HEIGHT) return false;
        return super.hasClickedOutside(x, y, left, top, button);
    }

    private void renderPet(GuiGraphics graphics, int x, int y) {
        int left = x + 86, top = y + 35, right = x + 147, bottom = y + 83;
        graphics.renderOutline(left, top, right - left, bottom - top, 0xFF373737);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFF121212);
        YayaEntity pet = menu.pet();
        if (pet == null) return;
        graphics.enableScissor(left + 1, top + 1, right - 1, bottom - 1);
        float yaw = (pet.yBodyRot - 180) * Mth.DEG_TO_RAD;
        InventoryScreen.renderEntityInInventory(graphics, (left + right) / 2, bottom - 3, 40,
                new Quaternionf().rotateZ(Mth.PI).rotateY(yaw), new Quaternionf(), pet);
        graphics.disableScissor();
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component mood = key("mood", menu.displayedMood());
        var language = Language.getInstance();
        int color = labelColor(language);
        var name = language.getVisualOrder(font.substrByWidth(title, imageWidth - 36 - font.width(mood)));
        graphics.drawString(font, name, 8, 6, color, false);
        int heartX = 16 + font.width(name);
        graphics.blit(ICONS, heartX, 5, 52, 0, 9, 9);
        graphics.drawString(font, mood, heartX + 12, 6, color, false);
        if (menu.workTab()) {
            graphics.drawString(font, key("current_work", jobName(menu.job())), 8, 38, color, false);
            if (menu.showsMiningBlocks()) {
                var lines = font.split(key("mining_blocks"), imageWidth - 16);
                int y = YayaMenu.MINING_Y - 2 - lines.size() * font.lineHeight;
                for (var line : lines) {
                    graphics.drawString(font, line, 8, y, color, false);
                    y += font.lineHeight;
                }
            }
        } else {
            renderExperience(graphics);
            drawSlotLabel(graphics, "snack", YayaMenu.SNACK_X, YayaMenu.SNACK_Y + 18, color);
            drawSlotLabel(graphics, "main_hand.short", YayaMenu.HAND_X, YayaMenu.MAIN_Y + 18, color);
            drawSlotLabel(graphics, "off_hand.short", YayaMenu.HAND_X, YayaMenu.OFF_Y + 18, color);
            graphics.drawString(font, key("backpack"), 8, 85, color, false);
        }
        graphics.drawString(font, playerInventoryTitle, 8, YayaMenu.PLAYER_Y - 11, DEFAULT_LABEL_COLOR, false);
    }

    private int labelColor(Language language) {
        if (labelLanguage != language) {
            labelLanguage = language;
            labelColor = DEFAULT_LABEL_COLOR;
            playerInventoryTitle.getVisualOrderText().accept((index, style, codePoint) -> {
                if (Character.isWhitespace(codePoint)) return true;
                var color = style.getColor();
                if (color != null) labelColor = color.getValue();
                return false;
            });
        }
        return labelColor;
    }

    private void renderExperience(GuiGraphics graphics) {
        var experience = menu.experience();
        String level = Integer.toString(experience.level());
        drawExperienceStrip(graphics, 64, XP_BAR_WIDTH);
        int fill = (int)(experience.progress() * (XP_BAR_WIDTH + 1));
        if (fill > 0) drawExperienceStrip(graphics, 69, fill);
        int x = XP_BAR_X + (XP_BAR_WIDTH - font.width(level)) / 2;
        int y = XP_BAR_Y - 8;
        graphics.drawString(font, level, x - 1, y, 0, false);
        graphics.drawString(font, level, x + 1, y, 0, false);
        graphics.drawString(font, level, x, y - 1, 0, false);
        graphics.drawString(font, level, x, y + 1, 0, false);
        graphics.drawString(font, level, x, y, XP_GREEN, false);
    }

    private void drawExperienceStrip(GuiGraphics graphics, int textureY, int width) {
        int cellsWidth = Math.min(width, XP_BAR_WIDTH - 1);
        graphics.blit(ICONS, XP_BAR_X, XP_BAR_Y, 0, textureY, cellsWidth, 5);
        if (width == XP_BAR_WIDTH) graphics.blit(ICONS, XP_BAR_X + cellsWidth, XP_BAR_Y, XP_TEXTURE_END, textureY, 1, 5);
    }

    private void drawSlotLabel(GuiGraphics graphics, String label, int x, int y, int color) {
        Component name = key(label);
        graphics.drawString(font, name, x + 8 - font.width(name) / 2, y, color, false);
    }

    private Component modeName() { return key("mode." + enumKey(menu.mode())); }
    private static Component jobName(YayaEntity.Job job) { return key("job." + enumKey(job)); }
    private static String enumKey(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }
    private static Component key(String key, Object... args) { return Component.translatable(KEY + key, args); }
}
