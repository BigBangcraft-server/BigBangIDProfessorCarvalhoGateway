package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.ArrayList;
import java.util.List;

public final class ProfessorContextEngine {

    public ProfessorHudState evaluate(
            HudProfile profile,
            HudPreference preference,
            PlayerAlertPreferences alertPrefs,
            RaidAlert raid,
            RareSpawnAlert rare,
            int otherRare,
            String announcement,
            long announcementExpiresAt,
            MilestoneAlert milestone,
            long now,
            long resultMillis,
            long revision,
            boolean showResearch,
            boolean showPokedex,
            boolean showAchievements,
            RaidHudProvider raidProvider,
            RareSpawnHudProvider rareProvider,
            NormalHudProvider normalProvider
    ) {
        if (preference == HudPreference.OFF) {
            return ProfessorHudState.empty(revision);
        }

        // 1. Raid Dens (Priority 100)
        if (raid != null) {
            return raidProvider.state(raid, revision);
        }

        // 2. Spawn Raro / Watchlist / Shiny (Priority 80)
        if (rare != null && (alertPrefs == null || alertPrefs.matches(rare))) {
            return rareProvider.state(rare, otherRare, now, resultMillis, revision);
        }

        // 3. Milestone recente (Priority 70 - 5 a 8s popup)
        if (milestone != null && (now - milestone.achievedAtMillis() < Math.max(5000, resultMillis))) {
            List<String> lines = new ArrayList<>();
            lines.add("§f" + milestone.subtitle());
            lines.add("");
            lines.add("§7Uma nova marca foi");
            lines.add("§7registrada na jornada.");
            lines.add("");
            lines.add("§aProfessor Carvalho");
            return new ProfessorHudState(HudMode.ANNOUNCEMENT, 70, "§6§l★ MARCO HISTÓRICO", lines,
                    milestone.achievedAtMillis() + resultMillis, revision, "milestone:" + milestone.id());
        }

        // 4. Anúncio curto (Priority 60)
        if (announcement != null && !announcement.isBlank() && announcementExpiresAt > now) {
            return new ProfessorHudState(HudMode.ANNOUNCEMENT, 60, "§2§lPROF. CARVALHO",
                    List.of("§f" + announcement), announcementExpiresAt, revision, "announcement");
        }

        if (preference == HudPreference.EVENTS_ONLY) {
            return ProfessorHudState.empty(revision);
        }

        // 5. Conquista "QUASE LÁ!" (Priority 50) - Se houver dados de progresso perto de completar (80%+)
        if (showAchievements && profile != null && profile.available() && profile.achievementsTotal() > 0) {
            int unlocked = profile.achievementsUnlocked();
            int total = profile.achievementsTotal();
            if (unlocked < total && (total - unlocked == 1 || (double) unlocked / total >= 0.8)) {
                List<String> lines = new ArrayList<>();
                lines.add("§7BigMonCraft");
                lines.add("§fPróximo objetivo:");
                lines.add(renderProgressBar(unlocked, total));
                lines.add("§e" + unlocked + " §7/ §e" + total + " conquistas");
                if (showPokedex && profile.pokedexCaught() > 0) {
                    lines.add("§f📖 Pokédex: §a" + profile.pokedexCaught() + (profile.pokedexTotal() > 0 ? "§7/§a" + profile.pokedexTotal() : ""));
                }
                return new ProfessorHudState(HudMode.RESEARCH, 50, "§e§l🏆 QUASE LÁ!", lines, 0, revision, "near_achievement");
            }
        }

        // 6. Pesquisa ou Normal
        boolean research = preference == HudPreference.AUTO && showResearch;
        return normalProvider.state(profile, research, preference == HudPreference.COMPACT, showPokedex, showAchievements, revision);
    }

    public static String renderProgressBar(int current, int total) {
        if (total <= 0) return "§7░░░░░░░░░░";
        int width = 10;
        int filled = Math.min(width, Math.max(0, (int) Math.round(((double) current / total) * width)));
        StringBuilder sb = new StringBuilder("§a");
        for (int i = 0; i < filled; i++) sb.append("█");
        sb.append("§7");
        for (int i = filled; i < width; i++) sb.append("░");
        return sb.toString();
    }
}
