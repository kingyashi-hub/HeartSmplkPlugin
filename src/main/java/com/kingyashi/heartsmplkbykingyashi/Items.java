package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

/** Builds and reads heart and core items. The resource pack gives them their textures. */
final class Items {
    static NamespacedKey HEART, SERIAL, CORE;
    private static Plugin plugin;

    static void init(Plugin p) {
        plugin = p;
        HEART = new NamespacedKey(p, "heart");
        SERIAL = new NamespacedKey(p, "serial");
        CORE = new NamespacedKey(p, "core");
    }

    private static NamespacedKey model(String id) {
        return new NamespacedKey(Msg.BRAND, id);
    }

    static ItemStack heart(Heart h, String serial) {
        ItemStack stack = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Msg.line("\u2764 " + h.title(), h.color, TextDecoration.BOLD));
        meta.lore(List.of(
                Msg.line(h.boss() ? "\u2620 Boss heart" : "\u2726 Starter heart",
                        h.boss() ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GREEN),
                Msg.rule(),
                Msg.line("\u2726 Passive: " + h.passive, NamedTextColor.WHITE),
                Msg.line("[F] " + h.first, NamedTextColor.AQUA),
                Msg.line("[Shift+F] " + h.second, NamedTextColor.AQUA),
                Msg.line("\u2764 +5 max health", NamedTextColor.RED),
                Msg.rule(),
                Msg.line("\u27A4 Right-click to bind", NamedTextColor.DARK_GRAY)));
        meta.setItemModel(model(h.id() + "_heart"));
        meta.setEnchantmentGlintOverride(true);
        meta.setMaxStackSize(1);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(HEART, PersistentDataType.STRING, h.id());
        pdc.set(SERIAL, PersistentDataType.STRING, serial);
        stack.setItemMeta(meta);
        return stack;
    }

    static ItemStack core(Bosses.Type t) {
        ItemStack stack = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Msg.line("\u2620 " + t.coreName, t.chat, TextDecoration.BOLD));
        meta.lore(List.of(
                Msg.line("Summons the " + t.title, t.chat),
                Msg.line("Works in the " + t.dimensionName, NamedTextColor.GRAY),
                Msg.rule(),
                Msg.line("\u27A4 Right-click to use (one core is consumed)", NamedTextColor.DARK_GRAY)));
        meta.setItemModel(model(t.coreId));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(CORE, PersistentDataType.STRING, t.id());
        stack.setItemMeta(meta);
        return stack;
    }

    static Heart heartOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return Heart.byId(stack.getItemMeta().getPersistentDataContainer().get(HEART, PersistentDataType.STRING));
    }

    static String serialOf(ItemStack stack) {
        String s = stack.getItemMeta().getPersistentDataContainer().get(SERIAL, PersistentDataType.STRING);
        return s == null ? "" : s;
    }

    static Bosses.Type coreOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        String id = stack.getItemMeta().getPersistentDataContainer().get(CORE, PersistentDataType.STRING);
        return id == null ? null : Bosses.byId(id);
    }
}
