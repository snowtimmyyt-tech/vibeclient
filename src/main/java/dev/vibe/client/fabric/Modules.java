package dev.vibe.client.fabric;

import dev.vibe.client.core.FeatureRegistry;
import dev.vibe.client.fabric.Module.Category;
import dev.vibe.client.fabric.Module.Option;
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
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

final class Modules {
    private static final Clicks LEFT = new Clicks(), RIGHT = new Clicks();

    static void sample(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        boolean playing = mc.currentScreen == null;
        LEFT.update(playing && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        RIGHT.update(playing && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    // IDs from 0.4 are unchanged so existing users keep their settings.
    static void registerAll(FeatureRegistry<Module> r) {
        hud(r, "hud.fps", Category.HUD, "FPS", "Frames per second", 0.01, 0.01, true, mc -> mc.getCurrentFps() + " FPS");
        hud(r, "hud.coords", Category.HUD, "Coordinates", "Your XYZ position", 0.01, 0.05, true, mc ->
                "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        hud(r, "hud.clock", Category.HUD, "Clock", "Your local time", 0.01, 0.09, true, mc ->
                LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")));
        hud(r, "hud.memory", Category.HUD, "Memory", "RAM Minecraft is using", 0.01, 0.13, true, mc -> {
            Runtime rt = Runtime.getRuntime();
            return "RAM " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + " / " + (rt.maxMemory() >> 20) + " MB";
        });
        hud(r, "hud.direction", Category.HUD, "Direction", "Which way you are facing", 0.01, 0.17, false, mc ->
                "Facing " + mc.player.getHorizontalFacing().asString());
        hud(r, "survival.biome", Category.HUD, "Biome", "The biome you are standing in", 0.01, 0.21, false, mc ->
                mc.world.getBiome(mc.player.getBlockPos()).getKey()
                        .map(k -> Text.translatable(k.getValue().toTranslationKey("biome")).getString()).orElse("Unknown biome"));
        hud(r, "survival.day", Category.HUD, "Day counter", "Days passed in this world", 0.01, 0.25, false, mc ->
                "Day " + (mc.world.getTimeOfDay() / 24000 + 1));
        hud(r, "survival.speed", Category.HUD, "Speed", "Your speed in blocks per second", 0.01, 0.29, false, mc -> {
            double dx = mc.player.getX() - mc.player.prevX, dz = mc.player.getZ() - mc.player.prevZ;
            return String.format(Locale.ROOT, "%.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20);
        });

        hud(r, "pvp.cps", Category.PVP, "CPS", "Left and right clicks per second", 0.01, 0.35, false, mc ->
                LEFT.count() + " | " + RIGHT.count() + " CPS");
        hud(r, "pvp.keys", Category.PVP, "Keystrokes", "Shows which movement keys are held", 0.01, 0.39, false, mc ->
                key(mc.options.forwardKey.isPressed(), "W") + key(mc.options.leftKey.isPressed(), "A")
                + key(mc.options.backKey.isPressed(), "S") + key(mc.options.rightKey.isPressed(), "D")
                + key(mc.options.jumpKey.isPressed(), "SPACE"));
        hud(r, "pvp.armor", Category.PVP, "Armor", "Durability of each armor piece", 0.01, 0.43, false, mc -> {
            StringBuilder s = new StringBuilder("Armor");
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack i = mc.player.getEquippedStack(slot);
                s.append(' ').append(i.isDamageable() ? (100 * (i.getMaxDamage() - i.getDamage()) / i.getMaxDamage()) + "%" : "-");
            }
            return s.toString();
        });
        hud(r, "pvp.potions", Category.PVP, "Potions", "Active effects and time left", 0.01, 0.47, false, mc -> {
            StringBuilder s = new StringBuilder();
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                if (!s.isEmpty()) s.append(", ");
                s.append(Text.translatable(e.getTranslationKey()).getString()).append(' ');
                int sec = e.getDuration() / 20;
                s.append(e.isInfinite() ? "∞" : String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60));
            }
            return s.toString();
        });
        hud(r, "survival.tool", Category.PVP, "Item durability", "Durability of the item in your hand", 0.01, 0.51, false, mc -> {
            ItemStack i = mc.player.getMainHandStack();
            return i.isDamageable() ? (i.getMaxDamage() - i.getDamage()) + " / " + i.getMaxDamage() : "";
        });

        add(r, "visual.zoom", Category.VISUAL, "Zoom", "Hold the key to zoom in", 0, 0, true, GLFW.GLFW_KEY_C, true,
                List.of(new Option("factor", "Zoom amount", 2, 10, 1, 4)), null);
        add(r, "visual.crosshair", Category.VISUAL, "Crosshair dot", "Adds a colored dot to your crosshair", 0, 0, false, -1, false,
                List.of(new Option("size", "Dot size", 1, 6, 1, 2)), null);

        add(r, "visual.blood", Category.VISUAL, "Blood", "Red particles when something you hit takes damage", 0, 0, false, -1, false,
                List.of(new Option("amount", "Amount", 5, 60, 5, 20)), null);
        add(r, "visual.killfx", Category.VISUAL, "Kill effects", "Burst when you kill (0 fire, 1 hearts, 2 totem, 3 soul fire)", 0, 0, false, -1, false,
                List.of(new Option("style", "Style", 0, 3, 1, 0)), null);

        hud(r, "hud.server", Category.MULTIPLAYER, "Server address", "The server you are connected to", 0.01, 0.57, false, mc ->
                mc.getCurrentServerEntry() == null ? "Singleplayer" : mc.getCurrentServerEntry().address);
        hud(r, "pvp.ping", Category.MULTIPLAYER, "Ping", "Your latency to the server", 0.01, 0.61, false, mc -> {
            PlayerListEntry e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return (e == null ? 0 : e.getLatency()) + " ms";
        });
        hud(r, "multiplayer.players", Category.MULTIPLAYER, "Player count", "How many players are online", 0.01, 0.65, false, mc ->
                mc.getNetworkHandler() == null ? "" : mc.getNetworkHandler().getPlayerList().size() + " online");

        add(r, "chat.mention", Category.CHAT, "Mention alert", "Plays a ding when someone says your name in chat", 0, 0, false, -1, false,
                List.of(new Option("pitch", "Ding pitch", 0.5, 2, 0.25, 1)), null);
        add(r, "chat.counter", Category.CHAT, "Unread counter", "Counts chat messages since you last opened chat", 0.01, 0.71, false, -1, false,
                List.of(), mc -> ChatState.unread + " new messages");

        add(r, "custom.theme", Category.CUSTOM, "Menu theme", "Accent color of this menu (0 violet, 1 magenta, 2 blue, 3 green, 4 red)", 0, 0, true, -1, false,
                List.of(new Option("theme", "Theme", 0, 4, 1, 0)), null);
        add(r, "custom.watermark", Category.CUSTOM, "Watermark", "Shows the VIBECLIENT name on screen", 0.82, 0.01, false, -1, false,
                List.of(), mc -> "VIBECLIENT");
    }

    private static void hud(FeatureRegistry<Module> r, String id, Category cat, String name, String desc,
                            double x, double y, boolean on, Function<MinecraftClient, String> text) {
        add(r, id, cat, name, desc, x, y, on, -1, false, List.of(), text);
    }

    private static void add(FeatureRegistry<Module> r, String id, Category cat, String name, String desc,
                            double x, double y, boolean on, int key, boolean hold, List<Option> options,
                            Function<MinecraftClient, String> text) {
        r.register(new Module(id, cat, name, desc, x, y, on, key, hold, options,
                text == null ? null : mc -> mc.player == null || mc.world == null ? "" : text.apply(mc)));
    }

    private static String key(boolean down, String label) {
        return (down ? "§d" : "§7") + label + "§r ";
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
