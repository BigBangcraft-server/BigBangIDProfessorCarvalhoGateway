package com.pedrodalben.bigbangid.professorcarvalho;

import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.HudPreference;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.HudProfile;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.ProfessorHudModel;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.ProfessorHudState;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RaidAlert;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RareSpawnAlert;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class ProfessorHudModelTest {
    private static final HudProfile PROFILE = new HudProfile(true, 487, 1025, 1284, 17, 142, 18, 24, 2, 3, 1, 2);

    @Test
    void raidWinsOverRareAndRareReturnsAfterRaid() {
        ProfessorHudModel model = new ProfessorHudModel();
        RareSpawnAlert rare = new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "SPAWNED", false, false, true,
                "Mineração", "Taiga", false, Instant.now(), "");
        model.replaceRare(List.of(rare));
        assertEquals("RARE_SPAWN", model.state(PROFILE, HudPreference.AUTO, System.currentTimeMillis(), 8_000).mode().name());
        RaidAlert raid = new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "SPAWNED", 7,
                "Mineração", Instant.now(), 0);
        model.replaceRaids(List.of(raid), System.currentTimeMillis());
        assertEquals("RAID", model.state(PROFILE, HudPreference.AUTO, System.currentTimeMillis(), 8_000).mode().name());
        model.replaceRaids(List.of(), System.currentTimeMillis());
        assertTrue(model.state(PROFILE, HudPreference.AUTO, System.currentTimeMillis(), 8_000).lines().stream().anyMatch(line -> line.contains("Mewtwo")));
    }

    @Test
    void eventsOnlyHidesNormalAndOffHidesEverything() {
        ProfessorHudModel model = new ProfessorHudModel();
        ProfessorHudState events = model.state(PROFILE, HudPreference.EVENTS_ONLY, System.currentTimeMillis(), 8_000);
        assertTrue(events.lines().isEmpty());
        assertTrue(model.state(PROFILE, HudPreference.OFF, System.currentTimeMillis(), 8_000).lines().isEmpty());
    }

    @Test
    void offRemainsHiddenWhenAnEventIsActive() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        model.replaceRare(List.of(new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "SPAWNED", false, false, true,
                "Mundo", "Bioma", false, Instant.now(), "")), now, 8_000);
        assertTrue(model.state(PROFILE, HudPreference.OFF, now, 8_000).lines().isEmpty());
    }

    @Test
    void announcementIsShownOnlyAfterHigherPriorityEvents() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        model.announce("Aviso curto", now + 8_000);
        assertEquals("ANNOUNCEMENT", model.state(PROFILE, HudPreference.EVENTS_ONLY, now, 8_000).mode().name());
        RareSpawnAlert rare = new RareSpawnAlert(UUID.randomUUID(), "Mew", "SPAWNED", true, false, false,
                "Mundo", "Bioma", false, Instant.now(), "");
        model.replaceRare(List.of(rare));
        assertEquals("RARE_SPAWN", model.state(PROFILE, HudPreference.EVENTS_ONLY, now, 8_000).mode().name());
    }

    @Test
    void multipleRareAlertsChooseTheMostImportantSignal() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        RareSpawnAlert common = new RareSpawnAlert(UUID.randomUUID(), "Eevee", "SPAWNED", false, false, false,
                "Mundo", "Bioma", false, Instant.now(), "");
        RareSpawnAlert mythical = new RareSpawnAlert(UUID.randomUUID(), "Mew", "SPAWNED", false, false, true,
                "Mundo", "Bioma", false, Instant.now(), "");
        model.replaceRare(List.of(common, mythical));
        assertTrue(model.state(PROFILE, HudPreference.EVENTS_ONLY, now, 8_000).lines().stream().anyMatch(line -> line.contains("Mew")));
    }

    @Test
    void autoResearchAndCompactAreDistinctPreferences() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        ProfessorHudState research = model.state(PROFILE, HudPreference.AUTO, now, 8_000);
        ProfessorHudState compact = model.state(PROFILE, HudPreference.COMPACT, now, 8_000);
        assertEquals("RESEARCH", research.mode().name());
        assertTrue(compact.lines().size() < research.lines().size());
        assertTrue(compact.lines().stream().noneMatch(line -> line.startsWith("Pesquisas")));
    }

    @Test
    void raidResultIsTemporaryAndReturnsToTheNextEvent() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        RaidAlert result = new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "WON", 12,
                "Mineração", Instant.now(), now + 8_000);
        model.replaceRaids(List.of(result), now);
        assertTrue(model.state(PROFILE, HudPreference.AUTO, now, 8_000).lines().stream()
                .anyMatch(line -> line.contains("Vitória")));
        model.replaceRaids(List.of(), now + 9_000);
        assertEquals("RESEARCH", model.state(PROFILE, HudPreference.AUTO, now + 9_000, 8_000).mode().name());
    }

    @Test
    void raidResultReturnsToAnActiveRareSpawn() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        RareSpawnAlert rare = new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "SPAWNED", false, false, true,
                "Mineração", "Taiga", false, Instant.now(), "");
        model.replaceRare(List.of(rare), now, 8_000);
        RaidAlert result = new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "WON", 12,
                "Mineração", Instant.now(), now + 500);
        model.replaceRaids(List.of(result), now);
        assertEquals("RAID", model.state(PROFILE, HudPreference.AUTO, now, 8_000).mode().name());
        model.replaceRaids(List.of(), now + 501);
        assertEquals("RARE_SPAWN", model.state(PROFILE, HudPreference.AUTO, now + 501, 8_000).mode().name());
    }

    @Test
    void twoHundredProfileStatesStayWithinTheScoreboardLineLimit() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        for (int i = 0; i < 200; i++) {
            ProfessorHudState state = model.state(PROFILE, HudPreference.AUTO, now, 8_000);
            assertTrue(state.lines().size() <= 15);
        }
    }

    @Test
    void terminalRareResultUsesConfiguredFallbackTtl() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        RareSpawnAlert captured = new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "CAPTURED", false, false, true,
                "Mundo", "Bioma", false, Instant.now(), "Pedro");
        model.replaceRare(List.of(captured), now, 500);
        assertEquals("RARE_SPAWN", model.state(PROFILE, HudPreference.AUTO, now, 500).mode().name());
        model.replaceRare(List.of(captured), now + 501, 500);
        assertEquals("RESEARCH", model.state(PROFILE, HudPreference.AUTO, now + 501, 500).mode().name());
    }

    @Test
    void despawnedResultReturnsToNormalAfterConfiguredTtl() {
        ProfessorHudModel model = new ProfessorHudModel();
        long now = System.currentTimeMillis();
        RareSpawnAlert despawned = new RareSpawnAlert(UUID.randomUUID(), "Mewtwo", "DESPAWNED", false, false, true,
                "Mundo", "Bioma", false, Instant.now(), "");
        model.replaceRare(List.of(despawned), now, 500);
        assertEquals("RARE_SPAWN", model.state(PROFILE, HudPreference.AUTO, now, 500).mode().name());
        model.replaceRare(List.of(despawned), now + 501, 500);
        assertEquals("RESEARCH", model.state(PROFILE, HudPreference.AUTO, now + 501, 500).mode().name());
    }

    @Test
    void raidAndRareProvidersExposeLifecycleResults() {
        var rareProvider = new com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RareSpawnHudProvider();
        for (String status : List.of("IN_BATTLE", "CAPTURED", "DEFEATED", "DESPAWNED", "REMOVED")) {
            RareSpawnAlert alert = new RareSpawnAlert(UUID.randomUUID(), "Mew", status, false, false, true,
                    "Mundo", "Bioma", false, Instant.now(), "Pedro", System.currentTimeMillis() + 8_000);
            assertTrue(String.join(" ", rareProvider.state(alert, 0, System.currentTimeMillis(), 8_000, 1).lines())
                    .contains(status.equals("IN_BATTLE") ? "Em batalha" : status.equals("CAPTURED") ? "CAPTURADO"
                            : status.equals("DEFEATED") ? "DERROTADO" : "SINAL PERDIDO"));
        }
        var raidProvider = new com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RaidHudProvider();
        assertTrue(raidProvider.state(new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "IN_BATTLE", 2,
                "Mundo", Instant.now(), 0), 1).lines().stream().anyMatch(line -> line.contains("Batalhando")));
        assertTrue(raidProvider.state(new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "WON", 2,
                "Mundo", Instant.now(), System.currentTimeMillis() + 8_000), 1).lines().stream().anyMatch(line -> line.contains("Vitória")));
        assertTrue(raidProvider.state(new RaidAlert(UUID.randomUUID(), "Rayquaza", "SIX_STAR", "LOSS", 2,
                "Mundo", Instant.now(), System.currentTimeMillis() + 8_000), 1).lines().stream().anyMatch(line -> line.contains("Derrota")));
    }

    @Test
    void profileStateSmokeScalesToFiftyOneHundredAndTwoHundredSessions() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            for (int sessions : List.of(50, 100, 200)) {
                ProfessorHudModel model = new ProfessorHudModel();
                long now = System.currentTimeMillis();
                for (int i = 0; i < sessions; i++) {
                    assertTrue(model.state(PROFILE, HudPreference.AUTO, now, 8_000).lines().size() <= 15);
                }
            }
        });
    }

    @Test
    void localCobblemonTotalCompletesBotProjectionWithoutInventingCaughtCount() {
        HudProfile incomplete = new HudProfile(true, 487, 0, 1284, 17, 142, 18, 24, 2, 3, 1, 2);
        HudProfile completed = incomplete.withPokedexTotal(1025);
        assertEquals(487, completed.pokedexCaught());
        assertEquals(1025, completed.pokedexTotal());
    }
}
