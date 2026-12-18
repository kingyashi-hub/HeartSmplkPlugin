package com.kingyashi.heartsmplkbykingyashi;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Abilities {
    private static final Map<String, Long> COOLDOWNS = new HashMap<>();

    /** Returns the seconds left on the cooldown, or 0 if the ability was cast. */
    static long cast(Player p, Heart h, int slot) {
        long now = System.currentTimeMillis();
        String key = p.getUniqueId() + h.id() + slot;
        long left = COOLDOWNS.getOrDefault(key, 0L) - now;
        if (left > 0) return (left + 999) / 1000;

        boolean a = slot == 1;
        int seconds = a ? 20 : 45;
        switch (h) {
            case AIR -> { if (a) launch(p, p.getLocation().getDirection().multiply(1.8)); else { launch(p, new Vector(0, 1.3, 0)); buff(p, PotionEffectType.SLOW_FALLING, 8, 0); } }
            case DIAMOND -> { if (a) { buff(p, PotionEffectType.RESISTANCE, 6, 2); buff(p, PotionEffectType.ABSORPTION, 15, 1); } else hit(p, 6, 8); }
            case STRENGTH -> { if (a) buff(p, PotionEffectType.STRENGTH, 8, 2); else for (LivingEntity t : hit(p, 6, 8)) push(t, new Vector(0, 0.9, 0)); }
            case FIRE -> { if (a) for (LivingEntity t : hit(p, 7, 6)) t.setFireTicks(120); else { launch(p, p.getLocation().getDirection().multiply(1.4)); buff(p, PotionEffectType.SPEED, 6, 2); } }
            case CREEPER -> { if (a) for (LivingEntity t : hit(p, 6, 10)) away(p, t, 1.4); else { launch(p, p.getLocation().getDirection().multiply(1.2).add(new Vector(0, 0.8, 0))); buff(p, PotionEffectType.SLOW_FALLING, 5, 0); } }
            case ENDER -> { if (a) blink(p, 12); else for (LivingEntity t : hit(p, 10, 4)) away(p, t, -1.2); }
            case ICE -> { if (a) for (LivingEntity t : hit(p, 7, 5)) { buff(t, PotionEffectType.SLOWNESS, 6, 3); t.setFreezeTicks(300); } else { buff(p, PotionEffectType.RESISTANCE, 8, 1); buff(p, PotionEffectType.ABSORPTION, 20, 2); } }
            case LIGHTNING -> { if (a) for (LivingEntity t : hit(p, 9, 4)) t.getWorld().strikeLightning(t.getLocation()); else { buff(p, PotionEffectType.SPEED, 10, 3); buff(p, PotionEffectType.HASTE, 10, 1); } }
            case VAMPIRE -> { if (a) heal(p, hit(p, 6, 6).size() * 3.0); else { buff(p, PotionEffectType.SPEED, 12, 1); buff(p, PotionEffectType.STRENGTH, 12, 0); buff(p, PotionEffectType.NIGHT_VISION, 30, 0); } }
            case NATURE -> { if (a) { heal(p, 10); buff(p, PotionEffectType.REGENERATION, 8, 1); } else for (LivingEntity t : hit(p, 8, 3)) { buff(t, PotionEffectType.SLOWNESS, 5, 6); buff(t, PotionEffectType.POISON, 5, 0); } }
            case SHADOW -> { if (a) { blink(p, 8); buff(p, PotionEffectType.INVISIBILITY, 4, 0); } else for (LivingEntity t : hit(p, 8, 4)) buff(t, PotionEffectType.DARKNESS, 6, 0); }
            case INFERNO -> { if (a) for (LivingEntity t : hit(p, 8, 12)) t.setFireTicks(160); else { buff(p, PotionEffectType.STRENGTH, 10, 2); buff(p, PotionEffectType.SPEED, 10, 1); } }
            case ABYSS -> { if (a) for (LivingEntity t : hit(p, 9, 8)) away(p, t, 1.8); else for (LivingEntity t : hit(p, 8, 4)) { buff(t, PotionEffectType.SLOWNESS, 5, 9); buff(t, PotionEffectType.WEAKNESS, 5, 1); } }
            case SOUL -> { if (a) heal(p, hit(p, 8, 8).size() * 4.0); else for (LivingEntity t : hit(p, 9, 10)) buff(t, PotionEffectType.WITHER, 6, 1); }
            case ARCANE -> { if (a) hit(p, 12, 10); else for (LivingEntity t : hit(p, 8, 12)) push(t, new Vector(0, 0.8, 0)); }
            case VOID -> { if (a) { for (LivingEntity t : hit(p, 10, 8)) away(p, t, -1.5); seconds = 25; } else { for (LivingEntity t : hit(p, 10, 14)) { buff(t, PotionEffectType.LEVITATION, 3, 1); buff(t, PotionEffectType.WEAKNESS, 8, 1); } seconds = 90; } }
        }
        COOLDOWNS.put(key, now + seconds * 1000L);
        show(p, h);
        return 0;
    }

    static void clear() { COOLDOWNS.clear(); }

    static void buff(LivingEntity e, PotionEffectType type, int seconds, int amplifier) {
        e.addPotionEffect(new PotionEffect(type, seconds * 20, amplifier, false, true, true));
    }

    private static void heal(Player p, double amount) {
        var max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        p.setHealth(Math.min(max == null ? 20 : max.getValue(), p.getHealth() + amount));
    }

    private static List<LivingEntity> hit(Player p, double radius, double damage) {
        List<LivingEntity> targets = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity t) || e instanceof ArmorStand || t.isDead()) continue;
            if (t instanceof Player o && (!p.getWorld().getPVP() || o.getGameMode() == GameMode.SPECTATOR
                    || o.getGameMode() == GameMode.CREATIVE)) continue;
            targets.add(t);
        }
        for (LivingEntity t : targets) t.damage(damage, p);
        return targets;
    }

    private static void push(Entity e, Vector v) {
        e.setVelocity(e.getVelocity().add(v));
    }

    private static void launch(Player p, Vector v) { push(p, v); }

    private static void away(Player p, LivingEntity t, double strength) {
        Vector d = t.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
        if (d.lengthSquared() < 0.0001) d = new Vector(0, 0, 1);
        push(t, d.normalize().multiply(strength).add(new Vector(0, 0.3, 0)));
    }

    private static void blink(Player p, int distance) {
        Vector look = p.getLocation().getDirection().normalize();
        Location best = p.getLocation();
        for (int i = 1; i <= distance; i++) {
            Location next = p.getLocation().add(look.clone().multiply(i));
            if (!next.getBlock().isPassable() || !next.clone().add(0, 1, 0).getBlock().isPassable()) break;
            best = next;
        }
        p.teleport(best);
    }

    private static void show(Player p, Heart h) {
        Particle particle = switch (h) {
            case AIR -> Particle.CLOUD;
            case DIAMOND, STRENGTH -> Particle.CRIT;
            case FIRE, INFERNO -> Particle.FLAME;
            case CREEPER -> Particle.EXPLOSION;
            case ENDER -> Particle.PORTAL;
            case ICE -> Particle.SNOWFLAKE;
            case LIGHTNING -> Particle.ELECTRIC_SPARK;
            case VAMPIRE -> Particle.DAMAGE_INDICATOR;
            case NATURE -> Particle.HAPPY_VILLAGER;
            case SHADOW -> Particle.LARGE_SMOKE;
            case ABYSS -> Particle.SPLASH;
            case SOUL -> Particle.SOUL;
            case ARCANE -> Particle.ENCHANT;
            case VOID -> Particle.REVERSE_PORTAL;
        };
        Sound sound = switch (h) {
            case AIR, NATURE, ARCANE, DIAMOND -> Sound.ENTITY_EVOKER_CAST_SPELL;
            case FIRE, INFERNO -> Sound.ENTITY_BLAZE_SHOOT;
            case ENDER, SHADOW, VOID -> Sound.ENTITY_ENDERMAN_TELEPORT;
            case ICE, ABYSS -> Sound.ENTITY_PLAYER_HURT_FREEZE;
            case STRENGTH, CREEPER, LIGHTNING -> Sound.BLOCK_ANVIL_LAND;
            case VAMPIRE, SOUL -> Sound.ENTITY_WITHER_SHOOT;
        };
        Location l = p.getLocation().add(0, 1, 0);
        p.getWorld().spawnParticle(particle, l, 60, 2, 1, 2, 0.05);
        p.getWorld().playSound(l, sound, SoundCategory.PLAYERS, 1f, 1f);
    }
}
