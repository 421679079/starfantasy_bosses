package com.starfantasy.mirrorboss.registry;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MirrorBossParticleRegistry {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, StarFantasyMirrorBossMod.MODID);

    public static final RegistryObject<SimpleParticleType> DIMENSION_SLASH =
            PARTICLES.register("dimension_slash", () -> new SimpleParticleType(true));

    private MirrorBossParticleRegistry() {
    }
}
