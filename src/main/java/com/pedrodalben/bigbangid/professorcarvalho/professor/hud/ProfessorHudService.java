package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import com.google.gson.JsonObject;
import com.pedrodalben.bigbangid.professorcarvalho.BigBangIdProfessorGatewayMod;
import com.pedrodalben.bigbangid.professorcarvalho.config.GatewayConfig;
import com.pedrodalben.bigbangid.professorcarvalho.integration.RaidDensBridge;
import com.pedrodalben.bigbangid.professorcarvalho.integration.RareSpawnBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public final class ProfessorHudService {
    private final ProfessorHudModel model = new ProfessorHudModel();
    private final ProfessorHudRenderer renderer = new ProfessorHudRenderer();
    private final RareSpawnBridge rareBridge = new RareSpawnBridge();
    private final RaidDensBridge raidBridge = new RaidDensBridge();
    private final ProfessorHudPreferences preferences;
    private final Map<UUID, String> lastRareStatus = new HashMap<>();
    private final Map<UUID, String> lastRaidStatus = new HashMap<>();
    private final Map<UUID, HudMode> lastModes = new HashMap<>();
    private final AtomicLong renderTotal = new AtomicLong();
    private final AtomicLong stateChanges = new AtomicLong();
    private final AtomicLong renderFailures = new AtomicLong();
    private final EnumMap<HudMode, Integer> modeCounts = new EnumMap<>(HudMode.class);
    private final EnumMap<HudMode, Long> renderCounts = new EnumMap<>(HudMode.class);
    private final EnumMap<HudMode, Long> stateChangeCounts = new EnumMap<>(HudMode.class);
    private volatile GatewayConfig.Hud config;
    private final int localPokedexTotal;
    private volatile long lastTick;
    private volatile boolean conflictLogged;
    private volatile boolean scoreboardConflict;
    private boolean wasEnabled;

    public ProfessorHudService(Path root, GatewayConfig.Hud config) throws IOException {
        this(root, config, 0);
    }

    public ProfessorHudService(Path root, GatewayConfig.Hud config, int localPokedexTotal) throws IOException {
        this.config = config;
        this.wasEnabled = config.enabled;
        this.localPokedexTotal = Math.max(0, localPokedexTotal);
        HudPreference configured = HudPreference.parse(config.defaultMode);
        this.preferences = new ProfessorHudPreferences(root, configured == null ? HudPreference.AUTO : configured);
    }

    public void initialize() {
        rareBridge.initialize();
        raidBridge.initialize();
    }

    public void tick(MinecraftServer server, Map<UUID, HudProfile> profiles, Map<UUID, JsonObject> localProfiles) {
        GatewayConfig.Hud current = config;
        if (!server.isSameThread()) return;
        if (!current.enabled) {
            boolean conflict = server.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) != null;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) renderer.remove(player, conflict);
            wasEnabled = false;
            return;
        }
        wasEnabled = true;
        long now = System.currentTimeMillis();
        if (now - lastTick < Math.max(1, current.refreshIntervalTicks) * 50L) return;
        lastTick = now;
        long resultMillis = Math.max(1, current.resultDisplaySeconds) * 1000L;
        raidBridge.setResultDisplayMillis(resultMillis);
        List<RareSpawnAlert> rare = current.showRareSpawns ? rareBridge.snapshot(now, resultMillis) : List.of();
        List<RaidAlert> raids = current.showRaids ? raidBridge.snapshot() : List.of();
        model.replaceRare(rare, now, resultMillis);
        model.replaceRaids(raids, now, resultMillis);
        announce(server, rare, raids, now);
        boolean conflict = server.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) != null;
        scoreboardConflict = conflict;
        if (conflict && !conflictLogged) {
            conflictLogged = true;
            BigBangIdProfessorGatewayMod.LOGGER.warn("Professor HUD não assumirá a sidebar: outro objective global já está ativo.");
        }
        if (conflict) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) renderer.suspend(player);
        }
        modeCounts.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            try {
                JsonObject local = localProfiles.get(player.getUUID());
                HudProfile profile = profiles.getOrDefault(player.getUUID(), HudProfile.unavailable());
                if (local != null) profile = profile.withLocalCobblemon(local);
                profile = profile.withPokedexTotal(localPokedexTotal);
                ProfessorHudState state = model.state(profile, preferences.get(player.getUUID()), now,
                        Math.max(1, current.resultDisplaySeconds) * 1000L, current.showResearch,
                        current.showPokedex, current.showAchievements);
                HudMode previousMode = lastModes.put(player.getUUID(), state.mode());
                if (previousMode != null && previousMode != state.mode()) {
                    stateChanges.incrementAndGet();
                    stateChangeCounts.merge(state.mode(), 1L, Long::sum);
                }
                modeCounts.merge(state.mode(), 1, Integer::sum);
                renderCounts.merge(state.mode(), 1L, Long::sum);
                renderer.render(player, state, conflict, now);
                renderTotal.incrementAndGet();
            } catch (RuntimeException error) {
                renderFailures.incrementAndGet();
                BigBangIdProfessorGatewayMod.LOGGER.warn("Falha ao renderizar o Professor HUD para {}: {}",
                        player.getGameProfile().getName(), error.getMessage());
            }
        }
    }

    public void playerJoin(ServerPlayer player) {
        preferences.get(player.getUUID());
        renderer.forget(player);
        lastModes.remove(player.getUUID());
        lastTick = 0;
        if (!config.enabled) {
            boolean conflict = player.server.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) != null;
            renderer.remove(player, conflict);
        }
    }
    public void playerLeave(ServerPlayer player) {
        boolean conflict = player.server.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) != null;
        renderer.remove(player, conflict);
        lastModes.remove(player.getUUID());
    }

    public void setPreference(ServerPlayer player, HudPreference preference) {
        preferences.set(player.getUUID(), preference);
        lastTick = 0;
    }

    public void savePreferences() {
        try { preferences.save(); } catch (IOException error) {
            BigBangIdProfessorGatewayMod.LOGGER.warn("Não foi possível salvar a preferência do Professor HUD.");
        }
    }

    public String preference(ServerPlayer player) { return preferences.get(player.getUUID()).name(); }
    public void reload(GatewayConfig.Hud refreshed) {
        config = refreshed;
        HudPreference parsed = HudPreference.parse(refreshed.defaultMode);
        if (parsed != null) preferences.setDefault(parsed);
        lastTick = 0;
    }
    public boolean available() { return rareBridge.available() || raidBridge.available(); }
    public boolean rareAvailable() { return rareBridge.available(); }
    public boolean raidAvailable() { return raidBridge.available(); }
    public int sessions() { return renderer.sessions(); }
    public int rareCount() { return model.rareCount(); }
    public int raidCount() { return model.raidCount(); }
    public long renders() { return renderTotal.get(); }
    public long stateChanges() { return stateChanges.get(); }
    public long renderFailures() { return renderFailures.get(); }
    public int preferenceCount() { return preferences.size(); }
    public int preferenceCount(HudPreference preference) {
        return preferences.count(preference);
    }
    public int modeCount(HudMode mode) { return modeCounts.getOrDefault(mode, 0); }
    public long modeRenders(HudMode mode) { return renderCounts.getOrDefault(mode, 0L); }
    public long modeStateChanges(HudMode mode) { return stateChangeCounts.getOrDefault(mode, 0L); }
    public boolean scoreboardConflict() { return scoreboardConflict; }

    private void announce(MinecraftServer server, List<RareSpawnAlert> rare, List<RaidAlert> raids, long now) {
        for (RareSpawnAlert alert : rare) {
            String previous = lastRareStatus.put(alert.id(), alert.status());
            if (alert.status().equals(previous)) continue;
            if ("SPAWNED".equals(alert.status()) && alert.importance() >= 3)
                announce(server, ProfessorHudChatRenderer.rareSpawned(alert), now);
            else if (alert.terminal() && alert.importance() >= 3)
                announce(server, ProfessorHudChatRenderer.rareResult(alert), now);
        }
        for (RaidAlert raid : raids) {
            String previous = lastRaidStatus.put(raid.id(), raid.status());
            if (raid.status().equals(previous)) continue;
            if ("SPAWNED".equals(raid.status())) announce(server, ProfessorHudChatRenderer.raidStarted(raid), now);
            if ("WON".equals(raid.status()) || "LOSS".equals(raid.status())) announce(server, ProfessorHudChatRenderer.raidResult(raid), now);
        }
        lastRareStatus.keySet().removeIf(id -> rare.stream().noneMatch(alert -> alert.id().equals(id)));
        lastRaidStatus.keySet().removeIf(id -> raids.stream().noneMatch(raid -> raid.id().equals(id)));
    }

    private void announce(MinecraftServer server, String message, long now) {
        model.announce(message, now + Math.max(1, config.resultDisplaySeconds) * 1000L);
        server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }

}
