package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** The five bosses, built on enlarged vanilla mobs. */
public class Bosses implements Listener {
    enum Move { LINE, METEORS, RING, WAVE, MARKS, PULL, SUMMON, CLONES, TELEPORT, RAGE, SHIELD, HEAL }

    enum Type {
        TITAN("Infernal Titan", "infernal_core", "Infernal Core", Heart.INFERNO, 500, 2.6, 12,
                World.Environment.NETHER, "Nether", NamedTextColor.GOLD, BossBar.Color.RED, BossBar.Overlay.NOTCHED_6,
                new double[]{0.66, 0.30},
                new String[]{"Fire Wave", "Meteor Shower", "Lava Burst", "Infernal Rage", "Fire Resistance"},
                new Move[]{Move.LINE, Move.METEORS, Move.RING, Move.RAGE, Move.SHIELD}),
        LEVIATHAN("Abyssal Leviathan", "abyssal_core", "Abyssal Core", Heart.ABYSS, 450, 3.6, 10,
                World.Environment.NORMAL, "Overworld", NamedTextColor.AQUA, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_12,
                new double[]{0.66, 0.33},
                new String[]{"Tsunami", "Whirlpool", "Water Prison", "Deep Roar", "Underwater Regeneration"},
                new Move[]{Move.WAVE, Move.PULL, Move.MARKS, Move.RING, Move.HEAL}),
        GUARDIAN("Soul Guardian", "soul_core", "Soul Core", Heart.SOUL, 400, 1.25, 9,
                World.Environment.NORMAL, "Overworld", NamedTextColor.DARK_AQUA, BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_10,
                new double[]{0.66, 0.33},
                new String[]{"Soul Drain", "Shadow Teleport", "Soul Explosion", "Phantom Summon", "Soul Shield"},
                new Move[]{Move.LINE, Move.TELEPORT, Move.WAVE, Move.SUMMON, Move.SHIELD}),
        ARCANIST("Ancient Arcanist", "arcane_core", "Arcane Core", Heart.ARCANE, 350, 1.5, 8,
                World.Environment.NORMAL, "Overworld", NamedTextColor.YELLOW, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_20,
                new double[]{0.66, 0.33},
                new String[]{"Arcane Bolt", "Gravity Field", "Magic Clone", "Healing Spell", "Rune Storm"},
                new Move[]{Move.LINE, Move.PULL, Move.CLONES, Move.HEAL, Move.METEORS}),
        EMPEROR("Void Emperor", "void_core", "Void Core", Heart.VOID, 800, 3.1, 16,
                World.Environment.THE_END, "End", NamedTextColor.LIGHT_PURPLE, BossBar.Color.PINK, BossBar.Overlay.PROGRESS,
                new double[]{0.75, 0.50, 0.25},
                new String[]{"Void Rift", "Dark Pulse", "Void Clone", "Dimension Shift", "Emperor's Awakening"},
                new Move[]{Move.PULL, Move.WAVE, Move.CLONES, Move.TELEPORT, Move.RAGE});

        final String title, coreId, coreName, dimensionName;
        final Heart reward;
        final double health, scale;
        final double damage;
        final World.Environment dimension;
        final NamedTextColor chat;
        final BossBar.Color color;
        final BossBar.Overlay overlay;
        final double[] thresholds;
        final String[] names;
        final Move[] moves;

        Type(String title, String coreId, String coreName, Heart reward, double health, double scale, double damage,
             World.Environment dimension, String dimensionName, NamedTextColor chat, BossBar.Color color,
             BossBar.Overlay overlay, double[] thresholds, String[] names, Move[] moves) {
            this.title = title;
            this.coreId = coreId;
            this.coreName = coreName;
            this.reward = reward;
            this.health = health;
            this.scale = scale;
            this.damage = damage;
            this.dimension = dimension;
            this.dimensionName = dimensionName;
            this.chat = chat;
            this.color = color;
            this.overlay = overlay;
            this.thresholds = thresholds;
            this.names = names;
            this.moves = moves;
        }

        String id() { return name().toLowerCase(Locale.ROOT); }

        EntityType body() {
            return switch (this) {
                case TITAN -> EntityType.HUSK;
                case LEVIATHAN -> EntityType.ELDER_GUARDIAN;
                case GUARDIAN -> EntityType.WITHER_SKELETON;
                case ARCANIST -> EntityType.EVOKER;
                case EMPEROR -> EntityType.VINDICATOR;
            };
        }

        EntityType minion() {
            return switch (this) {
                case TITAN -> EntityType.BLAZE;
                case LEVIATHAN -> EntityType.DROWNED;
                case GUARDIAN, ARCANIST -> EntityType.VEX;
                case EMPEROR -> EntityType.ENDERMITE;
            };
        }

        EntityType cloneBody() {
            return this == ARCANIST ? EntityType.ILLUSIONER : EntityType.VINDICATOR;
        }

        Particle particle() {
            return switch (this) {
                case TITAN -> Particle.FLAME;
                case LEVIATHAN -> Particle.SPLASH;
                case GUARDIAN -> Particle.SOUL_FIRE_FLAME;
                case ARCANIST -> Particle.END_ROD;
                case EMPEROR -> Particle.REVERSE_PORTAL;
            };
        }

        PotionEffectType curse() {
            return switch (this) {
                case TITAN -> PotionEffectType.WEAKNESS;
                case LEVIATHAN -> PotionEffectType.SLOWNESS;
                case GUARDIAN -> PotionEffectType.WITHER;
                case ARCANIST -> PotionEffectType.LEVITATION;
                case EMPEROR -> PotionEffectType.DARKNESS;
            };
        }

        Sound sound() {
            return switch (this) {
                case TITAN -> Sound.ENTITY_BLAZE_SHOOT;
                case LEVIATHAN -> Sound.ENTITY_ELDER_GUARDIAN_CURSE;
                case GUARDIAN -> Sound.ENTITY_WITHER_SHOOT;
                case ARCANIST -> Sound.ENTITY_EVOKER_CAST_SPELL;
                case EMPEROR -> Sound.ENTITY_ENDERMAN_TELEPORT;
            };
        }

        Material bonusLoot() {
            return switch (this) {
                case TITAN -> Material.NETHERITE_SCRAP;
                case LEVIATHAN -> Material.HEART_OF_THE_SEA;
                case GUARDIAN -> Material.ECHO_SHARD;
                case ARCANIST -> Material.ENCHANTED_GOLDEN_APPLE;
                case EMPEROR -> Material.NETHER_STAR;
            };
        }
    }

    static Type forHeart(Heart h) {
        for (Type t : Type.values()) if (t.reward == h) return t;
        return null;
    }

    static Type byId(String id) {
        for (Type t : Type.values()) if (t.id().equalsIgnoreCase(id)) return t;
        return null;
    }

    /** A marked area that hurts when its warning ends. */
    private record Strike(long time, Location pos, double radius, boolean jumpable) {}

    private static final class Fight {
        final Type type;
        final Mob mob;
        final Location home;
        final BossBar bar;
        final Map<UUID, Double> damage = new HashMap<>();
        final List<Strike> strikes = new ArrayList<>();
        final List<LivingEntity> minions = new ArrayList<>();
        final Set<UUID> viewers = new HashSet<>();
        int phase = 1, attack, emptyTicks;

        Fight(Type type, Mob mob) {
            this.type = type;
            this.mob = mob;
            this.home = mob.getLocation().clone();
            this.bar = BossBar.bossBar(Component.text("\u2620 " + type.title + " \u2620", type.chat, TextDecoration.BOLD),
                    1f, type.color, type.overlay);
        }
    }

    private final HeartSmp plugin;
    private final NamespacedKey bossKey;
    private final Map<UUID, Fight> fights = new HashMap<>();
    private final Map<Type, Long> readyAt = new EnumMap<>(Type.class);
    private long ticks;

    Bosses(HeartSmp plugin) {
        this.plugin = plugin;
        this.bossKey = new NamespacedKey(plugin, "boss");
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    boolean alive(Type type) {
        return fights.values().stream().anyMatch(f -> f.type == type);
    }

    /** Returns why the core cannot be used, or null once the boss has been summoned. */
    String summonWithCore(Player p, Type type) {
        if (p.getWorld().getEnvironment() != type.dimension) return "This core only works in the " + type.dimensionName + ".";
        if (alive(type)) return "The " + type.title + " is already awake.";
        if (System.currentTimeMillis() < readyAt.getOrDefault(type, 0L)) return "The " + type.title + " is still resting.";
        Vector look = p.getLocation().getDirection().setY(0);
        if (look.lengthSquared() < 0.0001) look = new Vector(0, 0, 1);
        Location at = p.getLocation().add(look.normalize().multiply(5));
        return spawn(type, at) ? null : "The summoning failed.";
    }

    boolean spawn(Type type, Location at) {
        if (alive(type)) return false;
        World world = at.getWorld();
        if (!(world.spawnEntity(at, type.body(), false) instanceof Mob mob)) return false;
        if (mob instanceof Ageable ageable) ageable.setAdult();
        int players = Math.max(1, near(world, at, 48).size());
        set(mob, Attribute.MAX_HEALTH, Math.min(1024, type.health * (1 + 0.4 * (players - 1))));
        set(mob, Attribute.SCALE, type.scale);
        set(mob, Attribute.ATTACK_DAMAGE, type.damage);
        set(mob, Attribute.FOLLOW_RANGE, 48);
        set(mob, Attribute.KNOCKBACK_RESISTANCE, 1);
        mob.setHealth(mob.getAttribute(Attribute.MAX_HEALTH).getValue());
        mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false));
        if (type == Type.GUARDIAN) mob.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
        if (type == Type.EMPEROR) mob.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_AXE));
        mob.customName(Component.text(type.title, type.chat));
        mob.setCustomNameVisible(true);
        mob.setPersistent(true);
        mob.setRemoveWhenFarAway(false);
        mob.setCanPickupItems(false);
        mob.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, type.id());
        fights.put(mob.getUniqueId(), new Fight(type, mob));
        Bukkit.broadcast(Msg.prefix().append(Component.text("\u2620 The " + type.title + " has awakened! \u2620",
                type.chat, TextDecoration.BOLD)));
        world.playSound(at, Sound.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 3f, 0.8f);
        return true;
    }

    void remove(Type type) {
        for (Fight f : new ArrayList<>(fights.values())) if (f.type == type) f.mob.remove();
    }

    void removeAll() {
        for (Fight f : new ArrayList<>(fights.values())) {
            end(f);
            f.mob.remove();
        }
        fights.clear();
    }

    private static void set(LivingEntity e, Attribute attribute, double value) {
        AttributeInstance instance = e.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static double maxHealth(LivingEntity e) {
        AttributeInstance i = e.getAttribute(Attribute.MAX_HEALTH);
        return i == null ? 20 : i.getValue();
    }

    private static void heal(LivingEntity e, double amount) {
        e.setHealth(Math.min(maxHealth(e), e.getHealth() + amount));
    }

    private static List<Player> near(World world, Location pos, double range) {
        List<Player> list = new ArrayList<>();
        for (Player p : world.getPlayers()) {
            if (!p.isDead() && p.getGameMode() != GameMode.SPECTATOR && p.getLocation().distanceSquared(pos) < range * range) list.add(p);
        }
        return list;
    }

    private void end(Fight f) {
        for (UUID id : f.viewers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(f.bar);
        }
        f.viewers.clear();
        f.minions.forEach(Entity::remove);
    }

    private int phaseOf(Fight f) {
        double fraction = f.mob.getHealth() / maxHealth(f.mob);
        int phase = 1;
        for (double t : f.type.thresholds) if (fraction <= t) phase++;
        return phase;
    }

    private void tick() {
        ticks++;
        for (Iterator<Fight> it = fights.values().iterator(); it.hasNext(); ) {
            Fight f = it.next();
            if (!f.mob.isValid()) {
                end(f);
                it.remove();
                continue;
            }
            World world = f.mob.getWorld();
            List<Player> players = near(world, f.home, 48);
            f.emptyTicks = players.isEmpty() ? f.emptyTicks + 1 : 0;
            if (f.emptyTicks > 600) {
                f.mob.remove();
                continue;
            }
            f.bar.progress((float) Math.max(0, Math.min(1, f.mob.getHealth() / maxHealth(f.mob))));
            for (Player p : world.getPlayers()) {
                if (players.contains(p)) {
                    if (f.viewers.add(p.getUniqueId())) p.showBossBar(f.bar);
                } else if (f.viewers.remove(p.getUniqueId())) {
                    p.hideBossBar(f.bar);
                }
            }
            if (f.type == Type.LEVIATHAN && ticks % 20 == 0 && f.mob.isInWater()) heal(f.mob, maxHealth(f.mob) * 0.006);
            resolve(world, f);

            List<Player> targets = players.stream().filter(p -> p.getGameMode() != GameMode.CREATIVE).toList();
            if (targets.isEmpty()) continue;
            Player target = targets.get(ThreadLocalRandom().nextInt(targets.size()));
            if (ticks % 100 == 0) f.mob.setTarget(target);
            // Arena limit: the boss cannot be led away.
            if (f.mob.getLocation().distance(f.home) > 32) f.mob.teleport(f.home);

            int phase = phaseOf(f);
            if (phase > f.phase) {
                f.phase = phase;
                for (Player p : players) {
                    p.sendActionBar(Component.text("\u2726 " + f.type.title + " - phase " + f.phase + " \u2726",
                            f.type.chat, TextDecoration.BOLD));
                }
                world.playSound(f.mob.getLocation(), Sound.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1f, 1.2f);
                // Titan rage below 30% and the Emperor's final phase below 25% are the last phase.
                if (phase == f.type.thresholds.length + 1) {
                    f.mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1, false, false));
                    f.mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, 0, false, false));
                }
                if (f.type == Type.GUARDIAN) summon(f, target);
            }
            if (ticks % Math.max(40, 110 - f.phase * 15) == 0) {
                int index = f.attack++ % 5;
                for (Player p : players) {
                    p.sendActionBar(Component.text("\u26A0 " + f.type.names[index] + " \u26A0", f.type.chat, TextDecoration.BOLD));
                }
                world.playSound(f.mob.getLocation(), f.type.sound(), SoundCategory.HOSTILE, 2f, 0.7f);
                perform(f, f.type.moves[index], target, targets);
            }
        }
    }

    private static Random ThreadLocalRandom() {
        return java.util.concurrent.ThreadLocalRandom.current();
    }

    private void perform(Fight f, Move move, Player target, List<Player> targets) {
        Location boss = f.mob.getLocation();
        World world = boss.getWorld();
        switch (move) {
            // Shockwave: jump over it.
            case RING -> f.strikes.add(new Strike(ticks + 30, boss, 6 + f.phase, true));
            // Huge wave: run out of its reach.
            case WAVE -> f.strikes.add(new Strike(ticks + 45, boss, 9 + f.phase, false));
            // A mark under every player: step away.
            case MARKS -> targets.forEach(p -> f.strikes.add(new Strike(ticks + 35, p.getLocation(), 3, false)));
            // A line of blasts toward one player: step aside.
            case LINE -> {
                Vector step = target.getLocation().toVector().subtract(boss.toVector()).setY(0);
                if (step.lengthSquared() < 0.0001) step = new Vector(0, 0, 1);
                step.normalize().multiply(3);
                for (int i = 1; i <= 8; i++) f.strikes.add(new Strike(ticks + 25 + i * 3L, boss.clone().add(step.clone().multiply(i)), 2, false));
            }
            // Falling projectiles around the players.
            case METEORS -> targets.forEach(p -> {
                for (int i = 0; i < 3; i++) {
                    Location spot = p.getLocation().add((ThreadLocalRandom().nextDouble() - 0.5) * 12, 0,
                            (ThreadLocalRandom().nextDouble() - 0.5) * 12);
                    f.strikes.add(new Strike(ticks + 30 + i * 10L, spot, 2.5, false));
                }
            });
            // Drags players in, then slams.
            case PULL -> {
                for (Player p : near(world, boss, 24)) {
                    Vector in = boss.toVector().subtract(p.getLocation().toVector()).setY(0);
                    if (in.lengthSquared() < 0.0001) continue;
                    p.setVelocity(in.normalize().multiply(1.1).setY(0.35));
                }
                f.strikes.add(new Strike(ticks + 45, boss, 6, false));
            }
            case SUMMON -> summon(f, target);
            case CLONES -> {
                f.minions.removeIf(m -> !m.isValid());
                for (int i = 0; i < 2 && f.minions.size() < 6; i++) {
                    Location at = target.getLocation().add(i == 0 ? 3 : -3, 0, 0);
                    if (!(world.spawnEntity(at, f.type.cloneBody(), false) instanceof Mob clone)) return;
                    if (clone instanceof Ageable ageable) ageable.setAdult();
                    set(clone, Attribute.MAX_HEALTH, 30);
                    set(clone, Attribute.SCALE, f.type.scale * 0.5);
                    clone.setHealth(30);
                    clone.customName(Component.text(f.type == Type.ARCANIST ? "Illusion" : "Void Clone", f.type.chat));
                    if (f.type == Type.EMPEROR) clone.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_AXE));
                    clone.setTarget(target);
                    f.minions.add(clone);
                }
            }
            case TELEPORT -> {
                f.mob.teleport(target.getLocation().add(2, 0, 2));
                f.strikes.add(new Strike(ticks + 25, f.mob.getLocation(), 5, true));
            }
            case RAGE -> {
                f.mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160, 1));
                f.mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160, 1));
            }
            case SHIELD -> f.mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 2));
            case HEAL -> heal(f.mob, maxHealth(f.mob) * (f.mob.isInWater() ? 0.05 : 0.025));
        }
    }

    private void resolve(World world, Fight f) {
        for (Iterator<Strike> it = f.strikes.iterator(); it.hasNext(); ) {
            Strike s = it.next();
            Location c = s.pos();
            if (ticks < s.time()) {
                if (ticks % 4 == 0) {
                    for (int i = 0; i < 24; i++) {
                        double angle = i * Math.PI / 12;
                        world.spawnParticle(f.type.particle(), c.getX() + Math.cos(angle) * s.radius(), c.getY() + 0.2,
                                c.getZ() + Math.sin(angle) * s.radius(), 1, 0, 0, 0, 0);
                    }
                }
                continue;
            }
            world.spawnParticle(f.type.particle(), c.getX(), c.getY() + 0.5, c.getZ(), 80, s.radius() / 2, 0.5, s.radius() / 2, 0.1);
            world.playSound(c, f.type.sound(), SoundCategory.HOSTILE, 1f, 0.6f);
            for (Player p : near(world, c, s.radius())) {
                if (s.jumpable() && !p.isOnGround()) continue;
                p.damage(f.type.damage, f.mob);
                p.addPotionEffect(new PotionEffect(f.type.curse(), 60, 0));
                if (f.type == Type.TITAN) p.setFireTicks(80);
                if (f.type == Type.GUARDIAN) heal(f.mob, 4);
            }
            it.remove();
        }
    }

    private void summon(Fight f, Player target) {
        f.minions.removeIf(m -> !m.isValid());
        World world = f.mob.getWorld();
        for (int i = 0; i < f.phase + 1 && f.minions.size() < 6; i++) {
            Location at = f.mob.getLocation().add(i - 1, 1, 2);
            if (!(world.spawnEntity(at, f.type.minion(), false) instanceof Mob m)) return;
            m.setTarget(target);
            f.minions.add(m);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void damaged(EntityDamageByEntityEvent event) {
        Fight f = fights.get(event.getEntity().getUniqueId());
        if (f == null) return;
        Entity source = event.getDamager();
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) source = shooter;
        if (source instanceof Player p) f.damage.merge(p.getUniqueId(), event.getFinalDamage(), Double::sum);
    }

    @EventHandler
    public void died(EntityDeathEvent event) {
        Fight f = fights.remove(event.getEntity().getUniqueId());
        if (f == null) return;
        end(f);
        readyAt.put(f.type, System.currentTimeMillis() + plugin.getConfig().getLong("boss-respawn-minutes", 30) * 60_000L);
        Location at = f.mob.getLocation();
        at.getWorld().spawnParticle(Particle.EXPLOSION, at.clone().add(0, 2, 0), 40, 2, 2, 2, 0);
        Registry registry = plugin.registry();
        // Each player can win each boss heart only once.
        Player winner = f.damage.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
                .map(e -> Bukkit.getPlayer(e.getKey()))
                .filter(p -> p != null && !registry.had(p.getUniqueId(), f.type.reward)).findFirst().orElse(null);
        Component result = Component.text("The " + f.type.title + " was defeated!", f.type.chat, TextDecoration.BOLD);
        if (winner != null && registry.entry(f.type.reward) == null) {
            registry.assign(f.type.reward, winner);
            result = result.append(Component.text("  " + winner.getName() + " won the " + f.type.reward.title() + "!",
                    NamedTextColor.GOLD, TextDecoration.BOLD));
        }
        Bukkit.broadcast(Msg.prefix().append(result));
        event.getDrops().clear();
        event.getDrops().add(new ItemStack(Material.DIAMOND, 8));
        event.getDrops().add(new ItemStack(f.type.bonusLoot(), 2));
    }

    /** A boss never survives a restart or chunk unload as an ordinary mob. */
    @EventHandler
    public void loaded(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e.getPersistentDataContainer().has(bossKey, PersistentDataType.STRING) && !fights.containsKey(e.getUniqueId())) {
                e.remove();
            }
        }
    }
}
