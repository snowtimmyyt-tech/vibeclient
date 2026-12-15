package dev.vibe.client.fabric;

import dev.vibe.client.core.ConfigManager;
import dev.vibe.client.core.FeatureConfig;
import dev.vibe.client.core.FeatureRegistry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

/** Module browser: search, categories, favorites, recents and a settings panel per module. */
public final class ModMenuScreen extends Screen {
    private static final int W = 400, H = 226, SIDE = 92, ROW = 30;
    private static final int[] THEMES = {0xFF8B5CF6, 0xFFD946EF, 0xFF3B82F6, 0xFF10B981, 0xFFEF4444};
    private static final int[] COLORS = {0xFFD946EF, 0xFF8B5CF6, 0xFFFFFFFF, 0xFF38BDF8, 0xFF34D399, 0xFFFBBF24, 0xFFF87171};

    private final FeatureRegistry<Module> modules;
    private final ConfigManager config;
    private final List<String> tabs = new ArrayList<>(List.of("All", "Favorites", "Recent"));
    private final Map<String, Float> anim = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    String tab = "All", search = "";
    Module selected;
    private boolean binding;
    private String notice = "";
    private int scroll;

    private record Hit(String id, int x, int y, int w, int h, Runnable action) {}

    ModMenuScreen(FeatureRegistry<Module> modules, ConfigManager config) {
        super(Text.literal("VIBECLIENT"));
        this.modules = modules;
        this.config = config;
        for (Module.Category c : Module.Category.values()) tabs.add(c.label);
    }

    int accent() {
        for (Module m : modules.all())
            if (m.id().equals("custom.theme") && config.get(m).enabled) return THEMES[(int) m.option(config.get(m), "theme")];
        return THEMES[0];
    }

    private List<Module> shown() {
        String q = search.toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : modules.all()) {
            FeatureConfig c = config.get(m);
            boolean match = !q.isEmpty()
                    ? (m.name() + " " + m.description()).toLowerCase(Locale.ROOT).contains(q)
                    : switch (tab) {
                        case "All" -> true;
                        case "Favorites" -> c.favorite;
                        case "Recent" -> c.lastUsed > 0;
                        default -> m.category().label.equals(tab);
                    };
            if (match) out.add(m);
        }
        if (q.isEmpty() && tab.equals("Recent"))
            out.sort(Comparator.comparingLong((Module m) -> config.get(m).lastUsed).reversed());
        return out;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        int x = (width - W) / 2, y = (height - H) / 2, accent = accent();
        ctx.fill(0, 0, width, height, 0x90000000);
        ctx.fill(x, y, x + W, y + H, 0xF00D0716);
        ctx.drawBorder(x, y, W, H, withAlpha(accent, 0x70));
        ctx.fill(x + SIDE, y + 1, x + SIDE + 1, y + H - 1, 0x20FFFFFF);
        ctx.drawTextWithShadow(textRenderer, "VIBECLIENT", x + 14, y + 12, accent);

        for (int i = 0; i < tabs.size(); i++) {
            String t = tabs.get(i);
            int ty = y + 34 + i * 20;
            boolean on = search.isEmpty() && selected == null && t.equals(tab);
            if (on) ctx.fill(x + 6, ty, x + SIDE - 6, ty + 17, withAlpha(accent, 0xC0));
            else if (inside(mx, my, x + 6, ty, SIDE - 12, 17)) ctx.fill(x + 6, ty, x + SIDE - 6, ty + 17, 0x20FFFFFF);
            ctx.drawTextWithShadow(textRenderer, t, x + 12, ty + 5, on ? 0xFFFFFFFF : 0xFFC4B5D9);
            hits.add(new Hit("tab:" + t, x + 6, ty, SIDE - 12, 17, () -> {
                tab = t; search = ""; selected = null; scroll = 0; binding = false; notice = "";
            }));
        }

        int px = x + SIDE + 10, pw = W - SIDE - 20;
        if (selected == null) renderList(ctx, mx, my, px, y, pw, accent);
        else renderSettings(ctx, px, y, pw, accent, selected);
    }

    private void renderList(DrawContext ctx, int mx, int my, int px, int y, int pw, int accent) {
        ctx.fill(px, y + 8, px + pw, y + 26, 0x50000000);
        ctx.drawBorder(px, y + 8, pw, 18, search.isEmpty() ? 0x25FFFFFF : withAlpha(accent, 0xA0));
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Type to search..." : search + "_", px + 7, y + 13,
                search.isEmpty() ? 0xFF7C6F99 : 0xFFFFFFFF);

        List<Module> list = shown();
        int top = y + 32, visible = 6;
        scroll = Math.max(0, Math.min(scroll, list.size() - visible));
        if (list.isEmpty())
            ctx.drawTextWithShadow(textRenderer, tab.equals("Favorites") && search.isEmpty() ? "Star a module to see it here" : "No modules here yet", px + 7, top + 10, 0xFF7C6F99);
        for (int i = scroll; i < Math.min(list.size(), scroll + visible); i++) {
            Module m = list.get(i);
            FeatureConfig c = config.get(m);
            int ry = top + (i - scroll) * (ROW + 2);
            boolean hover = inside(mx, my, px, ry, pw, ROW);
            ctx.fill(px, ry, px + pw, ry + ROW, hover ? withAlpha(accent, 0x28) : 0x14FFFFFF);
            ctx.drawTextWithShadow(textRenderer, m.name(), px + 8, ry + 5, c.enabled ? 0xFFFFFFFF : 0xFF9A8FB0);
            String desc = textRenderer.trimToWidth(m.description(), pw - 112);
            ctx.drawText(textRenderer, desc, px + 8, ry + 17, 0xFF7C6F99, false);

            int sx = px + pw - 38, sy = ry + 8;
            float t = anim.getOrDefault(m.id(), c.enabled ? 1f : 0f);
            t += ((c.enabled ? 1f : 0f) - t) * 0.25f;
            anim.put(m.id(), t);
            ctx.fill(sx, sy, sx + 30, sy + 14, 0xFF3A3147);
            ctx.fill(sx, sy, sx + 30, sy + 14, withAlpha(accent, (int) (t * 255)));
            int knob = sx + 2 + Math.round(t * 16);
            ctx.fill(knob, sy + 2, knob + 10, sy + 12, 0xFFFFFFFF);
            hits.add(new Hit("toggle:" + m.id(), sx, sy, 30, 14, () -> {
                c.enabled = !c.enabled;
                c.lastUsed = System.currentTimeMillis();
            }));

            int gx = sx - 48;
            ctx.fill(gx, sy, gx + 42, sy + 14, 0x25FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Edit", gx + 21, sy + 3, 0xFFC4B5D9);
            hits.add(new Hit("edit:" + m.id(), gx, sy, 42, 14, () -> { selected = m; notice = ""; }));

            int fx = gx - 18;
            ctx.drawTextWithShadow(textRenderer, "★", fx + 3, sy + 3, c.favorite ? 0xFFFBBF24 : 0xFF4B4158);
            hits.add(new Hit("star:" + m.id(), fx, sy, 15, 14, () -> c.favorite = !c.favorite));
        }
    }

    private void renderSettings(DrawContext ctx, int px, int y, int pw, int accent, Module m) {
        FeatureConfig c = config.get(m);
        button(ctx, "back", "< Back", px, y + 8, 50, () -> { selected = null; binding = false; notice = ""; });
        ctx.drawTextWithShadow(textRenderer, m.name(), px + 58, y + 12, 0xFFFFFFFF);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(m.description(), pw), px, y + 32, 0xFF9A8FB0, false);
        int ry = y + 48;

        ctx.drawTextWithShadow(textRenderer, m.holdKey() ? "Hold key" : "Toggle key", px, ry + 3, 0xFFC4B5D9);
        String keyLabel = binding ? "Press a key..." : c.key < 0 ? "Not set"
                : InputUtil.Type.KEYSYM.createFromCode(c.key).getLocalizedText().getString();
        button(ctx, "bind", keyLabel, px + 92, ry, 110, () -> { binding = true; notice = "Esc cancels, Delete clears"; });
        ry += 22;

        if (m.text() != null || m.id().equals("visual.crosshair")) {
            ctx.drawTextWithShadow(textRenderer, "Color", px, ry + 3, 0xFFC4B5D9);
            for (int i = 0; i < COLORS.length; i++) {
                int color = COLORS[i], sx = px + 92 + i * 18;
                ctx.fill(sx, ry, sx + 14, ry + 14, color);
                if (color == c.color) ctx.drawBorder(sx - 2, ry - 2, 18, 18, 0xFFFFFFFF);
                hits.add(new Hit("color:" + i, sx, ry, 14, 14, () -> c.color = color));
            }
            ry += 22;
        }
        if (m.text() != null) {
            ry = stepper(ctx, "scale", "Size", c.scale, 0.5, 4, 0.25, px, ry, v -> c.scale = v);
            ry = stepper(ctx, "x", "Position X", c.x, 0, 1, 0.05, px, ry, v -> c.x = v);
            ry = stepper(ctx, "y", "Position Y", c.y, 0, 1, 0.04, px, ry, v -> c.y = v);
        }
        for (Module.Option o : m.options())
            ry = stepper(ctx, o.key(), o.label(), m.option(c, o.key()), o.min(), o.max(), o.step(), px, ry, v -> c.options.put(o.key(), v));

        button(ctx, "reset", "Reset", px, y + H - 24, 50, () -> {
            FeatureConfig d = m.defaults();
            c.x = d.x; c.y = d.y; c.scale = d.scale; c.color = d.color; c.key = d.key; c.options.clear();
            notice = "Reset to defaults";
        });
        ctx.drawText(textRenderer, notice, px + 58, y + H - 20, accent, false);
    }

    private int stepper(DrawContext ctx, String id, String label, double value, double min, double max, double step,
                        int px, int ry, java.util.function.DoubleConsumer set) {
        ctx.drawTextWithShadow(textRenderer, label, px, ry + 3, 0xFFC4B5D9);
        button(ctx, id + "-", "-", px + 92, ry, 20, () -> set.accept(Math.max(min, value - step)));
        ctx.drawCenteredTextWithShadow(textRenderer, String.format(Locale.ROOT, "%.2f", value), px + 147, ry + 3, 0xFFFFFFFF);
        button(ctx, id + "+", "+", px + 182, ry, 20, () -> set.accept(Math.min(max, value + step)));
        return ry + 20;
    }

    private void button(DrawContext ctx, String id, String label, int bx, int by, int bw, Runnable action) {
        ctx.fill(bx, by, bx + bw, by + 16, 0x28FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, label, bx + bw / 2, by + 4, 0xFFF5F3FF);
        hits.add(new Hit(id, bx, by, bw, 16, action));
    }

    private static int withAlpha(int color, int alpha) { return (color & 0xFFFFFF) | (alpha << 24); }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Center of a clickable element from the last frame, used by the in-game self-test. */
    int[] centerOf(String id) {
        for (Hit h : hits) if (h.id.equals(id)) return new int[]{h.x + h.w / 2, h.y + h.h / 2};
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (Hit h : List.copyOf(hits)) {
            if (inside(mx, my, h.x, h.y, h.w, h.h)) {
                h.action.run();
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (selected == null) scroll -= (int) Math.signum(vertical);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (selected == null && !binding && chr >= ' ' && search.length() < 32) {
            search += chr; scroll = 0; return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding && selected != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) { binding = false; notice = ""; return true; }
            if (keyCode == GLFW.GLFW_KEY_DELETE) { config.get(selected).key = -1; binding = false; notice = ""; return true; }
            if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { notice = "Right Shift opens this menu"; return true; }
            for (Module other : modules.all())
                if (other != selected && config.get(other).key == keyCode) { notice = "Already used by " + other.name(); return true; }
            config.get(selected).key = keyCode;
            binding = false; notice = "";
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        try { config.save(); } catch (IOException e) {
            LoggerFactory.getLogger("VIBECLIENT").error("Could not save module settings", e);
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
