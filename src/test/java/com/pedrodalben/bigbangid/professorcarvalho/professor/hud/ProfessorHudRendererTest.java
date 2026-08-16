package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfessorHudRendererTest {
    @Test
    void limitsLinesAndLegacySafeLength() {
        var source = IntStream.range(0, 20).mapToObj(index -> "x".repeat(60) + index).toList();
        var limited = ProfessorHudRenderer.limit(source);
        assertEquals(15, limited.size());
        assertTrue(limited.stream().allMatch(line -> line.length() <= 40));
    }

    @Test
    void contextualTitleIsRenderedBeforeEventLines() {
        var state = new ProfessorHudState(HudMode.RAID, 100, "RAID EM CURSO",
                java.util.List.of("Rayquaza", "Estado: Lutando"), 0, 1, "raid:test");
        assertEquals("RAID EM CURSO", ProfessorHudRenderer.displayLines(state, System.currentTimeMillis()).get(0));
    }

    @Test
    void rendererThreadGuardRejectsOffThreadCalls() {
        assertDoesNotThrow(() -> ProfessorHudRenderer.requireServerThread(true));
        assertThrows(IllegalStateException.class, () -> ProfessorHudRenderer.requireServerThread(false));
    }

    @Test
    void unavailableProfileWithoutDataHidesHud() {
        var provider = new NormalHudProvider();
        var emptyProfile = HudProfile.unavailable();
        var state = provider.state(emptyProfile, true, false, true, true, 1);
        assertTrue(state.lines().isEmpty());
    }
}
