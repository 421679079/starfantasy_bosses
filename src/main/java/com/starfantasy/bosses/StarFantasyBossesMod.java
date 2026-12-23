package com.starfantasy.bosses;

import com.starfantasy.bosses.entity.yaya.YayaEntity;

import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.advancement.PolearmComboTrigger;
import com.starfantasy.bosses.advancement.WeaponProfilePredicate;
import com.starfantasy.bosses.config.CorruptedHeroConfig;
import com.starfantasy.bosses.config.DeniaConfig;
import com.starfantasy.bosses.config.RuinGraderConfig;
import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtCoreEntity;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossCreativeTabRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossStructureRegistry;
import com.starfantasy.mirrorboss.MirrorBossContentBootstrap;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

@Mod(StarFantasyBossesMod.MODID)
public final class StarFantasyBossesMod {
    public static final String MODID = "starfantasy_bosses";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StarFantasyBossesMod() {
        com.starfantasy.library.structure.StructureProtection.register(id("antitower"), 64);
        com.starfantasy.library.structure.StructureProtection.register(id("void_temple"), 64);
        com.starfantasy.library.structure.StructureProtection.register(id("abandoned_foundry"), 64);
        stripUtf8BomFromCorruptedHeroConfig();
        com.starfantasy.bosses.config.BossLootConfigMigration.migrate(FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses"));
        com.starfantasy.bosses.config.ItemNamespaceConfigMigration.migrate(FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses"));
        com.starfantasy.bosses.config.ItemConfigMigration.migrate(FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses"));
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CorruptedHeroConfig.SPEC,
                "starfantasy_bosses/corruptedhero.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, DeniaConfig.SPEC,
                "starfantasy_bosses/denia.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RuinGraderConfig.SPEC,
                "starfantasy_bosses/ruin_grader.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.starfantasy.bosses.config.ItemConfig.SPEC,
                "starfantasy_bosses/item.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.starfantasy.bosses.combat.polearm.PolearmTimingConfig.SPEC,
                "starfantasy_bosses/polearm_combat.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, VoidWormConfig.SPEC,
                "starfantasy_bosses/void_worm.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MirrorBossSkillConfig.SPEC,
                "starfantasy_bosses/mirror_boss.toml");

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        StarFantasyBossBlockRegistry.BLOCKS.register(modBus);
        StarFantasyBossBlockEntityRegistry.BLOCK_ENTITY_TYPES.register(modBus);
        StarFantasyBossEntityRegistry.ENTITY_TYPES.register(modBus);
        com.starfantasy.bosses.entity.yaya.YayaMenuType.MENUS.register(modBus);
        com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.PARTICLES.register(modBus);
        StarFantasyBossItemRegistry.ITEMS.register(modBus);
        StarFantasyBossMobEffectRegistry.MOB_EFFECTS.register(modBus);
        StarFantasyBossSoundRegistry.SOUND_EVENTS.register(modBus);
        StarFantasyBossStructureRegistry.STRUCTURE_TYPES.register(modBus);
        StarFantasyBossStructureRegistry.PLACEMENT_TYPES.register(modBus);
        StarFantasyBossCreativeTabRegistry.CREATIVE_MODE_TABS.register(modBus);
        StarFantasyBossNetwork.register();
        MirrorBossContentBootstrap.register();
        modBus.addListener(this::registerEntityAttributes);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) ->
                e.enqueueWork(() -> {
                    com.starfantasy.bosses.item.ArmorProtection.register();
                    com.starfantasy.bosses.entity.yaya.YayaLifecycle.registerTicketValidation();
                    PolearmComboTrigger.register();
                    WeaponProfilePredicate.registerAll();
                }));
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    private static void stripUtf8BomFromCorruptedHeroConfig() {
        Path config = FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses").resolve("corruptedhero.toml");
        if (!Files.isRegularFile(config)) {
            return;
        }

        try {
            byte[] bytes = Files.readAllBytes(config);
            if (bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xEF
                    && (bytes[1] & 0xFF) == 0xBB
                    && (bytes[2] & 0xFF) == 0xBF) {
                Files.write(config, Arrays.copyOfRange(bytes, 3, bytes.length));
            }
        } catch (IOException exception) {
            LOGGER.warn("Failed to normalize Corrupted Hero config encoding", exception);
        }
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(StarFantasyBossEntityRegistry.ALEPH_ONE_LOOT_DISPLAY.get(), net.minecraft.world.entity.Mob.createMobAttributes().build());
        event.put(StarFantasyBossEntityRegistry.VOID_WORM.get(), VoidWormEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.VOID_WORM_BODY.get(), VoidWormEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.VOID_WORM_TAIL.get(), VoidWormEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.VOID_WORM_FINAL_CORE.get(), com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.CORRUPTED_HERO.get(), CorruptedHeroEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.RUIN_GRADER.get(), RuinGraderEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.YAYA.get(), YayaEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.DENIA.get(), DeniaEntity.createAttributes().build());
        event.put(StarFantasyBossEntityRegistry.DENIA_FINAL_ART_CORE.get(),
                DeniaFinalArtCoreEntity.createAttributes().build());
    }
}
