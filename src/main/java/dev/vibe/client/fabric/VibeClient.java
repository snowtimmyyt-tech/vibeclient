package dev.vibe.client.fabric;

import dev.vibe.client.core.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class VibeClient implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("VIBECLIENT");
    private final FeatureRegistry<Widget> widgets = new FeatureRegistry<>();
    private final ConfigManager config = new ConfigManager(
            FabricLoader.getInstance().getConfigDir().resolve("vibeclient/features.json"));

    @Override
    public void onInitializeClient() {
        widgets.register(new Widget("hud.fps", "FPS", 0.01, mc -> mc.getCurrentFps() + " FPS"));
        widgets.register(new Widget("hud.coords", "Coordinates", 0.05, mc -> mc.player == null ? "" :
                "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()));
        widgets.register(new Widget("hud.clock", "Clock", 0.09, mc ->
                LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))));
        widgets.register(new Widget("hud.memory", "Memory", 0.13, mc -> {
            Runtime r = Runtime.getRuntime();
            return "RAM " + ((r.totalMemory() - r.freeMemory()) >> 20) + " / " + (r.maxMemory() >> 20) + " MB";
        }));
        try {
            config.load();
            widgets.all().forEach(config::get);
            config.save();
        } catch (IOException e) {
            LOG.error("Config unavailable, using defaults", e);
        }

        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Open VIBECLIENT mod menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "VIBECLIENT"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new ModMenuScreen(widgets, config));
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> render(ctx));
    }

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        for (Widget w : widgets.all()) {
            FeatureConfig c = config.get(w);
            if (!c.enabled) continue;
            var m = ctx.getMatrices();
            m.push();
            m.translate(c.x * ctx.getScaledWindowWidth(), c.y * ctx.getScaledWindowHeight(), 0);
            m.scale((float) c.scale, (float) c.scale, 1);
            ctx.drawTextWithShadow(mc.textRenderer, w.text().apply(mc), 0, 0, c.color);
            m.pop();
        }
    }
}
