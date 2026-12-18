package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Locale;

public enum Heart {
    AIR("Wind Dash", "Updraft", "No fall damage", NamedTextColor.WHITE),
    DIAMOND("Crystal Guard", "Shard Burst", "Resistance", NamedTextColor.AQUA),
    STRENGTH("Titan Rage", "Ground Slam", "Strength", NamedTextColor.DARK_RED),
    FIRE("Flame Wave", "Blazing Rush", "Fire resistance", NamedTextColor.GOLD),
    CREEPER("Blast Pulse", "Primed Leap", "Takes half explosion damage", NamedTextColor.GREEN),
    ENDER("Blink", "Void Grasp", "No ender pearl damage", NamedTextColor.DARK_PURPLE),
    ICE("Frost Nova", "Glacial Shield", "No freeze damage", NamedTextColor.DARK_AQUA),
    LIGHTNING("Thunder Strike", "Static Surge", "Speed, no lightning damage", NamedTextColor.YELLOW),
    VAMPIRE("Blood Drain", "Night Hunt", "Heals on damage dealt", NamedTextColor.RED),
    NATURE("Bloom", "Entangle", "Regeneration", NamedTextColor.DARK_GREEN),
    SHADOW("Shadow Step", "Darkness Veil", "Invisible while sneaking", NamedTextColor.DARK_GRAY),
    INFERNO("Inferno Blast", "Magma Rage", "Fire resistance", NamedTextColor.RED),
    ABYSS("Tidal Wave", "Abyss Prison", "Water breathing", NamedTextColor.BLUE),
    SOUL("Soul Drain", "Soul Storm", "Temporary regeneration", NamedTextColor.DARK_AQUA),
    ARCANE("Arcane Missile", "Rune Explosion", "Temporary speed", NamedTextColor.LIGHT_PURPLE),
    VOID("Void Rift", "Dimensional Collapse", "Temporary resistance", NamedTextColor.DARK_PURPLE);

    public final String first, second, passive;
    public final NamedTextColor color;

    Heart(String first, String second, String passive, NamedTextColor color) {
        this.first = first;
        this.second = second;
        this.passive = passive;
        this.color = color;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public String title() { return name().charAt(0) + id().substring(1) + " Heart"; }

    public boolean boss() { return ordinal() >= INFERNO.ordinal(); }

    public static Heart byId(String id) {
        if (id == null) return null;
        for (Heart h : values()) if (h.id().equals(id.toLowerCase(Locale.ROOT))) return h;
        return null;
    }
}
