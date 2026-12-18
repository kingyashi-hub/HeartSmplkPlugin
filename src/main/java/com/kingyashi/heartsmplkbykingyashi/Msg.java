package com.kingyashi.heartsmplkbykingyashi;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/** One look for every message the plugin sends. */
final class Msg {
    static final String BRAND = "heartsmplkbykingyashi";

    static Component prefix() {
        return Component.text("\u2764 ", NamedTextColor.RED)
                .append(Component.text(BRAND, NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text(" \u00BB ", NamedTextColor.DARK_GRAY));
    }

    static Component say(String text, NamedTextColor color) {
        return prefix().append(Component.text(text, color));
    }

    static Component say(String text) {
        return say(text, NamedTextColor.GRAY);
    }

    static Component title() {
        return Component.text("\u2764 " + BRAND + " \u2764", NamedTextColor.GOLD, TextDecoration.BOLD);
    }

    /** A tooltip line with no italics. */
    static Component line(String text, NamedTextColor color, TextDecoration... decorations) {
        Component c = Component.text(text, color).decoration(TextDecoration.ITALIC, false);
        for (TextDecoration d : decorations) c = c.decoration(d, true);
        return c;
    }

    static Component rule() {
        return line("\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC\u25AC", NamedTextColor.DARK_GRAY);
    }
}
