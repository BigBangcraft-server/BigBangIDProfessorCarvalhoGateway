package com.pedrodalben.bigbangid.professorcarvalho.professor.gui;

import com.pedrodalben.bigbangid.professorcarvalho.lifecycle.GatewayRuntime;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.HudPreference;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.HudProfile;
import com.pedrodalben.bigbangid.professorcarvalho.professor.hud.PlayerAlertPreferences;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;

public final class ProfessorMenu {

    public static void open(ServerPlayer player, GatewayRuntime runtime) {
        if (player == null || runtime == null) return;

        SimpleContainer container = new SimpleContainer(27);

        String currentPref = runtime.hudService() != null ? runtime.hudService().preference(player) : "AUTO";
        PlayerAlertPreferences alertPrefs = runtime.hudService() != null ? runtime.hudService().alertPreferences(player) : PlayerAlertPreferences.defaults();
        HudProfile profile = runtime.hudProfile(player.getUUID());

        // Decorate background with glass panes
        net.minecraft.world.item.ItemStack filler = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GRAY_STAINED_GLASS_PANE);
        filler.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(" "));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, filler.copy());
        }

        // Slot 10: 📡 Radar & Filtros
        net.minecraft.world.item.ItemStack radar = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS);
        radar.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§2§l📡 RADAR DO PROFESSOR"));
        container.setItem(10, radar);

        // Slot 12: 🔬 Pesquisas
        net.minecraft.world.item.ItemStack research = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WRITABLE_BOOK);
        research.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§a§l🔬 PESQUISAS DIÁRIAS"));
        container.setItem(12, research);

        // Slot 14: 🏆 Conquistas
        net.minecraft.world.item.ItemStack achievements = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT);
        achievements.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§e§l🏆 CONQUISTAS"));
        container.setItem(14, achievements);

        // Slot 16: 📖 Jornada
        net.minecraft.world.item.ItemStack journey = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK);
        journey.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§b§l📖 JORNADA DE TREINADOR"));
        container.setItem(16, journey);

        // Slot 20: ⚔ Raids
        net.minecraft.world.item.ItemStack raids = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
        raids.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§c§l⚔ RAIDS LENDÁRIAS"));
        container.setItem(20, raids);

        // Slot 22: ⚙ Configurações de HUD
        net.minecraft.world.item.ItemStack config = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE_TORCH);
        config.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("§6§l⚙ CONFIGURAÇÕES DE HUD (§e" + currentPref + "§6)"));
        container.setItem(22, config);

        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> ChestMenu.threeRows(containerId, playerInventory, container),
                Component.literal("§2§lPROFESSOR CARVALHO")
        ));
    }

    public static boolean handleSlotClick(ServerPlayer player, int slot, GatewayRuntime runtime) {
        if (player == null || runtime == null) return false;
        switch (slot) {
            case 10 -> { // Radar & Filtros
                PlayerAlertPreferences current = runtime.hudService().alertPreferences(player);
                PlayerAlertPreferences next = current.toggleCategory("shinies");
                runtime.hudService().setAlertPreferences(player, next);
                player.sendSystemMessage(Component.literal("§a[Radar] Filtros atualizados! Shinies: " + (next.showShinies() ? "§a✓ ON" : "§c✗ OFF")));
                return true;
            }
            case 12 -> { // Pesquisas
                runtime.hudPreference(player, HudPreference.AUTO);
                player.sendSystemMessage(Component.literal("§a[Radar] Exibindo Pesquisas no Radar!"));
                return true;
            }
            case 14 -> { // Conquistas
                runtime.hudPreference(player, HudPreference.AUTO);
                player.sendSystemMessage(Component.literal("§e[Radar] Exibindo Conquistas no Radar!"));
                return true;
            }
            case 16 -> { // Jornada / Perfil
                runtime.profile(player);
                return true;
            }
            case 20 -> { // Raids
                runtime.hudPreference(player, HudPreference.EVENTS_ONLY);
                player.sendSystemMessage(Component.literal("§c[Radar] Radar ajustado para Somente Eventos e Raids!"));
                return true;
            }
            case 22 -> { // Configurações de HUD - Cycle mode
                String current = runtime.hudService().preference(player);
                HudPreference next = switch (current) {
                    case "AUTO" -> HudPreference.COMPACT;
                    case "COMPACT" -> HudPreference.EVENTS_ONLY;
                    case "EVENTS_ONLY" -> HudPreference.OFF;
                    default -> HudPreference.AUTO;
                };
                runtime.hudPreference(player, next);
                return true;
            }
        }
        return false;
    }
}
