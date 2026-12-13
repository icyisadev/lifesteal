package com.icy.lifesteal.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Pattern;

/** Turns "&c" / "&#FF4545" / bare "#FF4545" strings into Adventure components. */
public final class Text {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .build();

    // "#FF0000" that isn't already written as "&#FF0000"
    private static final Pattern BARE_HEX = Pattern.compile("(?<!&)#([0-9A-Fa-f]{6})");

    private Text() {
    }

    public static Component color(String input) {
        if (input == null) return Component.empty();
        return SERIALIZER.deserialize(BARE_HEX.matcher(input).replaceAll("&#$1"));
    }

    /** Same as {@link #color(String)} but never italic (item names / lore). */
    public static Component item(String input) {
        return color(input).decoration(TextDecoration.ITALIC, false);
    }
}
