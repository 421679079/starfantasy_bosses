package com.starfantasy.bosses.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class ItemConfigMigration {
    private static final List<String> ARMOR_SETS = List.of("starsteel", "threnodian", "exostrider");

    public static void migrate(Path directory) {
        Path destination = directory.resolve("item.toml");
        try {
            if (Files.exists(destination)) {
                CommentedConfig existing = parse(destination);
                boolean upgradeGravity = !existing.contains("gravity_staff.damage");
                boolean upgradeNecklace = !existing.contains("ideal_city_necklace.chargeTicks")
                        || !existing.contains("ideal_city_necklace.cooldownTicks")
                        || !existing.contains("ideal_city_necklace.durationTicks");
                boolean upgradeArmor = !existing.contains("threnodian");
                boolean arrangeArmor = Collections.indexOfSubList(List.copyOf(existing.valueMap().keySet()), ARMOR_SETS) < 0;
                boolean nestedPolearms = existing.contains("netherite");
                if (!arrangeArmor && !upgradeGravity && !upgradeNecklace && !nestedPolearms) return;
                if (upgradeGravity) upgradeFieldDefaults(existing);
                if (upgradeArmor) upgradeArmorDefaults(existing);
                if (arrangeArmor) arrangeArmorSets(existing);
                if (nestedPolearms) flattenNetheriteWeapons(existing);
                ItemConfig.SPEC.correct(existing);
                Path backup = directory.resolve(upgradeGravity ? "item.toml.before-gravity-field.bak"
                        : upgradeNecklace ? "item.toml.before-ideal-city.bak"
                        : nestedPolearms ? "item.toml.before-netherite-sections.bak" : "item.toml.before-threnodian.bak");
                if (!Files.exists(backup)) Files.copy(destination, backup);
                Files.writeString(destination, new TomlWriter().writeToString(existing));
                return;
            }
            CommentedConfig merged = TomlFormat.newConfig(LinkedHashMap::new);
            for (String file : List.of("denia.toml", "gravity_staff.toml", "mirror_boss.toml")) {
                Path source = directory.resolve(file);
                if (!Files.isRegularFile(source)) continue;
                CommentedConfig old = parse(source);
                if (file.equals("denia.toml")) {
                    for (String key : List.of("pullDamage", "explosionDamage", "durationTicks", "cooldownTicks"))
                        copy(old, "denia_doll." + key, merged, "denia_doll." + key);
                } else if (file.equals("mirror_boss.toml")) {
                    for (String key : List.of("damage", "cooldownTicks"))
                        copy(old, "mirror_boss.finality_bow." + key, merged, "finality_bow." + key);
                } else {
                    copy(old, "gravity_staff.radius", merged, "gravity_staff.radius");
                    seconds(old, "maxDurationSeconds", merged, "maxDurationTicks", false);
                    seconds(old, "cooldownSeconds", merged, "cooldownTicks", true);
                }
            }
            upgradeFieldDefaults(merged);
            ItemConfig.SPEC.correct(merged);
            Files.createDirectories(directory);
            for (String file : List.of("denia.toml", "gravity_staff.toml", "mirror_boss.toml")) {
                Path source = directory.resolve(file), backup = directory.resolve(file + ".before-item.bak");
                if (Files.isRegularFile(source) && !Files.exists(backup)) Files.copy(source, backup);
            }
            Files.writeString(destination, new TomlWriter().writeToString(merged), StandardOpenOption.CREATE_NEW);
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot migrate item config; legacy files were kept: " + directory, ex);
        }
    }
    private static CommentedConfig parse(Path source) throws IOException {
        String text = Files.readString(source);
        CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        new TomlParser().parse(text.startsWith("\uFEFF") ? text.substring(1) : text, config, ParsingMode.REPLACE);
        return config;
    }
    private static void upgradeFieldDefaults(CommentedConfig config) {
        Object radius = config.get("gravity_staff.radius"), duration = config.get("gravity_staff.maxDurationTicks");
        if (radius instanceof Number value && value.doubleValue() == 5) config.set("gravity_staff.radius", 10.0);
        if (duration instanceof Number value && value.intValue() == 300) config.set("gravity_staff.maxDurationTicks", 240);
    }
    private static void upgradeArmorDefaults(CommentedConfig config) {
        replaceArmorDefault(config, "starsteel.chestplate.armor", 9);
        replaceArmorDefault(config, "starsteel.leggings.armor", 7);
        replaceArmorDefault(config, "exostrider.helmet.armor", 8);
        replaceArmorDefault(config, "exostrider.chestplate.armor", 14);
        replaceArmorDefault(config, "exostrider.leggings.armor", 10);
        replaceArmorDefault(config, "exostrider.boots.armor", 8);
    }

    private static void flattenNetheriteWeapons(CommentedConfig config) {
        for (String weapon : List.of("halberd", "spear")) {
            for (String stat : List.of("attackDamage", "attackSpeed", "entityReach")) {
                String target = "netherite_" + weapon + "." + stat;
                if (!config.contains(target)) copy(config, "netherite." + weapon + "." + stat, config, target);
            }
        }
        config.remove("netherite");
    }

    private static void arrangeArmorSets(CommentedConfig config) {
        for (String set : ARMOR_SETS) {
            Object table = config.remove(set);
            config.set(set, table != null ? table : config.createSubConfig());
        }
    }

    private static void replaceArmorDefault(CommentedConfig config, String path, int oldDefault) {
        if (Integer.valueOf(oldDefault).equals(config.get(path))) {
            ForgeConfigSpec.IntValue option = ItemConfig.SPEC.getValues().get(path);
            config.set(path, option.getDefault());
        }
    }
    private static void copy(CommentedConfig from, String source, CommentedConfig to, String target) {
        if (from.contains(source)) to.set(target, from.get(source));
    }
    private static void seconds(CommentedConfig from, String source, CommentedConfig to, String target, boolean cooldown) {
        Object raw = from.get("gravity_staff." + source);
        if (raw instanceof Number number && Double.isFinite(number.doubleValue())) {
            if (cooldown && number.doubleValue() == 20.0) return;
            long ticks = Math.round(number.doubleValue() * 20);
            to.set("gravity_staff." + target, (int)Math.max(cooldown ? 0 : 1, Math.min(72000, ticks)));
        }
    }
    private ItemConfigMigration() {}
}
