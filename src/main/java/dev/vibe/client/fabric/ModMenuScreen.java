package dev.vibe.client.fabric;

import dev.vibe.client.core.ConfigManager;
import dev.vibe.client.core.FeatureConfig;
import dev.vibe.client.core.FeatureRegistry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public final class ModMenuScreen extends Screen {
    private final FeatureRegistry<Widget> widgets;
    private final ConfigManager config;

    ModMenuScreen(FeatureRegistry<Widget> widgets, ConfigManager config) {
        super(Text.literal("VIBECLIENT"));
        this.widgets = widgets;
        this.config = config;
    }

    @Override
    protected void init() {
        int y = height / 2 - 55;
        for (Widget w : widgets.all()) {
            FeatureConfig c = config.get(w);
            addDrawableChild(ButtonWidget.builder(label(w, c), b -> {
                c.enabled = !c.enabled;
                b.setMessage(label(w, c));
            }).dimensions(width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(width / 2 - 60, y + 10, 120, 20).build());
    }

    private static Text label(Widget w, FeatureConfig c) {
        return Text.literal(w.name() + (c.enabled ? "  §dON" : "  §8OFF"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "VIBECLIENT", width / 2, height / 2 - 88, 0xFFD946EF);
        ctx.drawCenteredTextWithShadow(textRenderer, "YOUR GAME. YOUR VIBE.", width / 2, height / 2 - 75, 0xFFA78BFA);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        try { config.save(); } catch (IOException e) {
            LoggerFactory.getLogger("VIBECLIENT").error("Could not save mod settings", e);
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
