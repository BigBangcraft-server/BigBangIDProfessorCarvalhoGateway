package com.pedrodalben.bigbangid.professorcarvalho.integration;

import com.pedrodalben.bigbangid.professorcarvalho.BigBangIdProfessorGatewayMod;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RareSpawnAlert;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RareSpawnBridge {
    private static final String CSA = "io.github.stainlessstasis.cobblemon_spawn_alerts.core.CobblemonSpawnAlerts";
    private static final long DEFAULT_RESULT_MILLIS = Duration.ofSeconds(8).toMillis();
    private Field trackerEntries;
    private Object tracker;
    private final Map<UUID, Long> terminalExpiry = new ConcurrentHashMap<>();
    private boolean available;
    private boolean warned;

    public void initialize() {
        if (!FabricLoader.getInstance().isModLoaded("cobblemon_spawn_alerts")) return;
        try {
            Class<?> type = Class.forName(CSA);
            tracker = type.getMethod("getLifecycleTracker").invoke(null);
            trackerEntries = tracker.getClass().getDeclaredField("byAlertId");
            trackerEntries.setAccessible(true);
            available = true;
            BigBangIdProfessorGatewayMod.LOGGER.info("Professor HUD conectado ao lifecycle do Cobblemon Spawn Alerts.");
        } catch (Throwable error) { warn("Não foi possível acessar o lifecycle do Cobblemon Spawn Alerts", error); }
    }

    public List<RareSpawnAlert> snapshot(long now) {
        return snapshot(now, DEFAULT_RESULT_MILLIS);
    }

    public List<RareSpawnAlert> snapshot(long now, long resultMillis) {
        if (!available) return List.of();
        long resultWindow = Math.max(1, resultMillis);
        try {
            Object raw = trackerEntries.get(tracker);
            if (!(raw instanceof Map<?, ?> entries)) return List.of();
            List<RareSpawnAlert> result = new ArrayList<>();
            Set<UUID> seenIds = new HashSet<>();
            for (Object entry : entries.values()) {
                Object context = invoke(entry, "getContext");
                Object statusValue = invoke(entry, "getStatus");
                if (context == null || statusValue == null) continue;
                String status = statusValue.toString();
                Instant resolved = asInstant(invoke(entry, "getResolvedAt"));
                UUID id = asUuid(invoke(context, "spawnAlertId"));
                if (id == null) continue;
                seenIds.add(id);
                long resultExpiresAt = 0;
                if (isTerminal(status)) {
                    resultExpiresAt = resolved == null
                            ? terminalExpiry.computeIfAbsent(id, ignored -> now + resultWindow)
                            : resolved.toEpochMilli() + resultWindow;
                    if (resultExpiresAt <= now) {
                        terminalExpiry.remove(id);
                        continue;
                    }
                } else {
                    terminalExpiry.remove(id);
                }
                Location location = location(context);
                result.add(new RareSpawnAlert(id, string(invoke(context, "displayName"), string(invoke(context, "species"), "Pokémon")),
                        status, bool(invoke(context, "shiny")), bool(invoke(context, "legendary")), bool(invoke(context, "mythical")),
                        location.world, location.biome, location.regionSignal, asInstant(invoke(context, "spawnedAt")),
                        string(invoke(entry, "getCapturedByName"), ""), resultExpiresAt, location.x, location.y, location.z));
            }
            terminalExpiry.keySet().removeIf(id -> !seenIds.contains(id));
            return result;
        } catch (Throwable error) { warn("Falha ao ler o lifecycle do Cobblemon Spawn Alerts", error); return List.of(); }
    }

    public boolean available() { return available; }

    private static Location location(Object context) {
        try {
            Class<?> csa = Class.forName(CSA);
            Field managerField = csa.getField("COMMON_CONFIG_MANAGER");
            Object manager = managerField.get(null);
            Object config = manager.getClass().getMethod("getLifecycleConfig").invoke(manager);
            Class<?> resolver = Class.forName("io.github.stainlessstasis.cobblemon_spawn_alerts.lifecycle.LocationResolver");
            Object data = resolver.getMethod("resolve", context.getClass(), config.getClass()).invoke(null, context, config);
            Double x = null, y = null, z = null;
            Object coords = invoke(data, "coordinates");
            if (coords != null) {
                x = asDouble(invoke(coords, "x"));
                y = asDouble(invoke(coords, "y"));
                z = asDouble(invoke(coords, "z"));
            } else if (context != null) {
                x = asDouble(invoke(context, "x"));
                y = asDouble(invoke(context, "y"));
                z = asDouble(invoke(context, "z"));
            }
            return new Location(string(invoke(data, "worldDisplayName"), ""),
                    string(invoke(data, "biomeKey"), ""), invoke(data, "coordinates") != null, x, y, z);
        } catch (Throwable ignored) {
            return new Location("", "", false, null, null, null);
        }
    }

    private static boolean isTerminal(String status) {
        return switch (status) { case "CAPTURED", "DEFEATED", "DESPAWNED", "REMOVED" -> true; default -> false; };
    }
    private static Object invoke(Object target, String method) {
        if (target == null) return null;
        try { return target.getClass().getMethod(method).invoke(target); } catch (Throwable ignored) { return null; }
    }
    private static UUID asUuid(Object value) { try { return value instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(value)); } catch (Exception ignored) { return null; } }
    private static Instant asInstant(Object value) { try { return value instanceof Instant instant ? instant : Instant.parse(String.valueOf(value)); } catch (Exception ignored) { return null; } }
    private static Double asDouble(Object value) { if (value instanceof Number num) return num.doubleValue(); try { return Double.parseDouble(String.valueOf(value)); } catch (Exception ignored) { return null; } }
    private static boolean bool(Object value) { return value instanceof Boolean b && b; }
    private static String string(Object value, String fallback) { return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value); }
    private void warn(String message, Throwable error) { if (!warned) { warned = true; BigBangIdProfessorGatewayMod.LOGGER.warn("{}: {}", message, error.getMessage()); } }
    private record Location(String world, String biome, boolean regionSignal, Double x, Double y, Double z) {}
}
