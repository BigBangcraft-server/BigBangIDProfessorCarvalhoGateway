package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.List;

public record ProfessorHudState(
        HudMode mode,
        int priority,
        String title,
        List<String> lines,
        long expiresAtMillis,
        long revision,
        String eventKey
) {
    public ProfessorHudState {
        lines = List.copyOf(lines);
    }

    public boolean visible(long now) {
        return !lines.isEmpty() && (expiresAtMillis <= 0 || expiresAtMillis > now);
    }

    public static ProfessorHudState empty(long revision) {
        return new ProfessorHudState(HudMode.NORMAL, 0, "", List.of(), 0, revision, "");
    }
}
