package dev.vibe.client.core;

/** Per-feature settings. x/y are fractions of the screen so layouts survive resolution changes. */
public final class FeatureConfig {
    public boolean enabled = true;
    public double x = 0.01, y = 0.01, scale = 1.0;
    public int color = 0xFFD946EF;

    public FeatureConfig validate() {
        x = clamp(x, 0, 1, 0.01);
        y = clamp(y, 0, 1, 0.01);
        scale = clamp(scale, 0.5, 4, 1);
        return this;
    }

    private static double clamp(double v, double min, double max, double fallback) {
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
}
