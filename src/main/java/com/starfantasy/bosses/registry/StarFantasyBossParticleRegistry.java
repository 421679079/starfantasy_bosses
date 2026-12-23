package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossParticleRegistry {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, StarFantasyBossesMod.MODID);
    public static final RegistryObject<SimpleParticleType> VOID_WORM_ROAR = PARTICLES.register("void_worm_roar", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> THREE_REALMS_EXPLOSION = PARTICLES.register("three_realms_explosion", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> VOID_WORM_CHARGE_TRAIL = PARTICLES.register("void_worm_charge_trail", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DENIA_INSTANT_TELEPORT = PARTICLES.register("denia_instant_teleport", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> WHITE_RING = PARTICLES.register("white_ring", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> SPEAR_DASH_RING = PARTICLES.register("spear_dash_ring", () -> new SimpleParticleType(true));
    private StarFantasyBossParticleRegistry() {}
}
