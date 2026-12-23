package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.library.vfx.client.StarFantasyDepthParticleRenderType;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public final class DeniaInstantTeleportParticle extends TextureSheetParticle {
    private static final int FRAME_COUNT = 5;
    private final SpriteSet sprites;
    private final long spawnGameTime;
    private boolean reversed;

    private DeniaInstantTeleportParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.spawnGameTime = level.getGameTime();
        this.lifetime = FRAME_COUNT;
        this.hasPhysics = false;
        this.alpha = 0.5F;
        this.quadSize = 0.5F;
        this.updateFrame();
    }

    void configure(float scale, boolean reversed, float rotationDegrees) {
        this.quadSize = 0.5F * scale;
        this.reversed = reversed;
        this.oRoll = this.roll = rotationDegrees * Mth.DEG_TO_RAD;
        this.updateFrame();
    }

    @Override
    public void tick() {
        this.updateFrame();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        this.updateFrame();
        if (this.isAlive()) {
            super.render(buffer, camera, partialTick);
        }
    }

    private void updateFrame() {
        long elapsed = this.level.getGameTime() - this.spawnGameTime;
        if (elapsed >= this.lifetime) {
            this.remove();
            return;
        }
        this.age = (int) Math.max(0L, elapsed);
        int frame = this.reversed ? FRAME_COUNT - 1 - this.age : this.age;
        this.setSprite(this.sprites.get(frame, FRAME_COUNT - 1));
    }

    @Override
    protected float getU0() {
        return this.sprite.getU1();
    }

    @Override
    protected float getU1() {
        return this.sprite.getU0();
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return StarFantasyDepthParticleRenderType.TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DeniaInstantTeleportParticle(level, x, y, z, this.sprites);
        }
    }
}
