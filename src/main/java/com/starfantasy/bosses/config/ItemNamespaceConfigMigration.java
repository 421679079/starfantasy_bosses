package com.starfantasy.bosses.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

public final class ItemNamespaceConfigMigration {
    private static final Pattern ITEM_ID = Pattern.compile(
            "star_fantasy:(red_moon_fragment|blue_moon_fragment|yellow_moon_fragment|game_cartridge|"
            + "bone_chalice|denia_doll|questioning_us|power_chair|kamiyo_eye|shining_finality_bow|mirror_blade)"
            + "(?![a-z0-9_./-])");

    public static void migrate(Path directory) {
        for (String name : List.of("corruptedhero.toml", "denia.toml", "void_worm.toml", "mirror_boss.toml")) {
            Path file = directory.resolve(name);
            if (!Files.isRegularFile(file)) continue;
            try {
                String before = Files.readString(file);
                String after = ITEM_ID.matcher(before).replaceAll("starfantasy_bosses:$1");
                if (before.equals(after)) continue;
                Path backup = directory.resolve(name + ".before-item-namespace-944.bak");
                if (!Files.exists(backup)) Files.copy(file, backup);
                Files.writeString(file, after);
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot update item IDs in config: " + file, exception);
            }
        }
    }

    private ItemNamespaceConfigMigration() {}
}
