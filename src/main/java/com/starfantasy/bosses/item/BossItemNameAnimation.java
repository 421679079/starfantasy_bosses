package com.starfantasy.bosses.item;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;

public final class BossItemNameAnimation {
    public record Effect(int flowMode, int waveSpeed, boolean breathing, boolean rainbow) {}
    public static final ResourceLocation FONT = new ResourceLocation("starfantasy_bosses", "item/flowing_rainbow");
    public static final ResourceLocation DESCRIPTION_FONT = new ResourceLocation("starfantasy_bosses", "item/breathing");
    public static final ResourceLocation IDEAL_CITY_FONT = new ResourceLocation("starfantasy_bosses", "item/ideal_city");
    private static final Effect EFFECT = new Effect(1, 4, false, true);
    private static final Effect DESCRIPTION_EFFECT = new Effect(0, 0, true, false);
    private static final Effect IDEAL_CITY_EFFECT = new Effect(2, 2, false, false);
    private static final ChatFormatting[] RAINBOW = {ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.YELLOW,
            ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE};

    public static Effect effect(ResourceLocation font) {
        if (FONT.equals(font)) return EFFECT;
        if (IDEAL_CITY_FONT.equals(font)) return IDEAL_CITY_EFFECT;
        return DESCRIPTION_FONT.equals(font) ? DESCRIPTION_EFFECT : null;
    }

    public static float lift(Effect effect, int glyph, double seconds) {
        return effect.waveSpeed() == 0 ? 0 : (float)(Math.sin(seconds * 2.05 * effect.waveSpeed() - glyph * .7) * .4);
    }

    public static int rainbow(int glyph, double seconds) {
        int shift = (int)(Math.floor(seconds * 5) % RAINBOW.length);
        return RAINBOW[Math.floorMod(glyph + shift, RAINBOW.length)].getColor();
    }

    public static int color(Effect effect, int base, double x, double y, double seconds) {
        int result = base;
        if (effect.flowMode() == 2) {
            double phase = ((x + y * .15) / 120.0 - seconds / 3.4) % 1.0;
            if (phase < 0) phase += 1;
            double band = Math.max(0, 1 - Math.abs(phase - .5) / .13);
            result = mix(base, 0xC47AFF, band * band * .9);
        } else if (effect.flowMode() != 0) {
            double p = (1 + Math.cos((x + y * .14) * .13 - seconds * 2.7)) * .5;
            p = p * p * (3 - 2 * p);
            int dark = mix(0, base, .48);
            int light = mix(base, 0xffffff, .85);
            result = mix(dark, light, p);
        }
        if (effect.breathing()) {
            double p = (1 - Math.cos(seconds * Math.PI / 3)) * .5;
            result = mix(0, result, .54 + .46 * p * p * (3 - 2 * p));
        }
        return result;
    }

    private static int mix(int a, int b, double t) {
        int r = (int)Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int)Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int blue = (int)Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | blue;
    }

    private BossItemNameAnimation() {}
}
