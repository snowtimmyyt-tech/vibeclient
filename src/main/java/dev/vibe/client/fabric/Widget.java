package dev.vibe.client.fabric;

import dev.vibe.client.core.Feature;
import dev.vibe.client.core.FeatureConfig;
import net.minecraft.client.MinecraftClient;

import java.util.function.Function;

public record Widget(String id, String name, double defaultY, Function<MinecraftClient, String> text) implements Feature {
    @Override
    public FeatureConfig defaults() {
        FeatureConfig c = new FeatureConfig();
        c.y = defaultY;
        return c;
    }
}
