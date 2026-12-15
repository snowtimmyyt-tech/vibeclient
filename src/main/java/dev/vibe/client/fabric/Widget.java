package dev.vibe.client.fabric;

import dev.vibe.client.core.Feature;
import net.minecraft.client.MinecraftClient;

public interface Widget extends Feature {
    String text(MinecraftClient mc);
}
