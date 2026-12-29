package com.candela.minecraft;

import com.candela.minecraft.game.Game;
import com.candela.minecraft.game.GameWatcher;
import com.candela.minecraft.window.Borderless;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Candela for Minecraft: sends the game's state to Candela on this PC (see
 * {@link GameWatcher}) and makes fullscreen borderless (see {@link Borderless}).
 *
 * <p>The classes in {@code loader} are where Forge, NeoForge and Fabric start the mod.
 * Each finds out how its loader announces a tick and calls {@link #tick}.
 */
public final class Candela {
    public static final String ID = "candela";
    public static final String NAME = "Candela";
    /** Also in gradle.properties; a test keeps the two alike. */
    public static final String VERSION = "0.2.0";
    public static final Logger LOG = LogManager.getLogger(NAME);

    /** After this many failed ticks something is really wrong, and trying on helps nobody. */
    private static final int MOST_FAILURES = 20;

    private static final GameWatcher WATCHER = new GameWatcher();
    private static int failures;

    private Candela() {
    }

    /** Whether the mod has something to do here: in the game, not on a server. */
    public static boolean wanted() {
        return Game.isClient();
    }

    /** One client tick, on the game's own thread. Never throws: a light effect isn't worth a crash. */
    public static void tick() {
        if (failures >= MOST_FAILURES) {
            return;
        }
        try {
            Object minecraft = Game.minecraft();
            if (minecraft != null) {
                Borderless.sync(minecraft);
                WATCHER.tick(minecraft);
            }
        } catch (RuntimeException | LinkageError e) {
            failed(e);
        }
    }

    private static void failed(Throwable e) {
        failures++;
        if (failures == 1) {
            LOG.error("Can't read this version of the game: " + e, e);
        } else if (failures == MOST_FAILURES) {
            LOG.info("Giving up until the game starts again");
        }
    }
}
