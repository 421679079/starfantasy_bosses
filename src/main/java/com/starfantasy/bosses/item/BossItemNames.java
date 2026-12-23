package com.starfantasy.bosses.item;

import net.minecraft.network.chat.Component;

public final class BossItemNames {
    public static final int WHITE = 0xFFFFFF;
    public static final int BLUE = 0x5599FF;
    public static final int RED = 0xFF5555;
    public static final int YELLOW = 0xFFFF55;
    public static final int CYAN = 0x55FFFF;
    public static final int ORANGE = 0xFFA53D;
    public static final int LIGHT_PINK = 0xFFC4DD;

    public static Component flowingRainbow(Component name) {
        return name.copy().withStyle(style -> style.withFont(BossItemNameAnimation.FONT));
    }

    public static Component breathing(Component text) {
        return text.copy().withStyle(style -> style.withFont(BossItemNameAnimation.DESCRIPTION_FONT));
    }

    public static Component idealCity(Component name) {
        return name.copy().withStyle(style -> style.withColor(0xAAAAAA).withFont(BossItemNameAnimation.IDEAL_CITY_FONT));
    }

    public static Component gradient(Component name, int... colors) {
        if (colors.length == 0) throw new IllegalArgumentException("A name needs at least one color");
        int[] points = name.getString().codePoints().toArray();
        var result = Component.empty().withStyle(name.getStyle());
        for (int i = 0; i < points.length; i++) {
            double position = points.length <= 1 ? 0 : (double)i * (colors.length - 1) / (points.length - 1);
            int segment = Math.min((int)position, colors.length - 1);
            int from = colors[segment], to = colors[Math.min(segment + 1, colors.length - 1)];
            double fraction = position - segment;
            int color = colorFor(from, to, fraction);
            result.append(Component.literal(new String(Character.toChars(points[i])))
                    .withStyle(style -> style.withColor(color)));
        }
        return result;
    }

    private static int colorFor(int from, int to, double fraction) {
        int color = 0;
        for (int shift : new int[]{16, 8, 0}) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color |= (int)Math.round(a + (b - a) * fraction) << shift;
        }
        return color;
    }

    private BossItemNames() {}
}
