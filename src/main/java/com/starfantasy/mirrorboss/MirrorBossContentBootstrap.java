package com.starfantasy.mirrorboss;

import com.starfantasy.mirrorboss.command.MirrorBossCommands;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import com.starfantasy.mirrorboss.entity.MirrorBossSummonSequence;
import com.starfantasy.mirrorboss.network.MirrorBossNetwork;
import com.starfantasy.mirrorboss.registry.MirrorBossBlockRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossFurnitureEntityRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossParticleRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class MirrorBossContentBootstrap {
    private MirrorBossContentBootstrap() {
    }

    public static void register() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        MirrorBossBlockRegistry.BLOCKS.register(modBus);
        MirrorBossItemRegistry.ITEMS.register(modBus);
        MirrorBossFurnitureEntityRegistry.ENTITY_TYPES.register(modBus);

        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            StarFantasyMirrorBossMod.LOGGER.info(
                    "SlashBlade is not loaded; mirror boss combat content is disabled, but shared furniture remains registered.");
            return;
        }

        MirrorBossNetwork.register();
        MirrorBossEntityRegistry.ENTITY_TYPES.register(modBus);
        MirrorBossParticleRegistry.PARTICLES.register(modBus);
        modBus.addListener(MirrorBossContentBootstrap::registerAttributes);

        MinecraftForge.EVENT_BUS.addListener(MirrorBossContentBootstrap::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(MirrorBossSummonSequence::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(MirrorBossFutureInputEvents::onLivingJump);
        MinecraftForge.EVENT_BUS.addListener(MirrorBossFutureInputEvents::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(
                MirrorBossFutureInputEvents::onPlayerPerfectGuardedFutureShadowAttack);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MirrorBossEntityRegistry.MIRROR_BOSS.get(), com.starfantasy.mirrorboss.entity.MirrorBossEntity.createAttributes().build());
        event.put(MirrorBossEntityRegistry.FUTURE_SHADOW.get(), com.starfantasy.mirrorboss.entity.MirrorBossEntity.createAttributes().build());
        event.put(MirrorBossEntityRegistry.WORLD_WILL.get(), com.starfantasy.mirrorboss.entity.MirrorBossWorldWillEntity.createAttributes().build());
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        MirrorBossCommands.register(event.getDispatcher());
    }
}
