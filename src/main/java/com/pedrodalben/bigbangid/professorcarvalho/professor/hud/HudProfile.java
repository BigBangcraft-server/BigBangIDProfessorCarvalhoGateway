package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import com.google.gson.JsonObject;

public record HudProfile(
        boolean available,
        int pokedexCaught,
        int pokedexTotal,
        int captures,
        int shinies,
        int evolutions,
        int achievementsUnlocked,
        int achievementsTotal,
        int dailyResearchCompleted,
        int dailyResearchTotal,
        int weeklyResearchCompleted,
        int weeklyResearchTotal
) {
    public static HudProfile unavailable() {
        return new HudProfile(false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    public static HudProfile fromJson(JsonObject source) {
        JsonObject pokedex = object(source, "pokedex");
        JsonObject journey = object(source, "journey");
        JsonObject achievements = object(source, "achievements");
        JsonObject research = object(source, "research");
        return new HudProfile(
                bool(source, "available", true),
                integer(pokedex, "caught"), integer(pokedex, "total"),
                integer(journey, "captures"), integer(journey, "shinies"), integer(journey, "evolutions"),
                integer(achievements, "unlocked"), integer(achievements, "total"),
                integer(research, "dailyCompleted"), integer(research, "dailyTotal"),
                integer(research, "weeklyCompleted"), integer(research, "weeklyTotal"));
    }

    public HudProfile withLocalCobblemon(JsonObject profile) {
        JsonObject cobblemon = object(profile, "cobblemon");
        JsonObject pokedex = object(cobblemon, "pokedex");
        int caught = integer(pokedex, "caught");
        boolean localAvailable = pokedex.has("available") && pokedex.getAsJsonPrimitive("available").isBoolean()
                && pokedex.getAsBoolean();
        return new HudProfile(available || localAvailable || caught > 0, caught > 0 ? caught : pokedexCaught,
                pokedexTotal > 0 ? pokedexTotal : integer(pokedex, "total"), captures, shinies,
                evolutions, achievementsUnlocked, achievementsTotal, dailyResearchCompleted,
                dailyResearchTotal, weeklyResearchCompleted, weeklyResearchTotal);
    }

    public HudProfile withPokedexTotal(int total) {
        return pokedexTotal > 0 || total <= 0
                ? this
                : new HudProfile(available, pokedexCaught, total, captures, shinies, evolutions,
                achievementsUnlocked, achievementsTotal, dailyResearchCompleted, dailyResearchTotal,
                weeklyResearchCompleted, weeklyResearchTotal);
    }

    private static JsonObject object(JsonObject source, String key) {
        return source != null && source.has(key) && source.get(key).isJsonObject()
                ? source.getAsJsonObject(key) : new JsonObject();
    }
    private static int integer(JsonObject source, String key) {
        return source.has(key) && source.get(key).isJsonPrimitive() && source.getAsJsonPrimitive(key).isNumber()
                ? Math.max(0, source.get(key).getAsInt()) : 0;
    }
    private static boolean bool(JsonObject source, String key, boolean fallback) {
        return source.has(key) && source.get(key).isJsonPrimitive() && source.getAsJsonPrimitive(key).isBoolean()
                ? source.get(key).getAsBoolean() : fallback;
    }
}
