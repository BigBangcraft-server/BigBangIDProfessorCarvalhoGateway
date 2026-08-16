package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.ArrayList;
import java.util.List;

public final class NormalHudProvider {
    public ProfessorHudState state(HudProfile profile, boolean research, boolean compact, boolean showPokedex,
                                   boolean showAchievements, long revision) {
        if (!profile.available() && profile.pokedexCaught() == 0) {
            return ProfessorHudState.empty(revision);
        }
        List<String> lines = new ArrayList<>();
        lines.add("§7BigMonCraft");
        if (showPokedex && (profile.pokedexCaught() > 0 || profile.pokedexTotal() > 0)) {
            if (profile.pokedexTotal() > 0)
                lines.add("§f📖 Pokédex: §a" + profile.pokedexCaught() + "§7/§a" + profile.pokedexTotal());
            else
                lines.add("§f📖 Pokédex: §a" + profile.pokedexCaught());
        }
        if (showAchievements && profile.achievementsTotal() > 0) {
            lines.add("§f🏆 Conquistas: §e" + profile.achievementsUnlocked() + "§7/§e" + profile.achievementsTotal());
        }
        if (research && profile.dailyResearchTotal() > 0) {
            lines.add("§f🔬 Pesquisas: §b" + profile.dailyResearchCompleted() + "§7/§b" + profile.dailyResearchTotal());
            if (!compact && profile.weeklyResearchTotal() > 0) {
                lines.add("§f🔬 Semanal: §b" + profile.weeklyResearchCompleted() + "§7/§b" + profile.weeklyResearchTotal());
            }
        }
        if (profile.shinies() > 0 || !compact) {
            lines.add("§f✨ Shinies: §d" + profile.shinies());
        }
        if (profile.captures() > 0 || !compact) {
            lines.add("§f🎯 Capturas: §a" + profile.captures());
        }
        if (!compact && profile.evolutions() > 0) {
            lines.add("§f⚔ Evoluções: §a" + profile.evolutions());
        }
        if (lines.size() <= 1) {
            return ProfessorHudState.empty(revision);
        }
        return new ProfessorHudState(research ? HudMode.RESEARCH : HudMode.NORMAL, 0,
                "§2§lRADAR DO PROFESSOR", lines, 0, revision, "normal");
    }
}
