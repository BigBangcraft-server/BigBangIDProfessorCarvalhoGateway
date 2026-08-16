package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.ArrayList;
import java.util.List;

public final class RaidHudProvider {
    public ProfessorHudState state(RaidAlert raid, long revision) {
        String title = switch (raid.status()) {
            case "WON" -> "§6§l🏆 RAID CONCLUÍDA";
            case "LOSS" -> "§c§l✖ RAID ENCERRADA";
            case "IN_BATTLE" -> "§4§l⚔ RAID EM CURSO";
            default -> "§4§l⚔ RAID DETECTADA";
        };
        List<String> lines = new ArrayList<>();
        lines.add("§c§l" + raid.species());
        if (raid.tier() != null && !raid.tier().isBlank()) {
            lines.add("§fTier: §6" + raid.tier());
        }
        lines.add("§fEstado: " + switch (raid.status()) {
            case "WON" -> "§a✓ Vitória";
            case "LOSS" -> "§7Derrota";
            case "IN_BATTLE" -> "§c⚔ Lutando";
            default -> "§a● Disponível";
        });
        if (raid.participants() > 0) {
            lines.add("§fTreinadores: §e" + raid.participants());
        }
        if (raid.world() != null && !raid.world().isBlank()) {
            lines.add("§fMundo: §a" + raid.world());
        }
        return new ProfessorHudState(HudMode.RAID, 100, title, lines, raid.expiresAtMillis(), revision,
                "raid:" + raid.id() + ":" + raid.status());
    }
}
