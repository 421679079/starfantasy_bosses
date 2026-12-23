package com.starfantasy.bosses.config;

import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class BossLootConfigMigration {
    private BossLootConfigMigration() {}

    public static void migrate(Path directory) {
        updateFoundryDrops(directory.resolve("ruin_grader.toml"), "ruin_grader", List.of(), RuinGraderConfig.defaultDeathDrops());
        updateFoundryDrops(directory.resolve("corruptedhero.toml"), "corrupted_hero",
                List.of("starfantasy_bosses:gravity_staff", "starfantasy_bosses:blue_moon_fragment", "starfantasy_bosses:starsteel_ingot:3"),
                CorruptedHeroConfig.defaultDeathDrops());
        migrateStarsteel(directory);
        migrateVoidWorm(directory);
        migrateFlyingCharm(directory);
        Path file = directory.resolve("corruptedhero.toml");
        Path backup = directory.resolve("corruptedhero.toml.before-boss-loot-904.bak");
        if (!Files.isRegularFile(file) || Files.exists(backup)) return;
        try {
            String text = Files.readString(file);
            var config = new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text);
            if (!List.of("star_fantasy:blue_moon_fragment").equals(config.get("corrupted_hero.deathDrops"))) return;
            config.set("corrupted_hero.deathDrops", CorruptedHeroConfig.defaultDeathDrops());
            Files.copy(file, backup);
            Files.writeString(file, new TomlWriter().writeToString(config));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot update boss loot config: " + file, ex);
        }
    }

    private static void updateFoundryDrops(Path file, String boss, List<String> previous, List<String> current) {
        if (!Files.isRegularFile(file)) return;
        try {
            String text = Files.readString(file);
            var config = new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text);
            if (config.contains(boss + ".deathDropsVersion") || !previous.equals(config.get(boss + ".deathDrops"))) return;
            Path backup = file.resolveSibling(file.getFileName() + ".before-foundry-162.bak");
            if (!Files.exists(backup)) Files.copy(file, backup);
            config.set(boss + ".deathDrops", current);
            config.set(boss + ".deathDropsVersion", 1);
            Files.writeString(file, new TomlWriter().writeToString(config));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot migrate default drops in " + file, ex);
        }
    }

    private static void migrateStarsteel(Path directory) {
        Path file = directory.resolve("corruptedhero.toml");
        Path backup = directory.resolve("corruptedhero.toml.before-starsteel.bak");
        if (!Files.isRegularFile(file) || Files.exists(backup)) return;
        try {
            String text = Files.readString(file);
            var config = new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text);
            if (!List.of("starfantasy_bosses:gravity_staff", "starfantasy_bosses:blue_moon_fragment").equals(config.get("corrupted_hero.deathDrops"))) return;
            config.set("corrupted_hero.deathDrops", CorruptedHeroConfig.defaultDeathDrops());
            Files.copy(file, backup);
            Files.writeString(file, new TomlWriter().writeToString(config));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot update starsteel loot config: " + file, ex);
        }
    }

    private static void migrateFlyingCharm(Path directory) {
        Path file = directory.resolve("void_worm.toml");
        Path backup = directory.resolve("void_worm.toml.before-flying-charm-938.bak");
        if (!Files.isRegularFile(file) || Files.exists(backup)) return;
        try {
            String text = Files.readString(file);
            var config = new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text);
            if (!List.of("star_fantasy:game_cartridge", "starfantasy_bosses:exostrider_figure")
                    .equals(config.get("void_worm.deathDrops"))) return;
            config.set("void_worm.deathDrops", VoidWormConfig.defaultDeathDrops());
            Files.copy(file, backup);
            Files.writeString(file, new TomlWriter().writeToString(config));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot update flying charm loot config: " + file, ex);
        }
    }

    private static void migrateVoidWorm(Path directory) {
        Path file = directory.resolve("void_worm.toml");
        if (!Files.isRegularFile(file)) return;
        try {
            String text = Files.readString(file);
            var config = new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text);
            if (config.contains("void_worm.deathDropsVersion")) return;
            var combined = new java.util.ArrayList<>(VoidWormConfig.defaultDeathDrops());
            Object previous = config.get("void_worm.deathDrops");
            if (previous instanceof List<?> entries)
                for (Object entry : entries) if (entry instanceof String item && !item.isBlank()) combined.add(item);
            config.set("void_worm.deathDrops", combined);
            config.set("void_worm.deathDropsVersion", 1);
            Path backup = directory.resolve("void_worm.toml.before-boss-loot-931.bak");
            if (!Files.exists(backup)) Files.copy(file, backup);
            Files.writeString(file, new TomlWriter().writeToString(config));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot update boss loot config: " + file, ex);
        }
    }
}
