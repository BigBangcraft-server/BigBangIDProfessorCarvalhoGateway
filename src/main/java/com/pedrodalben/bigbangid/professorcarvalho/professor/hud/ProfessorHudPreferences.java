package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ProfessorHudPreferences {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path path;
    private volatile HudPreference defaultPreference;
    private final Map<UUID, HudPreference> values = new ConcurrentHashMap<>();

    public ProfessorHudPreferences(Path root) throws IOException {
        this(root, HudPreference.AUTO);
    }

    public ProfessorHudPreferences(Path root, HudPreference defaultPreference) throws IOException {
        this.defaultPreference = defaultPreference;
        Files.createDirectories(root);
        path = root.resolve("professor-hud-preferences.json");
        if (Files.exists(path)) {
            Map<?, ?> saved = GSON.fromJson(Files.readString(path), Map.class);
            if (saved != null) for (var entry : saved.entrySet()) {
                try {
                    HudPreference value = HudPreference.parse(String.valueOf(entry.getValue()));
                    if (value != null) values.put(UUID.fromString(String.valueOf(entry.getKey())), value);
                } catch (IllegalArgumentException ignored) { }
            }
        }
    }

    public HudPreference get(UUID player) { return values.getOrDefault(player, defaultPreference); }
    public void set(UUID player, HudPreference preference) { values.put(player, preference); }
    public int size() { return values.size(); }
    public int count(HudPreference preference) {
        int count = 0;
        for (HudPreference value : values.values()) if (value == preference) count++;
        return count;
    }
    public void setDefault(HudPreference preference) { defaultPreference = preference; }

    public synchronized void save() throws IOException {
        Map<String, String> serializable = new java.util.HashMap<>();
        values.forEach((uuid, preference) -> serializable.put(uuid.toString(), preference.name()));
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temporary, GSON.toJson(serializable), StandardCharsets.UTF_8);
        try { Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (java.nio.file.AtomicMoveNotSupportedException ignored) { Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING); }
    }
}
