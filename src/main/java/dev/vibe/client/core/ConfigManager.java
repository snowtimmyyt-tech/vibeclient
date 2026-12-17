package dev.vibe.client.core;

import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** JSON config with atomic-where-supported saves and recovery from corrupt files. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
            .serializeSpecialFloatingPointValues().create();
    public static final List<String> PROFILES = List.of("Default", "PvP", "Survival", "BedWars", "SkyWars");
    private final Path base;
    private Path file;
    private String profile = "Default";
    private final Map<String, FeatureConfig> configs = new TreeMap<>();

    public ConfigManager(Path file) { this.base = file; this.file = file; }

    public static final int MAX_CUSTOM = 20;
    private final List<String> custom = new ArrayList<>();

    public String profile() { return profile; }

    /** Built-in profiles first, then the ones the player made. */
    public List<String> profiles() {
        List<String> all = new ArrayList<>(PROFILES);
        all.addAll(custom);
        return all;
    }

    private Path index() { return base.resolveSibling("profiles.txt"); }

    private Path pathFor(String name) {
        if (name.equals("Default")) return base;
        String slug = name.toLowerCase(Locale.ROOT);
        return base.resolveSibling(PROFILES.contains(name) ? "features-" + slug + ".json"
                : "features-custom-" + slug.replace(' ', '_') + ".json");
    }

    /** Reads the player's profile list and reopens the profile they last used. Call before load(). */
    public void restore() throws IOException {
        if (!Files.exists(index())) return;
        String active = "Default";
        custom.clear();
        for (String line : Files.readAllLines(index(), StandardCharsets.UTF_8)) {
            if (line.startsWith("active=")) active = line.substring(7);
            else if (problem(line, null) == null) custom.add(line);
        }
        if (profiles().contains(active) && Files.exists(pathFor(active))) {
            profile = active;
            file = pathFor(active);
        }
    }

    private void saveIndex() throws IOException {
        List<String> lines = new ArrayList<>(List.of("active=" + profile));
        lines.addAll(custom);
        Files.createDirectories(index().toAbsolutePath().getParent());
        Files.write(index(), lines, StandardCharsets.UTF_8);
    }

    /** Why this can't be a new profile name, or null if it can. ignoring is the profile being renamed. */
    public String problem(String name, String ignoring) {
        if (!name.matches("[A-Za-z0-9](?:[A-Za-z0-9 -]{0,14}[A-Za-z0-9])?")) return "Use 1-16 letters or numbers";
        for (String other : profiles())
            if (other.equalsIgnoreCase(name) && !other.equals(ignoring)) return "That name is taken";
        if (ignoring == null && custom.size() >= MAX_CUSTOM) return "Profile limit reached";
        return null;
    }

    /** Makes a new profile as a copy of the current one and switches to it. */
    public void create(String name) throws IOException {
        String problem = problem(name, null);
        if (problem != null) throw new IllegalArgumentException(problem);
        save();
        Files.copy(file, pathFor(name), StandardCopyOption.REPLACE_EXISTING);
        custom.add(name);
        switchTo(name);
    }

    public void rename(String from, String to) throws IOException {
        if (!custom.contains(from)) throw new IllegalArgumentException("Built-in profiles can't be renamed");
        String problem = problem(to, from);
        if (problem != null) throw new IllegalArgumentException(problem);
        Path src = pathFor(from), dst = pathFor(to);
        if (!src.equals(dst) && Files.exists(src)) Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
        custom.set(custom.indexOf(from), to);
        if (profile.equals(from)) { profile = to; file = dst; }
        saveIndex();
    }

    /** Removes a profile the player made. Its settings file is kept as .deleted so it can be recovered. */
    public void delete(String name) throws IOException {
        if (!custom.contains(name)) throw new IllegalArgumentException("Built-in profiles can't be deleted");
        if (profile.equals(name)) switchTo("Default");
        Path path = pathFor(name);
        if (Files.exists(path))
            Files.move(path, path.resolveSibling(path.getFileName() + ".deleted"), StandardCopyOption.REPLACE_EXISTING);
        custom.remove(name);
        saveIndex();
    }

    /** Saves the current profile, then loads another. A new profile starts as a copy of the current one. */
    public void switchTo(String name) throws IOException {
        if (!profiles().contains(name)) throw new IllegalArgumentException("Unknown profile: " + name);
        save();
        Path next = pathFor(name);
        if (!Files.exists(next)) Files.copy(file, next);
        file = next;
        profile = name;
        saveIndex();
        load();
    }

    public void load() throws IOException {
        configs.clear();
        if (!Files.exists(file)) return;
        String text = Files.readString(file, StandardCharsets.UTF_8);
        JsonObject root;
        try {
            root = JsonParser.parseString(text).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis()));
            return;
        }
        for (var entry : root.entrySet()) {
            try {
                FeatureConfig c = GSON.fromJson(entry.getValue(), FeatureConfig.class);
                if (c != null) configs.put(entry.getKey(), c.validate());
            } catch (JsonParseException | NumberFormatException e) {
                // One bad entry falls back to its defaults; keep a copy of the original.
                Files.copy(file, file.resolveSibling(file.getFileName() + ".invalid"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    public FeatureConfig get(Feature f) {
        return configs.computeIfAbsent(f.id(), id -> f.defaults().validate());
    }

    public void save() throws IOException {
        Path dir = file.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        if (Files.exists(file))
            Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        Path tmp = Files.createTempFile(dir, "vibe", ".tmp");
        Files.writeString(tmp, GSON.toJson(configs), StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
