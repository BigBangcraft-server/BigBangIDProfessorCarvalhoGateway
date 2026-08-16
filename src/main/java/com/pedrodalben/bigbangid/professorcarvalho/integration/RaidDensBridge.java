package com.pedrodalben.bigbangid.professorcarvalho.integration;

import com.pedrodalben.bigbangid.professorcarvalho.BigBangIdProfessorGatewayMod;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.RaidAlert;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class RaidDensBridge {
    private static final String EVENTS = "com.necro.raid.dens.common.events.RaidEvents";
    private volatile long resultDisplayMillis = 8_000;
    private final Map<UUID, RaidAlert> raids = new ConcurrentHashMap<>();
    private final Map<Object, UUID> objectIds = Collections.synchronizedMap(new IdentityHashMap<>());
    private final Map<String, UUID> bossIds = new ConcurrentHashMap<>();
    private boolean available;
    private boolean warned;

    public void initialize() {
        if (!FabricLoader.getInstance().isModLoaded("cobblemonraiddens")) return;
        try {
            Class<?> events = Class.forName(EVENTS);
            subscribe(events, "RAID_DEN_SPAWN", this::spawn);
            subscribe(events, "RAID_JOIN", this::join);
            subscribe(events, "RAID_BATTLE_START", this::battleStart);
            subscribe(events, "RAID_END", this::end);
            available = true;
            BigBangIdProfessorGatewayMod.LOGGER.info("Professor HUD conectado aos eventos do Cobblemon Raid Dens.");
        } catch (Throwable error) { warn("Raid Dens está instalado, mas a API de eventos não pôde ser conectada", error); }
    }

    public List<RaidAlert> snapshot() {
        long now = System.currentTimeMillis();
        raids.entrySet().removeIf(entry -> entry.getValue().terminal(now));
        return new ArrayList<>(raids.values());
    }
    public boolean available() { return available; }
    public void setResultDisplayMillis(long millis) { resultDisplayMillis = Math.max(1, millis); }

    private void spawn(Object event) {
        Object boss = invoke(event, "getRaidBoss");
        if (boss == null) return;
        String world = world(invoke(event, "getLevel"));
        String key = string(invoke(boss, "getId"), boss.toString()) + "@" + world + ":" + string(invoke(event, "getBlockPos"), "den");
        UUID id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
        objectIds.put(boss, id);
        bossIds.put(bossKey(boss), id);
        raids.put(id, create(id, boss, "SPAWNED", 0, world, 0));
    }

    private void join(Object event) {
        Object boss = invoke(event, "getRaidBoss");
        UUID id = id(boss);
        if (id == null) return;
        raids.computeIfPresent(id, (key, value) -> new RaidAlert(value.id(), value.species(), value.tier(), value.status(),
                value.participants() + 1, value.world(), value.startedAt(), value.expiresAtMillis()));
    }

    private void battleStart(Object event) {
        Object boss = invoke(event, "getRaidBoss");
        UUID id = id(boss);
        if (id == null) return;
        raids.computeIfPresent(id, (key, value) -> new RaidAlert(value.id(), value.species(), value.tier(), "IN_BATTLE",
                value.participants(), value.world(), value.startedAt(), 0));
    }

    private void end(Object event) {
        Object boss = invoke(event, "raidBoss");
        if (boss == null) boss = invoke(event, "getRaidBoss");
        UUID id = id(boss);
        if (id == null) return;
        boolean win = Boolean.TRUE.equals(invoke(event, "isWin"));
        Integer hpPct = extractHpPercent(event, boss);
        raids.computeIfPresent(id, (key, value) -> new RaidAlert(value.id(), value.species(), value.tier(), win ? "WON" : "LOSS",
                value.participants(), value.world(), value.startedAt(), System.currentTimeMillis() + resultDisplayMillis, hpPct));
        objectIds.remove(boss);
        bossIds.remove(bossKey(boss), id);
    }

    private void subscribe(Class<?> events, String fieldName, Consumer<Object> handler) throws Exception {
        Object observable = events.getField(fieldName).get(null);
        Method subscribe = observable.getClass().getMethod("subscribe", Consumer.class);
        subscribe.invoke(observable, handler);
    }

    private UUID id(Object boss) {
        if (boss == null) return null;
        UUID existing = objectIds.get(boss);
        if (existing != null) return existing;
        return bossIds.get(bossKey(boss));
    }

    private static String bossKey(Object boss) { return string(invoke(boss, "getId"), boss.toString()); }

    private static RaidAlert create(UUID id, Object boss, String status, int participants, String world, long expires) {
        return new RaidAlert(id, species(boss), string(invoke(invoke(boss, "getTier"), "toString"), ""), status,
                participants, world, Instant.now(), expires);
    }
    private static Integer extractHpPercent(Object event, Object boss) {
        Object pct = invoke(event, "getHealthPercent");
        if (pct == null) pct = invoke(boss, "getHealthPercent");
        if (pct == null) pct = invoke(boss, "getHpPercent");
        if (pct instanceof Number num) return (int) Math.round(num.doubleValue());
        Object hp = invoke(boss, "getHp");
        Object maxHp = invoke(boss, "getMaxHp");
        if (hp instanceof Number h && maxHp instanceof Number m && m.doubleValue() > 0) {
            return (int) Math.round((h.doubleValue() / m.doubleValue()) * 100.0);
        }
        return null;
    }

    private static String species(Object boss) {
        Object species = invoke(boss, "getDisplaySpecies");
        return string(invoke(species, "getName"), string(invoke(boss, "getDisplaySpeciesIdentifier"), "Raid"));
    }
    private static String world(Object level) {
        Object dimension = invoke(level, "dimension");
        Object location = invoke(dimension, "location");
        return string(location, string(level, ""));
    }
    private static Object invoke(Object target, String method) {
        if (target == null) return null;
        try { return target.getClass().getMethod(method).invoke(target); } catch (Throwable ignored) { return null; }
    }
    private static String string(Object value, String fallback) { return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value); }
    private void warn(String message, Throwable error) { if (!warned) { warned = true; BigBangIdProfessorGatewayMod.LOGGER.warn("{}: {}", message, error.getMessage()); } }
}
