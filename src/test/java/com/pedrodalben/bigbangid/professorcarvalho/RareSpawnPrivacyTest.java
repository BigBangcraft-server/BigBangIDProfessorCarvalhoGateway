package com.pedrodalben.bigbangid.professorcarvalho;

import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RareSpawnAlert;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RareSpawnHudProvider;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RareSpawnPrivacyTest {
    @Test
    void hiddenLocationNeverProducesCoordinatesOrDistance() {
        RareSpawnAlert alert = new RareSpawnAlert(UUID.randomUUID(), "Eevee", "SPAWNED", true, false, false,
                "", "", false, Instant.now(), "");
        var state = new RareSpawnHudProvider().state(alert, 0, 8_000, 1);
        String rendered = String.join("\n", state.lines());
        assertFalse(rendered.matches(".*\\b[xyz]\\b.*"));
        assertFalse(rendered.toLowerCase().contains("distância"));
        assertFalse(rendered.contains("Mundo:"));
        assertFalse(rendered.contains("Bioma:"));
    }

    @Test
    void regionSignalIsCategoricalAndNeverCoordinates() {
        RareSpawnAlert alert = new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "SPAWNED", false, true, false,
                "Mineração", "Taiga", true, Instant.now(), "");
        String rendered = String.join("\n", new RareSpawnHudProvider().state(alert, 0, 8_000, 1).lines());
        assertTrue(rendered.contains("Sinal:"));
        assertFalse(rendered.matches("(?is).*\\b[xyz]\\s*[:=].*"));
        assertFalse(rendered.toLowerCase().contains("distância"));
    }

    @Test
    void worldOnlyAndBiomePoliciesExposeOnlyTheirAllowedFields() {
        RareSpawnAlert worldOnly = new RareSpawnAlert(UUID.randomUUID(), "Mew", "SPAWNED", false, false, true,
                "Mineração", "", false, Instant.now(), "");
        RareSpawnAlert biome = new RareSpawnAlert(UUID.randomUUID(), "Mew", "SPAWNED", false, false, true,
                "Mineração", "Taiga", false, Instant.now(), "");
        String worldText = String.join("\n", new RareSpawnHudProvider().state(worldOnly, 0, 8_000, 1).lines());
        String biomeText = String.join("\n", new RareSpawnHudProvider().state(biome, 0, 8_000, 1).lines());
        assertTrue(worldText.contains("Mundo:") && worldText.contains("Mineração"));
        assertFalse(worldText.contains("Bioma:"));
        assertTrue(biomeText.contains("Mundo:") && biomeText.contains("Mineração"));
        assertTrue(biomeText.contains("Bioma:") && biomeText.contains("Taiga"));
        assertFalse(worldText.contains("Sinal:"));
        assertFalse(biomeText.contains("Sinal:"));
    }
}
