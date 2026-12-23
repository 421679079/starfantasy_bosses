package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.network.DeniaInstantTeleportMessage;
import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class DeniaInstantTeleportClient {
    private static final int MAX_ACTIVE_EFFECTS = 32;
    private static final List<Particle> ACTIVE_EFFECTS = new ArrayList<>();

    private static ClientLevel activeLevel;

    private DeniaInstantTeleportClient() {
    }

    public static void accept(DeniaInstantTeleportMessage message) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !isFinite(message)) {
            return;
        }
        if (activeLevel != level) {
            clear();
            activeLevel = level;
        }

        Vec3 destination = new Vec3(message.toX(), message.toY(), message.toZ());
        Entity entity = level.getEntity(message.entityId());
        if (entity instanceof DeniaEntity denia) {
            denia.applyClientInstantTeleport(destination);
        }

        ACTIVE_EFFECTS.removeIf(particle -> !particle.isAlive());
        while (ACTIVE_EFFECTS.size() > MAX_ACTIVE_EFFECTS - 2) {
            ACTIVE_EFFECTS.remove(0).remove();
        }
        Vec3 forwardEffectPosition = new Vec3(
                message.fromX(), message.fromY() + message.visualYOffset(), message.fromZ());
        Vec3 reversedEffectPosition = new Vec3(
                message.toX(), message.toY() + message.visualYOffset(), message.toZ());
        spawnParticle(minecraft, forwardEffectPosition, message.visualScale(),
                false, level.random.nextFloat() * 360.0F);
        spawnParticle(minecraft, reversedEffectPosition, message.visualScale(),
                true, level.random.nextFloat() * 360.0F);
        playBlinkSound(level, forwardEffectPosition, message.blinkVolume());
        playBlinkSound(level, reversedEffectPosition, message.blinkVolume());
    }

    public static void clear() {
        ACTIVE_EFFECTS.forEach(Particle::remove);
        ACTIVE_EFFECTS.clear();
        activeLevel = null;
    }

    private static void spawnParticle(Minecraft minecraft, Vec3 position, float scale,
                                      boolean reversed, float rotationDegrees) {
        Particle particle = minecraft.particleEngine.createParticle(
                StarFantasyBossParticleRegistry.DENIA_INSTANT_TELEPORT.get(),
                position.x, position.y, position.z, 0.0D, 0.0D, 0.0D);
        if (particle instanceof DeniaInstantTeleportParticle teleport) {
            teleport.configure(scale, reversed, rotationDegrees);
            ACTIVE_EFFECTS.add(teleport);
        }
    }

    private static boolean isFinite(DeniaInstantTeleportMessage message) {
        return Double.isFinite(message.fromX())
                && Double.isFinite(message.fromY())
                && Double.isFinite(message.fromZ())
                && Double.isFinite(message.toX())
                && Double.isFinite(message.toY())
                && Double.isFinite(message.toZ())
                && Float.isFinite(message.visualYOffset())
                && Float.isFinite(message.visualScale())
                && message.visualScale() > 0.0F
                && Float.isFinite(message.blinkVolume())
                && message.blinkVolume() >= 0.0F;
    }

    private static void playBlinkSound(ClientLevel level, Vec3 position, float volume) {
        level.playLocalSound(position.x, position.y, position.z,
                StarFantasyBossSoundRegistry.DENIA_BLINK.get(), SoundSource.HOSTILE,
                volume, 1.0F, false);
    }

}
