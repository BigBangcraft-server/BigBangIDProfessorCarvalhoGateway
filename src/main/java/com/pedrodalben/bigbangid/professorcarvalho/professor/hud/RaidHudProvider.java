package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.ArrayList;
import java.util.List;

public final class RaidHudProvider {
    public ProfessorHudState state(RaidAlert raid, long revision) {
        String title = switch (raid.status()) {
            case "WON" -> "§6§l🏆 RAID CONCLUÍDA";
            case "LOSS" -> "§c§l✖ RAID ENCERRADA";
            case "IN_BATTLE" -> "§4§l⚔ RAID EM CURSO";
            default -> "§4§l⚔ RAID LENDÁRIA";
        };

        List<String> lines = new ArrayList<>();
        lines.add("§c§l" + raid.species() + (raid.tier() != null ? " §6" + stars(raid.tier()) : ""));

        if (raid.tier() != null && !raid.tier().isBlank()) {
            lines.add("§fTier: §6" + raid.tier());
        }

        String statusText = switch (raid.status()) {
            case "WON" -> "§a✓ Vitória";
            case "LOSS" -> "§7Derrota";
            case "IN_BATTLE" -> "§c⚔ Batalhando";
            default -> "§a● Aguardando";
        };
        lines.add("§fEstado: " + statusText);

        if (raid.participants() > 0) {
            lines.add("§fTreinadores: §e" + raid.participants());
        }

        if (raid.hpPercent() != null && "IN_BATTLE".equals(raid.status())) {
            lines.add("§fBoss: " + renderHpBar(raid.hpPercent()) + " §f" + raid.hpPercent() + "%");
        }

        if (raid.world() != null && !raid.world().isBlank()) {
            lines.add("§fMundo: §a" + raid.world());
        }

        return new ProfessorHudState(HudMode.RAID, 100, title, lines, raid.expiresAtMillis(), revision,
                "raid:" + raid.id() + ":" + raid.status());
    }

    private static String stars(String tier) {
        return switch (tier.toUpperCase()) {
            case "SIX_STAR", "6" -> "★★★★★★";
            case "FIVE_STAR", "5" -> "★★★★★";
            case "FOUR_STAR", "4" -> "★★★★";
            case "THREE_STAR", "3" -> "★★★";
            default -> "★";
        };
    }

    private static String renderHpBar(int hpPercent) {
        int width = 8;
        int filled = Math.min(width, Math.max(0, (int) Math.round((hpPercent / 100.0) * width)));
        StringBuilder sb = new StringBuilder("§c");
        for (int i = 0; i < filled; i++) sb.append("█");
        sb.append("§7");
        for (int i = filled; i < width; i++) sb.append("░");
        return sb.toString();
    }
}
