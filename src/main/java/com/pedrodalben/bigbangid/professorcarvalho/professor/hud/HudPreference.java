package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import java.util.Locale;

public enum HudPreference {
    AUTO,
    COMPACT,
    EVENTS_ONLY,
    OFF;

    public static HudPreference parse(String value) {
        if (value == null) return null;
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "auto" -> AUTO;
            case "compacto", "compact" -> COMPACT;
            case "eventos", "events", "events_only" -> EVENTS_ONLY;
            case "desligar", "off" -> OFF;
            default -> null;
        };
    }
}
