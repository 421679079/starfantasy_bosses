package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.Map;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class StarsteelItemMappings {
    @SubscribeEvent public static void remap(MissingMappingsEvent event) {
        var pieces = Map.of("corrupted_hero_helmet", StarFantasyBossItemRegistry.STARSTEEL_HELMET,
                "corrupted_hero_chestplate", StarFantasyBossItemRegistry.STARSTEEL_CHESTPLATE,
                "corrupted_hero_leggings", StarFantasyBossItemRegistry.STARSTEEL_LEGGINGS,
                "corrupted_hero_boots", StarFantasyBossItemRegistry.STARSTEEL_BOOTS);
        for (var mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, StarFantasyBossesMod.MODID)) {
            var piece = pieces.get(mapping.getKey().getPath());
            if (piece != null) mapping.remap(piece.get());
        }
    }
    private StarsteelItemMappings() {}
}
