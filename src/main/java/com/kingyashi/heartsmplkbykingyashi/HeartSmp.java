package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

public class HeartSmp extends JavaPlugin {
    private Registry registry;
    private Bosses bosses;
    private NamespacedKey healthKey;
    private final List<NamespacedKey> recipeKeys = new ArrayList<>();
    private int cycle;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Items.init(this);
        healthKey = new NamespacedKey(this, "heart_health");
        registry = new Registry(getDataFolder());
        bosses = new Bosses(this);
        Bukkit.getPluginManager().registerEvents(new Events(this), this);
        Bukkit.getPluginManager().registerEvents(bosses, this);
        Commands commands = new Commands(this);
        getCommand("uh").setExecutor(commands);
        getCommand("uh").setTabCompleter(commands);
        registerRecipes();
        Bukkit.getScheduler().runTaskTimer(this, this::passives, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (bosses != null) bosses.removeAll();
        for (NamespacedKey key : recipeKeys) Bukkit.removeRecipe(key);
        recipeKeys.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            AttributeInstance health = p.getAttribute(Attribute.MAX_HEALTH);
            if (health != null) health.removeModifier(healthKey);
        }
        Abilities.clear();
    }

    Registry registry() { return registry; }

    Bosses bosses() { return bosses; }

    List<NamespacedKey> recipeKeys() { return recipeKeys; }

    private void registerRecipes() {
        for (Bosses.Type t : Bosses.Type.values()) {
            NamespacedKey key = new NamespacedKey(this, t.coreId);
            ShapelessRecipe r = new ShapelessRecipe(key, Items.core(t));
            switch (t) {
                case TITAN -> { r.addIngredient(4, Material.BLAZE_POWDER); r.addIngredient(4, Material.MAGMA_CREAM); r.addIngredient(1, Material.NETHERITE_SCRAP); }
                case LEVIATHAN -> { r.addIngredient(4, Material.PRISMARINE_SHARD); r.addIngredient(4, Material.NAUTILUS_SHELL); r.addIngredient(1, Material.HEART_OF_THE_SEA); }
                case GUARDIAN -> { r.addIngredient(4, Material.SOUL_SAND); r.addIngredient(4, Material.GHAST_TEAR); r.addIngredient(1, Material.ECHO_SHARD); }
                case ARCANIST -> { r.addIngredient(4, Material.AMETHYST_SHARD); r.addIngredient(4, Material.BOOK); r.addIngredient(1, Material.ENCHANTED_GOLDEN_APPLE); }
                case EMPEROR -> { r.addIngredient(4, Material.ENDER_PEARL); r.addIngredient(4, Material.DRAGON_BREATH); r.addIngredient(1, Material.NETHER_STAR); }
            }
            Bukkit.addRecipe(r);
            recipeKeys.add(key);
        }
    }

    /** F and Shift+F, or /uh use. */
    void use(Player p, int slot) {
        Heart h = registry.active(p);
        if (h == null) {
            p.sendActionBar(Msg.say("You have no heart.", NamedTextColor.RED));
            return;
        }
        long left = Abilities.cast(p, h, slot);
        String name = slot == 1 ? h.first : h.second;
        p.sendActionBar(left == 0
                ? Component.text("\u2726 " + name + " \u2726", h.color, TextDecoration.BOLD)
                : Component.text(name + " ready in " + left + "s", NamedTextColor.GRAY));
    }

    void switchHeart(Player p) {
        List<Heart> mine = registry.owned(p);
        if (mine.isEmpty()) {
            p.sendActionBar(Msg.say("You have no heart.", NamedTextColor.RED));
            return;
        }
        Heart next = mine.get((mine.indexOf(registry.active(p)) + 1) % mine.size());
        registry.select(p, next);
        p.sendActionBar(Component.text("\u2764 " + next.title(), next.color, TextDecoration.BOLD)
                .append(Component.text("   [F] " + next.first + "   [Shift+F] " + next.second, NamedTextColor.GRAY)));
    }

    /** Puts a heart on the ground as a claimable item. */
    void dropHeart(Heart h, Location at) {
        String serial = registry.release(h);
        Item item = at.getWorld().dropItem(at.clone().add(0, 0.5, 0), Items.heart(h, serial));
        item.setUnlimitedLifetime(true);
        item.setInvulnerable(true);
        item.setPickupDelay(60);
        Bukkit.broadcast(Msg.prefix().append(Component.text("The " + h.title() + " was dropped!", h.color, TextDecoration.BOLD)));
    }

    private void passive(Player p, PotionEffectType type, int seconds, int amplifier) {
        p.addPotionEffect(new PotionEffect(type, seconds * 20, amplifier, true, false, true));
    }

    private void passives() {
        cycle++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead()) continue;
            List<Heart> mine = registry.owned(p);
            // Every heart adds 5 maximum health (2.5 hearts).
            AttributeInstance health = p.getAttribute(Attribute.MAX_HEALTH);
            if (health != null) {
                AttributeModifier current = health.getModifier(healthKey);
                double have = current == null ? 0 : current.getAmount();
                double want = 5.0 * mine.size();
                if (want != have) {
                    if (current != null) health.removeModifier(healthKey);
                    if (want > 0) health.addTransientModifier(new AttributeModifier(healthKey, want, AttributeModifier.Operation.ADD_NUMBER));
                    if (want > have) p.setHealth(Math.min(health.getValue(), p.getHealth() + (want - have)));
                }
            }
            for (Heart h : mine) {
                switch (h) {
                    case DIAMOND -> passive(p, PotionEffectType.RESISTANCE, 3, 0);
                    case STRENGTH -> passive(p, PotionEffectType.STRENGTH, 3, 0);
                    case FIRE, INFERNO -> passive(p, PotionEffectType.FIRE_RESISTANCE, 3, 0);
                    case LIGHTNING -> passive(p, PotionEffectType.SPEED, 3, 0);
                    case NATURE -> passive(p, PotionEffectType.REGENERATION, 3, 0);
                    case ABYSS -> passive(p, PotionEffectType.WATER_BREATHING, 3, 0);
                    case SHADOW -> { if (p.isSneaking()) passive(p, PotionEffectType.INVISIBILITY, 2, 0); }
                    // Temporary powers: 6 seconds out of every 20.
                    case SOUL -> { if (cycle % 20 == 0) passive(p, PotionEffectType.REGENERATION, 6, 1); }
                    case ARCANE -> { if (cycle % 20 == 0) passive(p, PotionEffectType.SPEED, 6, 1); }
                    case VOID -> { if (cycle % 20 == 0) passive(p, PotionEffectType.RESISTANCE, 6, 1); }
                    default -> { }
                }
            }
        }
    }
}
