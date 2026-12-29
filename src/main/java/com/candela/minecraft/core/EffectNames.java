package com.candela.minecraft.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Tells which status effect a translation key of the game's stands for. */
public final class EffectNames {
    private static final List<String> SENT = Arrays.asList(Snapshot.EFFECTS);

    private EffectNames() {
    }

    /**
     * {@code effect.minecraft.slow_falling} (since 1.13), {@code effect.moveSpeed}
     * (1.9 to 1.12.2) or {@code potion.moveSpeed} (before) as the name sent to
     * Candela; {@code null} for an effect that isn't sent, such as another mod's.
     */
    public static String of(String key) {
        String[] parts = key.split("\\.");
        if (parts.length < 2 || parts.length > 3 || !parts[0].equals("effect") && !parts[0].equals("potion")
                || parts.length == 3 && !parts[1].equals("minecraft")) {
            return null;
        }
        String name = parts[parts.length - 1].replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        if (name.equals("move_slowdown")) {
            name = "slowness";
        } else if (name.equals("move_speed")) {
            name = "speed";
        } else if (name.equals("damage_boost")) {
            name = "strength";
        } else if (name.equals("confusion")) {
            name = "nausea";
        }
        return SENT.contains(name) ? name : null;
    }
}
