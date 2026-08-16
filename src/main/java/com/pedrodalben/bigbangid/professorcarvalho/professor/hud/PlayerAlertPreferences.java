package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;

public record PlayerAlertPreferences(
        boolean showShinies,
        boolean showLegendaries,
        boolean showMythicals,
        boolean showUltraBeasts,
        boolean showParadox,
        boolean showRares,
        Set<String> watchlist
) {
    public static PlayerAlertPreferences defaults() {
        return new PlayerAlertPreferences(true, true, true, false, false, true, Collections.emptySet());
    }

    public boolean matches(RareSpawnAlert alert) {
        if (alert == null) return false;
        String normalizedSpecies = alert.species().trim().toUpperCase(Locale.ROOT);
        if (watchlist != null && watchlist.contains(normalizedSpecies)) {
            return true;
        }
        if (alert.shiny() && !showShinies) return false;
        if (alert.legendary() && !showLegendaries) return false;
        if (alert.mythical() && !showMythicals) return false;
        if (!alert.shiny() && !alert.legendary() && !alert.mythical() && !showRares) return false;
        return true;
    }

    public PlayerAlertPreferences toggleCategory(String category) {
        return switch (category.toLowerCase(Locale.ROOT)) {
            case "shinies", "shiny" -> new PlayerAlertPreferences(!showShinies, showLegendaries, showMythicals, showUltraBeasts, showParadox, showRares, watchlist);
            case "legendaries", "lendarios" -> new PlayerAlertPreferences(showShinies, !showLegendaries, showMythicals, showUltraBeasts, showParadox, showRares, watchlist);
            case "mythicals", "miticos" -> new PlayerAlertPreferences(showShinies, showLegendaries, !showMythicals, showUltraBeasts, showParadox, showRares, watchlist);
            case "ultrabeasts", "ub" -> new PlayerAlertPreferences(showShinies, showLegendaries, showMythicals, !showUltraBeasts, showParadox, showRares, watchlist);
            case "paradox", "paradoxos" -> new PlayerAlertPreferences(showShinies, showLegendaries, showMythicals, showUltraBeasts, !showParadox, showRares, watchlist);
            case "rares", "raros" -> new PlayerAlertPreferences(showShinies, showLegendaries, showMythicals, showUltraBeasts, showParadox, !showRares, watchlist);
            default -> this;
        };
    }

    public PlayerAlertPreferences toggleWatchlist(String species) {
        if (species == null || species.isBlank()) return this;
        String normalized = species.trim().toUpperCase(Locale.ROOT);
        Set<String> next = new HashSet<>(watchlist);
        if (next.contains(normalized)) {
            next.remove(normalized);
        } else {
            next.add(normalized);
        }
        return new PlayerAlertPreferences(showShinies, showLegendaries, showMythicals, showUltraBeasts, showParadox, showRares, Collections.unmodifiableSet(next));
    }

    public static PlayerAlertPreferences fromJson(JsonObject source) {
        if (source == null) return defaults();
        boolean shiny = bool(source, "showShinies", true);
        boolean legendary = bool(source, "showLegendaries", true);
        boolean mythical = bool(source, "showMythicals", true);
        boolean ub = bool(source, "showUltraBeasts", false);
        boolean paradox = bool(source, "showParadox", false);
        boolean rare = bool(source, "showRares", true);
        Set<String> watch = new HashSet<>();
        if (source.has("watchlist") && source.get("watchlist").isJsonArray()) {
            JsonArray array = source.getAsJsonArray("watchlist");
            for (JsonElement elem : array) {
                if (elem.isJsonPrimitive()) watch.add(elem.getAsString().trim().toUpperCase(Locale.ROOT));
            }
        }
        return new PlayerAlertPreferences(shiny, legendary, mythical, ub, paradox, rare, Collections.unmodifiableSet(watch));
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("showShinies", showShinies);
        json.addProperty("showLegendaries", showLegendaries);
        json.addProperty("showMythicals", showMythicals);
        json.addProperty("showUltraBeasts", showUltraBeasts);
        json.addProperty("showParadox", showParadox);
        json.addProperty("showRares", showRares);
        JsonArray array = new JsonArray();
        for (String w : watchlist) array.add(w);
        json.add("watchlist", array);
        return json;
    }

    private static boolean bool(JsonObject source, String key, boolean fallback) {
        return source.has(key) && source.get(key).isJsonPrimitive() && source.getAsJsonPrimitive(key).isBoolean()
                ? source.get(key).getAsBoolean() : fallback;
    }
}
