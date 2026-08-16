package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class ProfessorHudRenderer {
    private static final String OBJECTIVE_NAME = "pc_hud";
    private static final int MAX_LINES = 15;
    private final Map<UUID, List<String>> rendered = new HashMap<>();
    private final Map<UUID, Boolean> displayed = new HashMap<>();
    private final Scoreboard scoreboard = new Scoreboard();
    private final Objective objective = new Objective(scoreboard, OBJECTIVE_NAME, ObjectiveCriteria.DUMMY,
            Component.literal("PROF. CARVALHO"), ObjectiveCriteria.RenderType.INTEGER, false, BlankFormat.INSTANCE);

    public void render(ServerPlayer player, ProfessorHudState state, boolean conflict, long now) {
        requireServerThread(player.server.isSameThread());
        if (conflict) return;
        UUID uuid = player.getUUID();
        List<String> source = displayLines(state, now);
        List<String> lines = limit(source);
        List<String> old = rendered.getOrDefault(uuid, List.of());
        for (int i = lines.size(); i < old.size(); i++) player.connection.send(new ClientboundResetScorePacket(owner(i), OBJECTIVE_NAME));
        if (lines.isEmpty()) {
            player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, null));
            player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_REMOVE));
            rendered.remove(uuid);
            displayed.remove(uuid);
            return;
        }
        if (!displayed.getOrDefault(uuid, false)) {
            if (old.isEmpty())
                player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_ADD));
            player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, objective));
            displayed.put(uuid, true);
        }
        boolean scoresChanged = lines.size() != old.size();
        for (int i = 0; i < lines.size(); i++) {
            if (scoresChanged || i >= old.size() || !lines.get(i).equals(old.get(i))) {
                player.connection.send(new ClientboundSetScorePacket(owner(i), OBJECTIVE_NAME, lines.size() - i,
                        Optional.of(Component.literal(lines.get(i))), Optional.empty()));
            }
        }
        rendered.put(uuid, List.copyOf(lines));
    }

    static List<String> displayLines(ProfessorHudState state, long now) {
        List<String> source = state.visible(now) ? state.lines() : List.of();
        if (!source.isEmpty() && state.title() != null && !state.title().isBlank()
                && !"PROF. CARVALHO".equals(state.title())) {
            List<String> titled = new ArrayList<>(source.size() + 1);
            titled.add(state.title());
            titled.addAll(source);
            source = titled;
        }
        return source;
    }

    static void requireServerThread(boolean sameThread) {
        if (!sameThread) throw new IllegalStateException("Professor HUD só pode renderizar na thread do servidor");
    }

    public void remove(ServerPlayer player) {
        remove(player, false);
    }

    public void remove(ServerPlayer player, boolean conflict) {
        if (!player.server.isSameThread()) return;
        if (conflict) {
            forget(player);
            return;
        }
        player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, null));
        player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_REMOVE));
        forget(player);
    }

    public void forget(ServerPlayer player) {
        rendered.remove(player.getUUID());
        displayed.remove(player.getUUID());
    }

    public void suspend(ServerPlayer player) { displayed.remove(player.getUUID()); }

    public int sessions() { return rendered.size(); }
    public void clear() { rendered.clear(); displayed.clear(); }

    static List<String> limit(List<String> source) {
        List<String> result = new ArrayList<>(Math.min(MAX_LINES, source.size()));
        for (String line : source) {
            if (result.size() == MAX_LINES) break;
            result.add(line == null ? "" : line.length() > 40 ? line.substring(0, 40) : line);
        }
        return result;
    }
    private static String owner(int index) { return "pc_hud_" + String.format("%02d", index); }
}
