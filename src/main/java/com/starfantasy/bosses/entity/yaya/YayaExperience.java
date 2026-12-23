package com.starfantasy.bosses.entity.yaya;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public record YayaExperience(int level, long pointsIntoLevel) {
    static YayaExperience fromPoints(long points) {
        int low = 0, high = (int)Math.min(Integer.MAX_VALUE, points / 7);
        while (low < high) {
            int level = high - (high - low) / 2;
            long required = pointsForLevel(level);
            if (required >= 0 && required <= points) low = level;
            else high = level - 1;
        }
        return new YayaExperience(low, points - pointsForLevel(low));
    }

    static long playerPoints(Player player) {
        int level = Math.max(0, player.experienceLevel);
        long required = pointsForLevel(level);
        if (required < 0) return -1;
        long cost = nextLevelCost(level);
        long progress = Math.max(0, Math.min(cost - 1, Math.round(player.experienceProgress * (double)cost)));
        return progress <= Long.MAX_VALUE - required ? required + progress : -1;
    }

    static void setPlayerPoints(ServerPlayer player, long points) {
        var experience = fromPoints(points);
        player.setExperienceLevels(experience.level());
        player.experienceProgress = experience.progress();
        player.totalExperience = (int)Math.min(points, Integer.MAX_VALUE);
    }

    public float progress() {
        return Math.min((float)(pointsIntoLevel / (double)nextLevelCost(level)), Math.nextDown(1F));
    }

    private static long nextLevelCost(int level) {
        if (level < 15) return 7 + 2L * level;
        if (level < 30) return 37 + 5L * (level - 15);
        return 112 + 9L * (level - 30);
    }

    private static long pointsForLevel(int level) {
        if (level <= 15) return (long)level * (level + 6);
        if (level <= 30) {
            long n = level - 15;
            return 315 + n * (69 + 5 * n) / 2;
        }
        long n = level - 30L;
        long base = 1_395 + 112 * n, steps = n * (n - 1) / 2;
        return steps > (Long.MAX_VALUE - base) / 9 ? -1 : base + 9 * steps;
    }
}
