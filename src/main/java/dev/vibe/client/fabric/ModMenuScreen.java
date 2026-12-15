package dev.vibe.client.fabric;

import dev.vibe.client.core.ConfigManager;
import dev.vibe.client.core.FeatureConfig;
import dev.vibe.client.core.FeatureRegistry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public final class ModMenuScreen extends Screen {
    private static final List<String> TABS = List.of("HUD", "PvP", "Survival");
    private static final int W = 312, H = 208, CARD_W = 96, CARD_H = 66, GAP = 6;
    private static String tab = "HUD";
    private final FeatureRegistry<Widget> widgets;
    private final ConfigManager config;

    ModMenuScreen(FeatureRegistry<Widget> widgets, ConfigManager config) {
        super(Text.literal("VIBECLIENT"));
        this.widgets = widgets;
        this.config = config;
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private List<Widget> shown() {
        return widgets.all().stream().filter(w -> w.category().equals(tab)).toList();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int x = left(), y = top();
        ctx.fill(0, 0, width, height, 0x80000000);
        panel(ctx, x, y, W, H, 0xE60D0716, 0x60A78BFA);
        ctx.drawTextWithShadow(textRenderer, "VIBE§dCLIENT", x + 12, y + 10, 0xFFF5F3FF);
        String hint = "Right Shift to close";
        ctx.drawText(textRenderer, hint, x + W - 12 - textRenderer.getWidth(hint), y + 10, 0xFF7C6F99, false);

        for (int i = 0; i < TABS.size(); i++) {
            int tx = x + 9 + i * 100;
            boolean on = TABS.get(i).equals(tab);
            if (on) ctx.fillGradient(tx, y + 27, tx + 94, y + 45, 0xFF7C3AED, 0xFFC026D3);
            else ctx.fill(tx, y + 27, tx + 94, y + 45, inside(mx, my, tx, y + 27, 94, 18) ? 0x30FFFFFF : 0x14FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, TABS.get(i), tx + 47, y + 32, 0xFFF5F3FF);
        }

        List<Widget> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Widget w = list.get(i);
            FeatureConfig c = config.get(w);
            int cx = x + 6 + GAP / 2 + (i % 3) * (CARD_W + GAP), cy = y + 54 + (i / 3) * (CARD_H + GAP);
            boolean hover = inside(mx, my, cx, cy, CARD_W, CARD_H);
            panel(ctx, cx, cy, CARD_W, CARD_H, hover ? 0x40A855F7 : 0x20FFFFFF, c.enabled ? 0xA0D946EF : 0x25FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, w.name(), cx + CARD_W / 2, cy + 12, c.enabled ? 0xFFFFFFFF : 0xFF9A8FB0);
            int sx = cx + CARD_W / 2 - 15, sy = cy + 36;
            if (c.enabled) ctx.fillGradient(sx, sy, sx + 30, sy + 14, 0xFF7C3AED, 0xFFD946EF);
            else ctx.fill(sx, sy, sx + 30, sy + 14, 0xFF3A3147);
            int knob = c.enabled ? sx + 18 : sx + 2;
            ctx.fill(knob, sy + 2, knob + 10, sy + 12, 0xFFFFFFFF);
            if (hover) ctx.drawCenteredTextWithShadow(textRenderer, w.description(), width / 2, y + H + 8, 0xFFE9D5FF);
        }
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h, int fill, int border) {
        ctx.fill(x, y, x + w, y + h, fill);
        ctx.drawBorder(x, y, w, h, border);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int x = left(), y = top();
        for (int i = 0; i < TABS.size(); i++) {
            if (inside(mx, my, x + 9 + i * 100, y + 27, 94, 18)) { tab = TABS.get(i); click(); return true; }
        }
        List<Widget> list = shown();
        for (int i = 0; i < list.size(); i++) {
            int cx = x + 6 + GAP / 2 + (i % 3) * (CARD_W + GAP), cy = y + 54 + (i / 3) * (CARD_H + GAP);
            if (inside(mx, my, cx, cy, CARD_W, CARD_H)) {
                FeatureConfig c = config.get(list.get(i));
                c.enabled = !c.enabled;
                click();
                return true;
            }
        }
        return false;
    }

    private void click() {
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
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
