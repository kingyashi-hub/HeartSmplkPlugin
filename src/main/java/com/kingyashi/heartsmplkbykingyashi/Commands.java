package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class Commands implements CommandExecutor, TabCompleter {
    private final HeartSmp plugin;

    Commands(HeartSmp plugin) {
        this.plugin = plugin;
    }

    private static final List<String> PLAYER_SUBS = List.of("info", "hearts", "owner", "use", "switch", "drop", "transfer", "bosses");
    private static final List<String> ADMIN_SUBS = List.of("registry", "give", "revoke", "boss", "reload");

    private static List<String> hearts() {
        return Arrays.stream(Heart.values()).map(Heart::id).toList();
    }

    private static List<String> bossIds() {
        return Arrays.stream(Bosses.Type.values()).map(Bosses.Type::id).toList();
    }

    private static void say(CommandSender to, String text, NamedTextColor color) {
        to.sendMessage(Msg.say(text, color));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        boolean admin = sender.hasPermission("heartsmp.admin");
        if (ADMIN_SUBS.contains(sub) && !admin) {
            say(sender, "You need operator permission for that.", NamedTextColor.RED);
            return true;
        }
        Registry registry = plugin.registry();
        switch (sub) {
            case "info" -> {
                if (args.length >= 2) {
                    Heart h = Heart.byId(args[1]);
                    if (h == null) return unknown(sender);
                    sender.sendMessage(Component.text("\u2764 " + h.title(), h.color, TextDecoration.BOLD)
                            .append(Component.text("  Passive: " + h.passive + " | F: " + h.first
                                    + " | Shift+F: " + h.second, NamedTextColor.GRAY)));
                } else if (sender instanceof Player p) {
                    Menu.open(plugin, p);
                } else {
                    say(sender, "Only players can open the menu.", NamedTextColor.RED);
                }
            }
            case "hearts", "registry" -> list(sender);
            case "owner" -> {
                Heart h = args.length >= 2 ? Heart.byId(args[1]) : null;
                if (h == null) return unknown(sender);
                say(sender, h.title() + ": " + owner(h), NamedTextColor.GRAY);
            }
            case "use" -> {
                if (!(sender instanceof Player p)) return true;
                int slot = args.length >= 2 && args[1].equals("2") ? 2 : 1;
                plugin.use(p, slot);
            }
            case "switch" -> {
                if (sender instanceof Player p) plugin.switchHeart(p);
            }
            case "drop" -> {
                if (!(sender instanceof Player p)) return true;
                Heart h = registry.active(p);
                if (h == null) say(sender, "You have no heart.", NamedTextColor.RED);
                else plugin.dropHeart(h, p.getLocation());
            }
            case "transfer" -> {
                if (!(sender instanceof Player from)) return true;
                Player to = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : null;
                Heart h = args.length >= 3 ? Heart.byId(args[2]) : null;
                if (to == null || h == null) return unknown(sender);
                if (!registry.owns(from, h)) say(sender, "You do not own that heart.", NamedTextColor.RED);
                else {
                    registry.assign(h, to);
                    say(sender, "Transferred the " + h.title() + " to " + to.getName() + ".", NamedTextColor.GREEN);
                    say(to, from.getName() + " gave you the " + h.title() + ".", h.color);
                }
            }
            case "bosses" -> {
                say(sender, "Bosses", NamedTextColor.GOLD);
                for (Bosses.Type t : Bosses.Type.values()) {
                    sender.sendMessage(Component.text(" \u2620 " + t.title, t.chat, TextDecoration.BOLD)
                            .append(Component.text("  " + t.dimensionName + " | " + t.coreName + " | " + t.reward.title()
                                    + (plugin.bosses().alive(t) ? " | AWAKE" : ""), NamedTextColor.GRAY)));
                }
            }
            case "give" -> {
                Player to = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : null;
                Heart h = args.length >= 3 ? Heart.byId(args[2]) : null;
                if (to == null || h == null) return unknown(sender);
                if (registry.entry(h) != null) say(sender, "Already claimed or dropped. Revoke it first.", NamedTextColor.RED);
                else {
                    registry.assign(h, to);
                    say(sender, "Given.", NamedTextColor.GREEN);
                }
            }
            case "revoke" -> {
                Heart h = args.length >= 2 ? Heart.byId(args[1]) : null;
                if (h == null) return unknown(sender);
                registry.revoke(h);
                say(sender, h.title() + " is available again.", NamedTextColor.GREEN);
            }
            case "boss" -> boss(sender, args);
            case "reload" -> {
                plugin.reloadConfig();
                say(sender, "Config reloaded.", NamedTextColor.GREEN);
            }
            default -> unknown(sender);
        }
        return true;
    }

    private void boss(CommandSender sender, String[] args) {
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (action.equals("core")) {
            Player to = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : null;
            Bosses.Type t = args.length >= 4 ? Bosses.byId(args[3]) : null;
            if (to == null || t == null) {
                unknown(sender);
                return;
            }
            to.getInventory().addItem(Items.core(t)).values().forEach(left -> to.getWorld().dropItem(to.getLocation(), left));
            return;
        }
        Bosses.Type t = args.length >= 3 ? Bosses.byId(args[2]) : null;
        if (t == null || !(action.equals("spawn") || action.equals("remove"))) {
            unknown(sender);
            return;
        }
        if (action.equals("remove")) {
            plugin.bosses().remove(t);
        } else if (sender instanceof Player p) {
            if (!plugin.bosses().spawn(t, p.getLocation())) say(sender, "That boss is already awake.", NamedTextColor.RED);
        } else {
            say(sender, "Run this as a player.", NamedTextColor.RED);
        }
    }

    private boolean unknown(CommandSender sender) {
        say(sender, "Unknown or missing argument. Try /uh info", NamedTextColor.RED);
        return true;
    }

    private String owner(Heart h) {
        Registry.Entry e = plugin.registry().entry(h);
        return e == null ? "available" : e.owner().isEmpty() ? "dropped, unclaimed" : e.ownerName();
    }

    private void list(CommandSender sender) {
        for (Heart h : Heart.values()) {
            sender.sendMessage(Component.text("\u2764 " + h.title(), h.color, TextDecoration.BOLD)
                    .append(Component.text((h.boss() ? " [boss]" : "") + "  " + owner(h), NamedTextColor.GRAY)));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean admin = sender.hasPermission("heartsmp.admin");
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.addAll(PLAYER_SUBS);
            if (admin) out.addAll(ADMIN_SUBS);
        } else {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (args.length == 2 && (sub.equals("info") || sub.equals("owner") || sub.equals("revoke"))) out.addAll(hearts());
            else if (args.length == 2 && sub.equals("use")) out.addAll(List.of("1", "2"));
            else if (args.length == 2 && (sub.equals("transfer") || sub.equals("give"))) Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
            else if (args.length == 3 && (sub.equals("transfer") || sub.equals("give"))) out.addAll(hearts());
            else if (sub.equals("boss") && admin) {
                if (args.length == 2) out.addAll(List.of("spawn", "remove", "core"));
                else if (args.length == 3 && args[1].equalsIgnoreCase("core")) Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                else if (args.length == 3 || args.length == 4) out.addAll(bossIds());
            }
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(typed));
        return out;
    }
}
