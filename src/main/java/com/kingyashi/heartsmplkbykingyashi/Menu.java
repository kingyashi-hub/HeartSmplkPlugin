package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The /uh info screen. Nothing can be taken from it. */
public class Menu implements InventoryHolder {
    private static final int[] STARTER_SLOTS = {10, 11, 12, 13, 14, 15, 16, 20, 21, 22, 23};
    private static final int[] BOSS_SLOTS = {38, 39, 40, 41, 42};

    private final Map<Integer, Heart> slots = new HashMap<>();
    private Inventory inventory;

    static void open(HeartSmp plugin, Player viewer) {
        Menu menu = new Menu();
        menu.inventory = Bukkit.createInventory(menu, 45, Msg.title());
        for (int i = 0; i < 45; i++) {
            menu.inventory.setItem(i, filler(i < 9 || i > 35 ? Material.PURPLE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE));
        }
        int starters = 0, bosses = 0;
        for (Heart h : Heart.values()) {
            int slot = h.boss() ? BOSS_SLOTS[bosses++] : STARTER_SLOTS[starters++];
            menu.slots.put(slot, h);
            menu.inventory.setItem(slot, icon(plugin, h, viewer));
        }
        viewer.openInventory(menu.inventory);
    }

    Heart heartAt(int slot) { return slots.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }

    private static ItemStack filler(Material pane) {
        ItemStack stack = new ItemStack(pane);
        ItemMeta meta = stack.getItemMeta();
        meta.setHideTooltip(true);
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemStack icon(HeartSmp plugin, Heart h, Player viewer) {
        Registry registry = plugin.registry();
        ItemStack stack = Items.heart(h, "menu");
        ItemMeta meta = stack.getItemMeta();
        Registry.Entry e = registry.entry(h);
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(Msg.line(h.boss() ? "\u2620 Boss heart" : "\u2726 Starter heart",
                h.boss() ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GREEN));
        lore.add(Msg.rule());
        lore.add(Msg.line("\u2726 Passive: " + h.passive, NamedTextColor.WHITE));
        lore.add(Msg.line("[F] " + h.first, NamedTextColor.AQUA));
        lore.add(Msg.line("[Shift+F] " + h.second, NamedTextColor.AQUA));
        lore.add(Msg.line("\u2764 +5 max health", NamedTextColor.RED));
        Bosses.Type boss = Bosses.forHeart(h);
        if (boss != null) {
            lore.add(Msg.rule());
            lore.add(Msg.line("Boss: " + boss.title, boss.chat));
            lore.add(Msg.line("Dimension: " + boss.dimensionName, NamedTextColor.GRAY));
            lore.add(Msg.line("Summon: " + boss.coreName, NamedTextColor.GRAY));
        }
        lore.add(Msg.rule());
        lore.add(e == null ? Msg.line("\u2714 Available", NamedTextColor.GREEN, TextDecoration.BOLD)
                : e.owner().isEmpty() ? Msg.line("\u26A0 Dropped - claim it from the ground", NamedTextColor.YELLOW)
                : Msg.line("\u2716 Taken by " + e.ownerName(), NamedTextColor.RED, TextDecoration.BOLD));
        if (registry.owns(viewer, h)) {
            lore.add(Msg.line(registry.active(viewer) == h ? "\u27A4 Selected for F and Shift+F"
                    : "\u27A4 Click to select for F and Shift+F", NamedTextColor.GOLD));
        } else {
            meta.setEnchantmentGlintOverride(false);
        }
        meta.lore(lore);
        // The menu icon carries no serial, so it can never be claimed.
        meta.getPersistentDataContainer().remove(Items.SERIAL);
        meta.getPersistentDataContainer().remove(Items.HEART);
        stack.setItemMeta(meta);
        return stack;
    }
}
