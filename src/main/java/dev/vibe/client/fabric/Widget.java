package dev.vibe.client.fabric;

import dev.vibe.client.core.Feature;
import dev.vibe.client.core.FeatureConfig;
import net.minecraft.client.MinecraftClient;

import java.util.function.Function;

public record Widget(String id, String category, String name, String description,
                     double defaultX, double defaultY, boolean defaultOn,
                     Function<MinecraftClient, String> text) implements Feature {
    @Override
    public FeatureConfig defaults() {
        FeatureConfig c = new FeatureConfig();
        c.x = defaultX;
        c.y = defaultY;
        c.enabled = defaultOn;
        return c;
    }
}
