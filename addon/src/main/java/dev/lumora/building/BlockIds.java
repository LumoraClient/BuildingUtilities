package dev.lumora.building;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Block ids as the player types them in the settings ({@code stone}, {@code minecraft:oak_door}). */
final class BlockIds {
    private BlockIds() {
    }

    /** {@code "Stone"} → {@code "minecraft:stone"}; empty for blank input. */
    static String normalize(String id) {
        String s = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) {
            return "";
        }
        return s.indexOf(':') >= 0 ? s : "minecraft:" + s;
    }

    /** A comma or space separated list of block ids, normalized, without duplicates. */
    static Set<String> list(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text == null) {
            return out;
        }
        for (String part : text.split("[,;\\s]+")) {
            String id = normalize(part);
            if (!id.isEmpty()) {
                out.add(id);
            }
        }
        return out;
    }
}
