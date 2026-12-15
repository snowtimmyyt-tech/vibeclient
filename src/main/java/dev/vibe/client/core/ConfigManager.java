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
    private final Path file;
    private final Map<String, FeatureConfig> configs = new TreeMap<>();

    public ConfigManager(Path file) { this.file = file; }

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
