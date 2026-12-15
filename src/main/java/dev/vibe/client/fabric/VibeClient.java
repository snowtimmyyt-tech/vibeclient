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

public final class VibeClient implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("VIBECLIENT");
    private final FeatureRegistry<Widget> widgets = new FeatureRegistry<>();
    private final ConfigManager config = new ConfigManager(
            FabricLoader.getInstance().getConfigDir().resolve("vibeclient/features.json"));

    @Override
    public void onInitializeClient() {
        Widgets.registerAll(widgets);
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
        Widgets.sample(mc);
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
