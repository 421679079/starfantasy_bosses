package com.starfantasy.mirrorboss.network;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import java.util.Optional;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class MirrorBossNetwork {
    private static final String PROTOCOL_VERSION = "14";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            StarFantasyMirrorBossMod.id("mirror_boss"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private MirrorBossNetwork() {
    }

    public static void register() {
        INSTANCE.registerMessage(2, BladeMotionMessage.class,
                BladeMotionMessage::encode,
                BladeMotionMessage::decode,
                BladeMotionMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(3, RedShockwaveEffectMessage.class,
                RedShockwaveEffectMessage::encode,
                RedShockwaveEffectMessage::decode,
                RedShockwaveEffectMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(4, FutureTipMessage.class,
                FutureTipMessage::encode,
                FutureTipMessage::decode,
                FutureTipMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(6, MirrorBossClientResetMessage.class,
                MirrorBossClientResetMessage::encode,
                MirrorBossClientResetMessage::decode,
                MirrorBossClientResetMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendBladeMotion(MirrorBossEntity boss, String comboId, boolean clearAnimationLayer) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> boss),
                new BladeMotionMessage(boss.getId(), comboId, clearAnimationLayer));
    }

    public static void sendOpenRedBarrier(ServerPlayer player, int redSpreadTicks, float shockScale,
                                          float shockStrength, float redStrength) {
        if (redSpreadTicks <= 0) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new RedShockwaveEffectMessage(
                RedShockwaveEffectMessage.OPEN_BARRIER, 0, redSpreadTicks, shockScale, shockStrength, redStrength));
    }

    public static void sendCloseRedBarrier(ServerPlayer player, int closeTicks) {
        if (closeTicks <= 0) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new RedShockwaveEffectMessage(
                RedShockwaveEffectMessage.CLOSE_BARRIER, closeTicks, 0, 1.0F, 0.0F, 0.0F));
    }

    public static void sendScreenShockwave(ServerPlayer player, int durationTicks, float shockScale,
                                           float shockStrength) {
        if (durationTicks <= 0) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new RedShockwaveEffectMessage(
                RedShockwaveEffectMessage.SCREEN_SHOCKWAVE, durationTicks, 0, shockScale, shockStrength, 0.0F));
    }

    public static void sendJudgementCutShockwave(ServerPlayer player) {
        sendScreenShockwave(player, 14, 0.7F, 2.65F);
    }

    public static void sendFutureTip(ServerPlayer player, String translationKey, int durationTicks, int fadeTicks) {
        sendFutureTip(player, translationKey, durationTicks, fadeTicks, 0);
    }

    public static void sendFutureTip(ServerPlayer player, String translationKey, int durationTicks, int fadeTicks,
                                     int verticalOffsetPixels) {
        sendFutureTip(player, translationKey, durationTicks, fadeTicks, verticalOffsetPixels, 0);
    }

    public static void sendFutureTip(ServerPlayer player, String translationKey, int durationTicks, int fadeTicks,
                                     int verticalOffsetPixels, int minimumTopScreenPixels) {
        if (player == null || translationKey == null || translationKey.isBlank() || durationTicks <= 0) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new FutureTipMessage(FutureTipMessage.SHOW, translationKey, durationTicks, fadeTicks,
                        verticalOffsetPixels, Math.max(0, minimumTopScreenPixels)));
    }

    public static void sendClearFutureTip(ServerPlayer player) {
        if (player == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new FutureTipMessage(FutureTipMessage.CLEAR, "", 0, 0, 0));
    }

    public static void sendClientStateReset(ServerPlayer player, String reason) {
        if (player == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new MirrorBossClientResetMessage(reason == null ? "" : reason));
    }

    public static void sendClientStateReset(MirrorBossEntity boss, ServerPlayer target, String reason) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> boss),
                new MirrorBossClientResetMessage(reason == null ? "" : reason));
        sendClientStateReset(target, reason);
    }
}
