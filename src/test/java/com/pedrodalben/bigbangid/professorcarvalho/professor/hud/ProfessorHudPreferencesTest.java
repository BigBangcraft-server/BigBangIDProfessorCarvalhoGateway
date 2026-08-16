package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfessorHudPreferencesTest {
    @Test
    void preferenceSurvivesAServiceRestart(@TempDir Path root) throws Exception {
        UUID player = UUID.randomUUID();
        ProfessorHudPreferences first = new ProfessorHudPreferences(root, HudPreference.AUTO);
        first.set(player, HudPreference.EVENTS_ONLY);
        first.save();

        ProfessorHudPreferences restarted = new ProfessorHudPreferences(root, HudPreference.AUTO);
        assertEquals(HudPreference.EVENTS_ONLY, restarted.get(player));
    }
}
