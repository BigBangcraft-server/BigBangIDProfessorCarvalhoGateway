package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class ProfessorHudModel {
    private final Map<UUID, RareSpawnAlert> rare = new ConcurrentHashMap<>();
    private final Map<UUID, RaidAlert> raids = new ConcurrentHashMap<>();
    private final Map<UUID, Long> rareFallbackResultExpiry = new ConcurrentHashMap<>();
    private final Map<UUID, Long> raidFallbackResultExpiry = new ConcurrentHashMap<>();
    private final AtomicLong revisions = new AtomicLong();
    private final NormalHudProvider normal = new NormalHudProvider();
    private final RareSpawnHudProvider rareProvider = new RareSpawnHudProvider();
    private final RaidHudProvider raidProvider = new RaidHudProvider();
    private final ProfessorContextEngine contextEngine = new ProfessorContextEngine();
    private volatile String announcement = "";
    private volatile long announcementExpiresAt;
    private volatile EventSelection cachedEvents;
    private volatile long cachedRevision = -1;
    private volatile long cachedTimeBucket = -1;

    public void replaceRare(Iterable<RareSpawnAlert> alerts) {
        replaceRare(alerts, System.currentTimeMillis(), 8_000);
    }

    public void replaceRare(Iterable<RareSpawnAlert> alerts, long now, long resultMillis) {
        Map<UUID, RareSpawnAlert> next = new java.util.HashMap<>();
        alerts.forEach(alert -> next.put(alert.id(), withFallbackExpiry(alert, now, resultMillis)));
        rare.keySet().removeIf(id -> !next.containsKey(id));
        rareFallbackResultExpiry.keySet().removeIf(id -> !next.containsKey(id));
        rare.putAll(next);
        revisions.incrementAndGet();
    }

    public void replaceRaids(Iterable<RaidAlert> alerts, long now) {
        replaceRaids(alerts, now, 8_000);
    }

    public void replaceRaids(Iterable<RaidAlert> alerts, long now, long resultMillis) {
        Map<UUID, RaidAlert> next = new java.util.HashMap<>();
        alerts.forEach(alert -> {
            RaidAlert normalized = withFallbackExpiry(alert, now, resultMillis);
            if (!normalized.terminal(now)) next.put(normalized.id(), normalized);
        });
        raids.keySet().removeIf(id -> !next.containsKey(id));
        raidFallbackResultExpiry.keySet().removeIf(id -> !next.containsKey(id));
        raids.putAll(next);
        revisions.incrementAndGet();
    }

    public ProfessorHudState state(HudProfile profile, HudPreference preference, long now, long resultMillis) {
        return state(profile, preference, PlayerAlertPreferences.defaults(), null, now, resultMillis, true, true, true);
    }

    public ProfessorHudState state(HudProfile profile, HudPreference preference, long now, long resultMillis,
                                   boolean showResearch, boolean showPokedex, boolean showAchievements) {
        return state(profile, preference, PlayerAlertPreferences.defaults(), null, now, resultMillis, showResearch, showPokedex, showAchievements);
    }

    public ProfessorHudState state(HudProfile profile, HudPreference preference, PlayerAlertPreferences alertPrefs,
                                   MilestoneAlert milestone, long now, long resultMillis,
                                   boolean showResearch, boolean showPokedex, boolean showAchievements) {
        if (preference == HudPreference.OFF) return ProfessorHudState.empty(revisions.get());
        EventSelection events = events(now);

        return contextEngine.evaluate(profile, preference, alertPrefs, events.raid(), events.rare(),
                events.otherRare(), events.announcement(), events.announcementExpiresAt(), milestone, now, resultMillis, revisions.get(), showResearch,
                showPokedex, showAchievements, raidProvider, rareProvider, normal);
    }

    public int rareCount() { return rare.size(); }
    public int raidCount() { return raids.size(); }
    public long revision() { return revisions.get(); }

    public RareSpawnAlert activeRare(long now) {
        EventSelection events = events(now);
        return events != null ? events.rare() : null;
    }

    public void announce(String message, long expiresAtMillis) {
        if (message == null || message.isBlank()) return;
        announcement = message;
        announcementExpiresAt = expiresAtMillis;
        revisions.incrementAndGet();
    }

    private RareSpawnAlert withFallbackExpiry(RareSpawnAlert alert, long now, long resultMillis) {
        if (!alert.terminal() || alert.resultExpiresAtMillis() > 0) {
            rareFallbackResultExpiry.remove(alert.id());
            return alert;
        }
        long expiry = rareFallbackResultExpiry.computeIfAbsent(alert.id(), ignored -> now + Math.max(1, resultMillis));
        return new RareSpawnAlert(alert.id(), alert.species(), alert.status(), alert.shiny(), alert.legendary(),
                alert.mythical(), alert.world(), alert.biome(), alert.regionSignal(), alert.spawnedAt(),
                alert.capturedBy(), expiry, alert.posX(), alert.posY(), alert.posZ());
    }

    private RaidAlert withFallbackExpiry(RaidAlert alert, long now, long resultMillis) {
        if (!isResult(alert.status()) || alert.expiresAtMillis() > 0) {
            raidFallbackResultExpiry.remove(alert.id());
            return alert;
        }
        long expiry = raidFallbackResultExpiry.computeIfAbsent(alert.id(), ignored -> now + Math.max(1, resultMillis));
        return new RaidAlert(alert.id(), alert.species(), alert.tier(), alert.status(), alert.participants(),
                alert.world(), alert.startedAt(), expiry, alert.hpPercent());
    }

    private static boolean isResult(String status) { return "WON".equals(status) || "LOSS".equals(status); }

    private EventSelection events(long now) {
        long revision = revisions.get();
        long bucket = now / 100L;
        EventSelection cached = cachedEvents;
        if (cached != null && cachedRevision == revision && cachedTimeBucket == bucket) return cached;
        synchronized (this) {
            cached = cachedEvents;
            if (cached != null && cachedRevision == revision && cachedTimeBucket == bucket) return cached;
            RaidAlert raid = raids.values().stream().filter(value -> !value.terminal(now))
                    .max(Comparator.comparingInt((RaidAlert value) -> "IN_BATTLE".equals(value.status()) ? 2 : 1)
                            .thenComparing(RaidAlert::startedAt, Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElse(null);
            List<RareSpawnAlert> visibleRare = rare.values().stream().filter(value -> value.visible(now)).toList();
            RareSpawnAlert rareAlert = visibleRare.stream()
                    .max(Comparator.comparingInt(RareSpawnAlert::importance)
                            .thenComparing(RareSpawnAlert::spawnedAt, Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElse(null);
            String notice = announcementExpiresAt > now && !announcement.isBlank() ? announcement : null;
            cached = new EventSelection(raid, rareAlert, rareAlert == null ? 0 : Math.max(0, visibleRare.size() - 1),
                    notice, announcementExpiresAt);
            cachedRevision = revision;
            cachedTimeBucket = bucket;
            cachedEvents = cached;
            return cached;
        }
    }

    private record EventSelection(RaidAlert raid, RareSpawnAlert rare, int otherRare,
                                  String announcement, long announcementExpiresAt) {}

}
