package dev.vibe.client.fabric;

import net.minecraft.client.MinecraftClient;

public final class FpsWidget implements Widget {
    public String id() { return "hud.fps"; }
    public String text(MinecraftClient mc) { return mc.getCurrentFps() + " FPS"; }
}
