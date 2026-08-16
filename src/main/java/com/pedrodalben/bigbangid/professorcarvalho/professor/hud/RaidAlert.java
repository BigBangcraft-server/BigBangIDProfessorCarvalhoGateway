package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.time.Instant;
import java.util.UUID;

public record RaidAlert(
        UUID id,
        String species,
        String tier,
        String status,
        int participants,
        String world,
        Instant startedAt,
        long expiresAtMillis,
        Integer hpPercent
) {
    public RaidAlert(UUID id, String species, String tier, String status, int participants, String world, Instant startedAt, long expiresAtMillis) {
        this(id, species, tier, status, participants, world, startedAt, expiresAtMillis, null);
    }

    public boolean terminal(long now) {
        return expiresAtMillis > 0 && expiresAtMillis <= now;
    }
}
