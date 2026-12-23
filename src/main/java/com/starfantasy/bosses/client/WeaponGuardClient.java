package com.starfantasy.bosses.client;

import com.starfantasy.bosses.item.WeaponProfiles;
import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.CreationCastMovement;
import com.starfantasy.bosses.item.PolearmItems;

import com.starfantasy.bosses.network.WeaponGuardHudMessage;
import com.starfantasy.bosses.network.WeaponGuardInputMessage;
import com.starfantasy.bosses.network.WeaponGuardInputMessage.Action;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class WeaponGuardClient {
    private static final KeyMapping KEY = new KeyMapping("key.starfantasy_bosses.guard", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.starfantasy_bosses");
    private static boolean down, sent, moving;
    private static int heldSlot;
    private static WeaponGuardHudMessage hud;
    private static long receivedAt;
    private WeaponGuardClient() {}

    @Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
            event.register(WeaponGuardItemPose.HALBERD_BASE);
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(KEY); }
        @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "weapon_guard", WeaponGuardClient::render);
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var lines = event.getToolTip();
        boolean spear = PolearmItems.isSpear(stack);
        if (PolearmItems.hasMoveset(stack)) {
            var type = Component.translatable(spear ? "tooltip.starfantasy_bosses.weapon_type.spear"
                    : PolearmItems.isStaff(stack) ? "tooltip.starfantasy_bosses.weapon_type.staff" : "tooltip.starfantasy_bosses.weapon_type.halberd").withStyle(style -> style.withColor(0x87CEFA));
            lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.starfantasy_bosses.weapon_type", type)
                    .withStyle(style -> style.withColor(0xFFA500)));
        }
        if (WeaponProfiles.allowsGuard(stack)) {
            lines.add(Component.translatable("tooltip.starfantasy_bosses.guard",
                    KEY.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void sample(boolean pressed) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        boolean eligible = BossClientConnection.isPlaying(mc) && mc.screen == null && mc.isWindowActive()
                && player.isAlive() && !player.isSpectator() && WeaponProfiles.allowsGuard(player.getMainHandItem());
        if (sent && (!eligible || !pressed || player.getInventory().selected != heldSlot)) {
            sent = false;
            if (player != null) CreationCastMovement.setClientGuard(player, 0, 0);
            if (mc.getConnection() != null) send(Action.RELEASE);
        }
        if (pressed && !down && eligible) {
            heldSlot = player.getInventory().selected;
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(heldSlot));
            moving = player.input.forwardImpulse != 0 || player.input.leftImpulse != 0
                    || mc.options.keyUp.isDown() != mc.options.keyDown.isDown()
                    || mc.options.keyLeft.isDown() != mc.options.keyRight.isDown();
            send(moving ? Action.PRESS_WHILE_MOVING : Action.PRESS);
            sent = true;
        }
        down = pressed;
    }

    private static void send(Action action) {
        BossClientConnection.send(new WeaponGuardInputMessage(action, heldSlot));
    }

    @SubscribeEvent public static void movement(MovementInputUpdateEvent event) {
        if (!sent || event.getEntity() != Minecraft.getInstance().player) return;
        var input = event.getInput();
        boolean next = input.forwardImpulse != 0 || input.leftImpulse != 0;
        if (next && !moving) send(Action.MOVE);
        moving = next;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void attackMouse(InputEvent.MouseButton.Pre event) {
        var mc = Minecraft.getInstance();
        if (sent && mc.screen == null && event.getAction() == GLFW.GLFW_PRESS
                && mc.options.keyAttack.matchesMouse(event.getButton())) send(Action.ATTACK);
    }

    @SubscribeEvent public static void key(InputEvent.Key e) {
        var mc = Minecraft.getInstance();
        if (sent && mc.screen == null && e.getAction() == GLFW.GLFW_PRESS
                && mc.options.keyAttack.matches(e.getKey(), e.getScanCode())) send(Action.ATTACK);
        if (KEY.matches(e.getKey(), e.getScanCode()) && e.getAction() != GLFW.GLFW_REPEAT)
            sample(e.getAction() == GLFW.GLFW_PRESS);
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Post e) {
        if (KEY.matchesMouse(e.getButton())) sample(e.getAction() == GLFW.GLFW_PRESS);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) sample(KEY.isDown());
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        down = false;
        sent = false;
        WeaponProfiles.clearClient();
        hud = null;
    }
    public static void receive(WeaponGuardHudMessage message) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.getId() != message.playerId()
                || !mc.level.dimension().location().equals(message.dimension())) return;
        if (hud == null || message.windowEnd() != hud.windowEnd() || !message.visible()) {
            long remaining = sent && message.visible() ? message.windowEnd() - message.serverTick() : 0;
            CreationCastMovement.setClientGuard(mc.player, message.horizontalLimit(), remaining);
        }
        hud = message.visible() ? message : null;
        receivedAt = mc.level.getGameTime();
    }
    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        var mc = Minecraft.getInstance();
        if (hud == null || mc.options.hideGui || mc.level == null || mc.player == null
                || !mc.player.isAlive() || mc.player.isSpectator() || mc.player.getId() != hud.playerId()
                || !mc.level.dimension().location().equals(hud.dimension())
                || !WeaponProfiles.allowsGuard(mc.player.getMainHandItem())) return;
        double now = hud.serverTick() + Math.max(0, mc.level.getGameTime() - receivedAt) + (mc.isPaused() ? 0 : partialTick);
        float cooldown = hud.cooldownLength() == 0 ? 0 : (float)((hud.cooldownEnd() - now) / hud.cooldownLength());
        WeaponGuardHud.draw(g, width / 2 - 117, height - 46, cooldown, now < hud.windowEnd());
    }
}
