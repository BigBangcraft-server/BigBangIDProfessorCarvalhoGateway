package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

final class ProfessorHudChatRenderer {
    private ProfessorHudChatRenderer() {}

    static String rareSpawned(RareSpawnAlert alert) {
        return "Professor Carvalho: presença rara detectada — " + alert.species() + ". Acompanhe pelo Radar.";
    }

    static String rareResult(RareSpawnAlert alert) {
        return "Professor Carvalho: sinal de " + alert.species() + " encerrado — " + rareStatus(alert.status()) + ".";
    }

    static String raidStarted(RaidAlert raid) {
        return "Professor Carvalho: Raid detectada — " + raid.species() + ".";
    }

    static String raidResult(RaidAlert raid) {
        return "Professor Carvalho: Raid encerrada — " + raidStatus(raid.status()) + ".";
    }

    private static String rareStatus(String status) {
        return switch (status) {
            case "CAPTURED" -> "capturado";
            case "DEFEATED" -> "derrotado";
            case "DESPAWNED" -> "desapareceu";
            case "REMOVED" -> "removido";
            default -> status;
        };
    }

    private static String raidStatus(String status) { return "WON".equals(status) ? "vitória" : "derrota"; }
}
