package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class ProfessorHudService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final ProfessorHudModel model = new ProfessorHudModel();
    private final ProfessorHudRenderer renderer = new ProfessorHudRenderer();
    private final RareSpawnBridge rareBridge = new RareSpawnBridge();
    private final RaidDensBridge raidBridge = new RaidDensBridge();
    private final ProximityActionbarService actionbarService = new ProximityActionbarService();
    private final ProfessorHudPreferences preferences;
    private final Map<UUID, PlayerAlertPreferences> alertPreferences = new ConcurrentHashMap<>();
    private final Map<UUID, MilestoneAlert> lastMilestones = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastRareStatus = new HashMap<>();
    private final Map<UUID, String> lastRaidStatus = new HashMap<>();
    private final Map<UUID, HudMode> lastModes = new HashMap<>();
    private final AtomicLong renderTotal = new AtomicLong();
    private final AtomicLong stateChanges = new AtomicLong();
    private final AtomicLong renderFailures = new AtomicLong();
    private final EnumMap<HudMode, Integer> modeCounts = new EnumMap<>(HudMode.class);
    private final EnumMap<HudMode, Long> renderCounts = new EnumMap<>(HudMode.class);
    private final EnumMap<HudMode, Long> stateChangeCounts = new EnumMap<>(HudMode.class);
    private final Path alertPrefsFile;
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
        this.alertPrefsFile = root.resolve("radar_alert_preferences.json");
        HudPreference configured = HudPreference.parse(config.defaultMode);
        this.preferences = new ProfessorHudPreferences(root, configured == null ? HudPreference.AUTO : configured);
        loadAlertPreferences();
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

        RareSpawnAlert activeRare = model.activeRare(now);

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

                // Proximity Actionbar Tick
                if (activeRare != null) {
                    actionbarService.tick(player, activeRare);
                }

                // Check live milestones
                MilestoneAlert milestone = checkMilestones(player.getUUID(), profile, now);

                PlayerAlertPreferences playerAlertPrefs = alertPreferences(player);

                ProfessorHudState state = model.state(profile, preferences.get(player.getUUID()), playerAlertPrefs,
                        milestone, now, Math.max(1, current.resultDisplaySeconds) * 1000L, current.showResearch,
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

    private MilestoneAlert checkMilestones(UUID playerUuid, HudProfile profile, long now) {
        if (profile == null || !profile.available()) return null;
        MilestoneAlert current = null;
        if (profile.captures() >= 1000) {
            current = MilestoneAlert.create("1.000 CAPTURAS!", "Marca lendária de capturas no BigMonCraft!", "capturas", now);
        } else if (profile.captures() >= 500) {
            current = MilestoneAlert.create("500 CAPTURAS!", "Excelente progresso na jornada!", "capturas", now);
        } else if (profile.captures() >= 100) {
            current = MilestoneAlert.create("100 CAPTURAS!", "Primeira centena de Pokémon capturados!", "capturas", now);
        }
        if (current != null) {
            MilestoneAlert previous = lastMilestones.get(playerUuid);
            if (previous == null || !previous.id().equals(current.id())) {
                lastMilestones.put(playerUuid, current);
                return current;
            }
        }
        return null;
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

    public PlayerAlertPreferences alertPreferences(ServerPlayer player) {
        return alertPreferences.getOrDefault(player.getUUID(), PlayerAlertPreferences.defaults());
    }

    public void setAlertPreferences(ServerPlayer player, PlayerAlertPreferences prefs) {
        if (player == null || prefs == null) return;
        alertPreferences.put(player.getUUID(), prefs);
        lastTick = 0;
        saveAlertPreferences();
    }

    public void savePreferences() {
        try {
            preferences.save();
            saveAlertPreferences();
        } catch (IOException error) {
            BigBangIdProfessorGatewayMod.LOGGER.warn("Não foi possível salvar a preferência do Professor HUD.");
        }
    }

    private synchronized void loadAlertPreferences() {
        if (!Files.exists(alertPrefsFile)) return;
        try (Reader reader = Files.newBufferedReader(alertPrefsFile)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json != null) {
                for (Map.Entry<String, com.google.gson.JsonElement> entry : json.entrySet()) {
                    try {
                        UUID uuid = UUID.fromString(entry.getKey());
                        if (entry.getValue().isJsonObject()) {
                            alertPreferences.put(uuid, PlayerAlertPreferences.fromJson(entry.getValue().getAsJsonObject()));
                        }
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception error) {
            BigBangIdProfessorGatewayMod.LOGGER.warn("Não foi possível carregar radar_alert_preferences.json.");
        }
    }

    private synchronized void saveAlertPreferences() {
        try {
            Files.createDirectories(alertPrefsFile.getParent());
            JsonObject root = new JsonObject();
            for (Map.Entry<UUID, PlayerAlertPreferences> entry : alertPreferences.entrySet()) {
                root.add(entry.getKey().toString(), entry.getValue().toJson());
            }
            try (Writer writer = Files.newBufferedWriter(alertPrefsFile)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception error) {
            BigBangIdProfessorGatewayMod.LOGGER.warn("Não foi possível salvar radar_alert_preferences.json.");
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
