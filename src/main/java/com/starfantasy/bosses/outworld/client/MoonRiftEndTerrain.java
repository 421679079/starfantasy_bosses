package com.starfantasy.bosses.outworld.client;

public final class MoonRiftEndTerrain {
    public static final int WIDTH = 64, DEPTH = 96, MIN_X = -32, MIN_Y = -28, MAX_Y = 22;

    private MoonRiftEndTerrain() {}

    public static int height(int x, int z) {
        if (x < MIN_X || x >= MIN_X + WIDTH || z < 0 || z >= DEPTH) return MIN_Y;
        if (x >= -2 && x <= 2 && z < 6) return MIN_Y;
        double shore = Math.max(1, -1 + 0.004 * (x + 10) * (x + 10) + noise(x * 0.11, 9));
        if (z < shore) return MIN_Y;
        double ridge = -9 + 10 * smooth(-20, 4, x) + 4 * smooth(4, 14, z)
                + 5 * smooth(18, 50, z);
        double relief = 1.8 * noise(x * 0.12, z * 0.12) + 0.7 * noise(x * 0.37, z * 0.37);
        double edge = 10 * smooth(24, 32, Math.abs(x)) + 8 * smooth(82, 96, z);
        int top = (int) Math.floor(ridge + relief - edge);
        if (x >= 3 && x <= 13 && z < 9) top = Math.min(top, -3 + (int) Math.floor(z * 0.7 + (x - 3) * 0.14));
        return Math.max(MIN_Y + 1, Math.min(MAX_Y, top));
    }

    public static int pixel(int column, int row) {
        int x = column + MIN_X, z = row, h = height(x, z);
        if (h == MIN_Y) return 0xff000000;
        int occluders = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if ((dx != 0 || dz != 0) && height(x + dx, z + dz) > h) occluders++;
        }
        int ambient = 255 - occluders * 11;
        int variation = 233 + (int) ((noise(x * 0.45, z * 0.45) + 1) * 11);
        return 0xff000000 | variation << 16 | ambient << 8 | (h - MIN_Y);
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.max(0, Math.min(1, (value - from) / (to - from)));
        return t * t * (3 - 2 * t);
    }

    private static double noise(double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = smooth(0, 1, x - ix), fz = smooth(0, 1, z - iz);
        double a = sample(ix, iz) * (1 - fx) + sample(ix + 1, iz) * fx;
        double b = sample(ix, iz + 1) * (1 - fx) + sample(ix + 1, iz + 1) * fx;
        return a * (1 - fz) + b * fz;
    }

    private static double sample(int x, int z) {
        int bits = x * 374761393 + z * 668265263 + 15731;
        bits = (bits ^ (bits >>> 13)) * 1274126177;
        return ((bits ^ (bits >>> 16)) & 65535) / 32767.5 - 1;
    }
}
