package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class Events implements Listener {
    private final HeartSmp plugin;

    Events(HeartSmp plugin) {
        this.plugin = plugin;
    }

    private boolean owns(Player p, Heart h) {
        return plugin.registry().owns(p, h);
    }

    @EventHandler
    public void join(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        var config = plugin.getConfig();
        String url = config.getString("resource-pack.url", "");
        String sha1 = config.getString("resource-pack.sha1", "");
        if (!url.isBlank() && sha1.length() == 40) {
            try {
                p.setResourcePack(url, HexFormat.of().parseHex(sha1),
                        Component.text("Heart textures for heartsmplkbykingyashi", NamedTextColor.GOLD),
                        config.getBoolean("resource-pack.required", false));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("resource-pack.sha1 in config.yml is not a valid SHA-1.");
            }
        }
        p.discoverRecipes(plugin.recipeKeys());

        // One random starter heart the first time a player joins.
        Registry registry = plugin.registry();
        if (!registry.owned(p).isEmpty()) return;
        List<Heart> free = new ArrayList<>();
        for (Heart h : Heart.values()) if (!h.boss() && registry.entry(h) == null) free.add(h);
        if (free.isEmpty() || !registry.firstHeart(p)) return;
        Heart h = free.get(ThreadLocalRandom.current().nextInt(free.size()));
        registry.assign(h, p);
        p.sendMessage(Msg.prefix().append(Component.text("You received the " + h.title() + "! ", h.color, TextDecoration.BOLD))
                .append(Component.text("F and Shift+F use it, /uh info shows all hearts.", NamedTextColor.GRAY)));
    }

    @EventHandler
    public void interact(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null) return;
        Player p = event.getPlayer();

        Heart heart = Items.heartOf(item);
        if (heart != null) {
            event.setCancelled(true);
            claim(p, item, heart);
            return;
        }
        Bosses.Type core = Items.coreOf(item);
        if (core != null) {
            event.setCancelled(true);
            String problem = plugin.bosses().summonWithCore(p, core);
            if (problem != null) p.sendActionBar(Msg.say(problem, NamedTextColor.RED));
            else item.setAmount(item.getAmount() - 1);
        }
    }

    private void claim(Player p, ItemStack item, Heart heart) {
        Registry registry = plugin.registry();
        Registry.Entry e = registry.entry(heart);
        boolean real = e != null && e.owner().isEmpty() && e.serial().equals(Items.serialOf(item));
        item.setAmount(item.getAmount() - 1);
        if (!real) {
            p.sendMessage(Msg.say("That heart was a powerless copy.", NamedTextColor.RED));
            return;
        }
        registry.assign(heart, p);
        Bukkit.broadcast(Msg.prefix().append(Component.text(p.getName() + " claimed the " + heart.title() + "!",
                heart.color, TextDecoration.BOLD)));
    }

    @EventHandler
    public void swap(PlayerSwapHandItemsEvent event) {
        Player p = event.getPlayer();
        if (plugin.registry().active(p) == null) return;
        event.setCancelled(true);
        plugin.use(p, p.isSneaking() ? 2 : 1);
    }

    /** Every heart a player holds drops where they die. */
    @EventHandler
    public void death(PlayerDeathEvent event) {
        Player p = event.getEntity();
        for (Heart h : plugin.registry().owned(p)) plugin.dropHeart(h, p.getLocation());
    }

    @EventHandler(ignoreCancelled = true)
    public void damage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FALL && owns(p, Heart.AIR)
                || event.getDamageSource().getDamageType().equals(DamageType.ENDER_PEARL) && owns(p, Heart.ENDER)
                || cause == EntityDamageEvent.DamageCause.FREEZE && owns(p, Heart.ICE)
                || cause == EntityDamageEvent.DamageCause.LIGHTNING && owns(p, Heart.LIGHTNING)) {
            event.setCancelled(true);
        } else if ((cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) && owns(p, Heart.CREEPER)) {
            event.setDamage(event.getDamage() * 0.5);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dealt(EntityDamageByEntityEvent event) {
        Entity source = event.getDamager();
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) source = shooter;
        if (source instanceof Player p && p != event.getEntity() && owns(p, Heart.VAMPIRE)) {
            var max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            p.setHealth(Math.min(max == null ? 20 : max.getValue(), p.getHealth() + event.getFinalDamage() * 0.15));
        }
    }

    /** Hearts and cores can never be used up as crafting ingredients. */
    @EventHandler
    public void craft(PrepareItemCraftEvent event) {
        for (ItemStack stack : event.getInventory().getMatrix()) {
            if (stack != null && (Items.heartOf(stack) != null || Items.coreOf(stack) != null)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player p) || event.getClickedInventory() != event.getView().getTopInventory()) return;
        Heart h = menu.heartAt(event.getRawSlot());
        if (h == null || !plugin.registry().owns(p, h)) return;
        plugin.registry().select(p, h);
        p.sendMessage(Msg.prefix().append(Component.text("F and Shift+F now use the " + h.title() + ".", h.color)));
        Menu.open(plugin, p);
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }
}
