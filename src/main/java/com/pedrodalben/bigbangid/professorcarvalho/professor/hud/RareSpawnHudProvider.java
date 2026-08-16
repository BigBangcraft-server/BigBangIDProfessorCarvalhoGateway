package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class RareSpawnHudProvider {
    public ProfessorHudState state(RareSpawnAlert alert, int otherAlerts, long resultMillis, long revision) {
        return state(alert, otherAlerts, System.currentTimeMillis(), resultMillis, revision);
    }

    public ProfessorHudState state(RareSpawnAlert alert, int otherAlerts, long now, long resultMillis, long revision) {
        String title = switch (alert.status()) {
            case "CAPTURED" -> "§a§l✓ CAPTURADO";
            case "DEFEATED" -> "§c§l✖ DERROTADO";
            case "DESPAWNED", "REMOVED" -> "§7§l📡 SINAL PERDIDO";
            default -> alert.shiny() ? "§d§l✨ SHINY DETECTADO" : "§c§l⚠ ALERTA DO RADAR";
        };
        String statusText = switch (alert.status()) {
            case "IN_BATTLE" -> "§6⚔ Em batalha";
            case "CAPTURED" -> "§a✓ CAPTURADO";
            case "DEFEATED" -> "§c✖ DERROTADO";
            case "DESPAWNED", "REMOVED" -> "§7SINAL PERDIDO";
            default -> "§a● Disponível";
        };
        List<String> lines = new ArrayList<>();
        lines.add((alert.shiny() ? "§d§l" : "§6§l") + alert.species());
        lines.add("§fEstado: " + statusText);
        if (alert.capturedBy() != null && !alert.capturedBy().isBlank())
            lines.add("§fTreinador: §a" + alert.capturedBy());
        if (alert.world() != null && !alert.world().isBlank())
            lines.add("§fMundo: §a" + alert.world());
        if (alert.biome() != null && !alert.biome().isBlank())
            lines.add("§fBioma: §a" + alert.biome());
        if (alert.regionSignal())
            lines.add("§fSinal: §e" + signal(alert.importance()));
        if (alert.spawnedAt() != null)
            lines.add("§f" + (alert.terminal() ? "Tempo ativo: " : "Detectado há: ") + "§e" + elapsed(alert.spawnedAt(), now));
        if (otherAlerts > 0)
            lines.add("§fOutras detecções: §e" + otherAlerts);

        long expires = alert.terminal() ? alert.resultExpiresAtMillis() : 0;
        String key = "rare:" + alert.id() + ":" + alert.status();
        return new ProfessorHudState(HudMode.RARE_SPAWN, 80, title, lines, expires, revision, key);
    }

    private static String signal(int importance) {
        return importance >= 4 ? "■■■■■■■□" : importance == 3 ? "■■■■■■□□" : "■■■■□□□□";
    }

    private static String elapsed(Instant startedAt, long now) {
        long seconds = Math.max(0, Duration.between(startedAt, Instant.ofEpochMilli(now)).getSeconds());
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}
