package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ProximityActionbarService {

    public void tick(ServerPlayer player, RareSpawnAlert alert) {
        if (player == null || alert == null || alert.terminal()) return;
        if (!alert.regionSignal()) return; // Privacy Policy: Only REGION policy allows proximity actionbar!

        String actionbarText = renderSignalText(player, alert);
        if (actionbarText != null && !actionbarText.isBlank()) {
            player.sendSystemMessage(Component.literal(actionbarText), true); // sendSystemMessage(Component, true) sends to actionbar
        }
    }

    public static String renderSignalText(ServerPlayer player, RareSpawnAlert alert) {
        if (!alert.regionSignal() || alert.terminal()) return null;

        if (alert.hasPosition() && player != null) {
            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();
            double dx = px - alert.posX();
            double dy = py - alert.posY();
            double dz = pz - alert.posZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            double distance = Math.sqrt(distSq);

            if (distance < 50) {
                return "§f📡 Sinal: §a■■■■■■■■ §a§lMUITO FORTE";
            } else if (distance < 150) {
                return "§f📡 Sinal: §e■■■■■■░░ §aFORTE";
            } else if (distance < 300) {
                return "§f📡 Sinal: §e■■■■░░░░ §eMÉDIO";
            } else if (distance < 500) {
                return "§f📡 Sinal: §e■■░░░░░░ §7FRACO";
            }
            return "§f📡 Sinal: §7░░░░░░░░ §7DISCRETISSA";
        }

        // Categorical fallback without exact distance calculations
        int importance = alert.importance();
        return importance >= 4 ? "§f📡 Sinal: §a■■■■■■■■ §aFORTE" :
               importance == 3 ? "§f📡 Sinal: §e■■■■■■░░ §eMÉDIO" :
                                 "§f📡 Sinal: §e■■■■░░░░ §7FRACO";
    }
}
