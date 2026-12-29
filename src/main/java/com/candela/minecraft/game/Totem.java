package com.candela.minecraft.game;

/**
 * Notices a totem of undying (since 1.11). The game shows it across the screen
 * when it saves the player, and counts down while it does: a count that went up
 * is a new one.
 */
final class Totem {
    // Moved to the screen effects in 1.21.6, and to the player in 26.3.
    private static final Read RENDERER = Read.of("gameRenderer", "f_91063_", "field_71460_t", "field_1773");
    private static final Read SCREEN_EFFECTS = Read.of("screenEffectRenderer", "field_59967");
    private static final Read TICKS = Read.of("itemActivationTicks", "ticks", "f_109047_", "field_190567_ac",
            "field_4007", "field_59973");
    private static final Read ACTIVATION = Read.of("itemActivation");

    private int ticks;

    /** Whether a totem appeared since the last look. */
    boolean appeared(Object minecraft, Object player) {
        Object holder;
        if (ACTIVATION.isIn(player)) {
            holder = ACTIVATION.from(player);
        } else {
            Object renderer = RENDERER.from(minecraft);
            holder = SCREEN_EFFECTS.isIn(renderer) ? SCREEN_EFFECTS.from(renderer) : renderer;
        }
        int now = TICKS.whole(holder, 0);
        boolean appeared = now > ticks;
        ticks = now;
        return appeared;
    }
}
