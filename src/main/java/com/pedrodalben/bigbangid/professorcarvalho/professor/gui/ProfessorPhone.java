package com.pedrodalben.bigbangid.professorcarvalho.professor.gui;

import com.pedrodalben.bigbangid.professorcarvalho.BigBangIdProfessorGatewayMod;
import com.pedrodalben.bigbangid.professorcarvalho.lifecycle.GatewayRuntime;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;

/** Optional phone rendering for the existing, server-owned Professor controls. */
final class ProfessorPhone {
    private static final String MENUS = "com.pedrodalben.bigminecraftaddons.phone.PhoneMenus";
    private static final Set<Integer> SLOTS = Set.of(10, 12, 14, 16, 20, 22);
    private ProfessorPhone() {}

    static boolean open(ServerPlayer player, GatewayRuntime runtime, SimpleContainer container) {
        if (!FabricLoader.getInstance().isModLoaded("bigminecraftaddons")) return false;
        final java.lang.reflect.Method open;
        try {
            open = Class.forName(MENUS).getMethod("openCards", ServerPlayer.class, String.class,
                    java.util.List.class, Map.class, BooleanSupplier.class);
        } catch (ReflectiveOperationException | LinkageError error) {
            return false;
        }
        var cards = new ArrayList<Map<String, String>>();
        var actions = new LinkedHashMap<String, Runnable>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (!SLOTS.contains(slot)) continue;
            var stack = container.getItem(slot);
            if (stack.isEmpty()) continue;
            String id = "slot_" + slot;
            String label = switch (slot) {
                case 10 -> "Radar";
                case 12 -> "Pesquisas";
                case 14 -> "Conquistas";
                case 16 -> "Jornada";
                case 20 -> "Raids";
                case 22 -> "HUD · " + (runtime.hudService() == null ? "AUTO" : runtime.hudService().preference(player));
                default -> throw new IllegalStateException("Slot desconhecido");
            };
            cards.add(Map.of("id", id, "label", label,
                    "icon", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
            int selected = slot;
            actions.put(id, () -> ProfessorMenu.handleSlotClick(player, selected, runtime));
        }
        BooleanSupplier available = () -> runtime.hudService() != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayer(player.getUUID()) == player;
        try {
            return Boolean.TRUE.equals(open.invoke(null, player, "Professor Carvalho", cards, actions, available));
        } catch (IllegalAccessException | InvocationTargetException | LinkageError error) {
            BigBangIdProfessorGatewayMod.LOGGER.error("Não foi possível abrir o Professor no celular.", error);
            player.sendSystemMessage(Component.literal("Não foi possível abrir o menu do Professor."));
            return true;
        }
    }
}
