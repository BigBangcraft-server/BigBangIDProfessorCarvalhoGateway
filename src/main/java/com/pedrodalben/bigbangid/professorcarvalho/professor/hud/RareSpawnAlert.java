package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.time.Instant;
import java.util.UUID;

public record RareSpawnAlert(
        UUID id,
        String species,
        String status,
        boolean shiny,
        boolean legendary,
        boolean mythical,
        String world,
        String biome,
        boolean regionSignal,
        Instant spawnedAt,
        String capturedBy,
        long resultExpiresAtMillis,
        Double posX,
        Double posY,
        Double posZ
) {
    public RareSpawnAlert(UUID id, String species, String status, boolean shiny, boolean legendary, boolean mythical,
                          String world, String biome, boolean regionSignal, Instant spawnedAt, String capturedBy) {
        this(id, species, status, shiny, legendary, mythical, world, biome, regionSignal, spawnedAt, capturedBy, 0, null, null, null);
    }

    public RareSpawnAlert(UUID id, String species, String status, boolean shiny, boolean legendary, boolean mythical,
                          String world, String biome, boolean regionSignal, Instant spawnedAt, String capturedBy,
                          long resultExpiresAtMillis) {
        this(id, species, status, shiny, legendary, mythical, world, biome, regionSignal, spawnedAt, capturedBy, resultExpiresAtMillis, null, null, null);
    }

    public int importance() {
        if (mythical || legendary) return 4;
        if (shiny) return 3;
        return 2;
    }

    public boolean terminal() {
        return switch (status) {
            case "CAPTURED", "DEFEATED", "DESPAWNED", "REMOVED" -> true;
            default -> false;
        };
    }

    public boolean visible(long now) {
        return !terminal() || resultExpiresAtMillis <= 0 || resultExpiresAtMillis > now;
    }

    public boolean hasPosition() {
        return posX != null && posY != null && posZ != null;
    }
}
