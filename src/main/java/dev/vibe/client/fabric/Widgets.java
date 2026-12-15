package dev.vibe.client.fabric;

import dev.vibe.client.core.FeatureRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.function.Function;

final class Widgets {
    private static final Clicks LEFT = new Clicks(), RIGHT = new Clicks();

    /** Called once per frame so CPS keeps counting. */
    static void sample(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        boolean playing = mc.currentScreen == null;
        LEFT.update(playing && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        RIGHT.update(playing && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    static void registerAll(FeatureRegistry<Widget> r) {
        add(r, "hud.fps", "HUD", "FPS", "Frames per second", 0.01, 0.01, true, mc -> mc.getCurrentFps() + " FPS");
        add(r, "hud.coords", "HUD", "Coordinates", "Your XYZ position", 0.01, 0.05, true, mc ->
                "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        add(r, "hud.clock", "HUD", "Clock", "Your local time", 0.01, 0.09, true, mc ->
                LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")));
        add(r, "hud.memory", "HUD", "Memory", "RAM in use", 0.01, 0.13, true, mc -> {
            Runtime rt = Runtime.getRuntime();
            return "RAM " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + " / " + (rt.maxMemory() >> 20) + " MB";
        });
        add(r, "hud.direction", "HUD", "Direction", "Which way you face", 0.01, 0.17, false, mc ->
                "Facing " + mc.player.getHorizontalFacing().asString());
        add(r, "hud.server", "HUD", "Server", "Server address", 0.01, 0.21, false, mc ->
                mc.getCurrentServerEntry() == null ? "Singleplayer" : mc.getCurrentServerEntry().address);

        add(r, "pvp.cps", "PvP", "CPS", "Left | right clicks per second", 0.01, 0.27, false, mc ->
                LEFT.count() + " | " + RIGHT.count() + " CPS");
        add(r, "pvp.keys", "PvP", "Keystrokes", "Movement keys held", 0.01, 0.31, false, mc ->
                key(mc.options.forwardKey.isPressed(), "W") + key(mc.options.leftKey.isPressed(), "A")
                + key(mc.options.backKey.isPressed(), "S") + key(mc.options.rightKey.isPressed(), "D")
                + key(mc.options.jumpKey.isPressed(), "SPACE"));
        add(r, "pvp.ping", "PvP", "Ping", "Latency to the server", 0.01, 0.35, false, mc -> {
            PlayerListEntry e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return (e == null ? 0 : e.getLatency()) + " ms";
        });
        add(r, "pvp.armor", "PvP", "Armor", "Durability of each piece", 0.01, 0.39, false, mc -> {
            StringBuilder s = new StringBuilder("Armor");
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack i = mc.player.getEquippedStack(slot);
                s.append(' ').append(i.isDamageable() ? percent(i) : "-");
            }
            return s.toString();
        });
        add(r, "pvp.potions", "PvP", "Potions", "Active effects and timers", 0.01, 0.43, false, mc -> {
            StringBuilder s = new StringBuilder();
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                if (!s.isEmpty()) s.append(", ");
                s.append(Text.translatable(e.getTranslationKey()).getString()).append(' ');
                int sec = e.getDuration() / 20;
                s.append(e.isInfinite() ? "∞" : String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60));
            }
            return s.toString();
        });

        add(r, "survival.biome", "Survival", "Biome", "The biome you are in", 0.01, 0.49, false, mc ->
                mc.world.getBiome(mc.player.getBlockPos()).getKey()
                        .map(k -> Text.translatable(k.getValue().toTranslationKey("biome")).getString()).orElse("Unknown biome"));
        add(r, "survival.day", "Survival", "Day counter", "Days passed in the world", 0.01, 0.53, false, mc ->
                "Day " + (mc.world.getTimeOfDay() / 24000 + 1));
        add(r, "survival.tool", "Survival", "Tool durability", "Durability of the held item", 0.01, 0.57, false, mc -> {
            ItemStack i = mc.player.getMainHandStack();
            return i.isDamageable() ? (i.getMaxDamage() - i.getDamage()) + " / " + i.getMaxDamage() : "";
        });
        add(r, "survival.speed", "Survival", "Speed", "Blocks per second", 0.01, 0.61, false, mc -> {
            double dx = mc.player.getX() - mc.player.prevX, dz = mc.player.getZ() - mc.player.prevZ;
            return String.format(Locale.ROOT, "%.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20);
        });
    }

    private static void add(FeatureRegistry<Widget> r, String id, String category, String name, String description,
                            double x, double y, boolean on, Function<MinecraftClient, String> text) {
        r.register(new Widget(id, category, name, description, x, y, on,
                mc -> mc.player == null || mc.world == null ? "" : text.apply(mc)));
    }

    private static String key(boolean down, String label) {
        return (down ? "§d" : "§7") + label + "§r ";
    }

    private static String percent(ItemStack i) {
        return (100 * (i.getMaxDamage() - i.getDamage()) / i.getMaxDamage()) + "%";
    }

    private static final class Clicks {
        private final ArrayDeque<Long> times = new ArrayDeque<>();
        private boolean was;
        void update(boolean down) {
            if (down && !was) times.add(System.currentTimeMillis());
            was = down;
            count();
        }
        int count() {
            long cutoff = System.currentTimeMillis() - 1000;
            while (!times.isEmpty() && times.peekFirst() < cutoff) times.removeFirst();
            return times.size();
        }
    }
}
