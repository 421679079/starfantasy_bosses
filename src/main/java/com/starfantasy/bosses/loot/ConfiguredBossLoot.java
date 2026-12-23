package com.starfantasy.bosses.loot;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.CorruptedHeroConfig;
import com.starfantasy.bosses.config.DeniaConfig;
import com.starfantasy.bosses.config.RuinGraderConfig;
import com.starfantasy.bosses.config.VoidWormConfig;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class ConfiguredBossLoot {
    private static final Pattern ENTRY = Pattern.compile("([^:]+:[^:]+)(?::([0-9]+)(?:-([0-9]+))?)?");

    private ConfiguredBossLoot() {}

    @SubscribeEvent
    public static void load(LootTableLoadEvent event) {
        if (!event.getName().getNamespace().equals(StarFantasyBossesMod.MODID)) return;
        List<String> configured;
        List<String> defaults;
        switch (event.getName().getPath()) {
            case "entities/aleph_one_loot_display" -> {
                configured = VoidWormConfig.deathDrops();
                defaults = VoidWormConfig.defaultDeathDrops();
            }
            case "entities/corrupted_hero" -> {
                configured = CorruptedHeroConfig.deathDrops();
                defaults = CorruptedHeroConfig.defaultDeathDrops();
            }
            case "entities/ruin_grader" -> {
                configured = RuinGraderConfig.deathDrops();
                defaults = RuinGraderConfig.defaultDeathDrops();
            }
            case "entities/denia" -> {
                configured = DeniaConfig.deathDrops();
                defaults = DeniaConfig.defaultDeathDrops();
            }
            default -> { return; }
        }
        if (configured.equals(defaults)) return;
        LootTable table = createTable(configured);
        table.setLootTableId(event.getName());
        event.setTable(table);
    }

    public static LootTable createTable(List<String> entries) {
        var table = LootTable.lootTable().setParamSet(LootContextParamSets.ENTITY);
        int index = 0;
        for (String entry : entries) {
            var match = ENTRY.matcher(entry.trim());
            try {
                if (!match.matches()) throw new IllegalArgumentException("Invalid item/count syntax");
                ResourceLocation id = ResourceLocation.tryParse(match.group(1));
                var item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
                if (item == null || item == Items.AIR) throw new IllegalArgumentException("Unknown item");
                int a = match.group(2) == null ? 1 : Integer.parseInt(match.group(2));
                int b = match.group(3) == null ? a : Integer.parseInt(match.group(3));
                int min = Math.max(1, Math.min(item.getMaxStackSize(), Math.min(a, b)));
                int max = Math.max(1, Math.min(item.getMaxStackSize(), Math.max(a, b)));
                var count = min == max ? ConstantValue.exactly(min) : UniformGenerator.between(min, max);
                table.withPool(LootPool.lootPool().name("configured_" + index++)
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(count))));
            } catch (IllegalArgumentException ex) {
                StarFantasyBossesMod.LOGGER.warn("Ignoring invalid boss drop '{}': {}", entry, ex.getMessage());
            }
        }
        return table.build();
    }
}
