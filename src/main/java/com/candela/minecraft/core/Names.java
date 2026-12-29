package com.candela.minecraft.core;

import java.util.Locale;

/** Readable names for dimensions and biomes, for the line Candela shows under the game. */
public final class Names {
    private Names() {
    }

    /** {@code minecraft:dark_forest} → "Dark Forest", {@code mymod:caves/deep_dark} → "Deep Dark". */
    public static String title(String id) {
        if (id == null) {
            return "";
        }
        String path = id.substring(id.indexOf(':') + 1);
        path = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder out = new StringBuilder(path.length());
        for (String word : path.split("[_\\s]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.toString();
    }

    /**
     * An id made from a name, for the versions that only have names: "Extreme Hills" is
     * {@code extreme_hills}, and {@code minecraft:extreme_hills} with {@code space}.
     */
    public static String id(String space, String name) {
        String id = id(name);
        return id.isEmpty() ? "" : space + ":" + id;
    }

    /** {@code twilight_forest} for "Twilight Forest", {@code frozen_ocean} for "FrozenOcean". */
    public static String id(String name) {
        return name == null ? "" : name.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    /** A dimension's name: "Overworld", "The Nether", "The End", or one made from its id. */
    public static String dimension(String id) {
        if ("minecraft:overworld".equals(id)) {
            return "Overworld";
        }
        if ("minecraft:the_nether".equals(id)) {
            return "The Nether";
        }
        if ("minecraft:the_end".equals(id)) {
            return "The End";
        }
        return title(id);
    }

    /** "Overworld, Plains": the dimension and the biome (once where they are named alike). */
    public static String detail(String dimension, String biome) {
        if (dimension == null || dimension.isEmpty()) {
            return "";
        }
        String d = dimension(dimension);
        String b = title(biome);
        if (b.isEmpty() || b.equalsIgnoreCase(d) || ("The " + b).equalsIgnoreCase(d)) {
            return d;
        }
        return d + ", " + b;
    }
}
