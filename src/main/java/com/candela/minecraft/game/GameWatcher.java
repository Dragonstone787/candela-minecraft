package com.candela.minecraft.game;

import com.candela.minecraft.Candela;
import com.candela.minecraft.Settings;
import com.candela.minecraft.core.Pusher;
import com.candela.minecraft.core.Snapshot;
import com.candela.minecraft.core.StateJson;
import com.candela.minecraft.core.Vitals;

/**
 * Looks at the game every client tick (20 a second, on the game's own thread)
 * and hands Candela the state: ten times a second in a world, once a second in
 * the menus, and at once when something happens (hurt, died, respawned, a new
 * level, joined or left a world, another dimension, a totem). The sending itself
 * happens on the {@link Pusher}'s thread.
 */
public final class GameWatcher {
    /** Ticks between documents in a world (10 a second)... */
    private static final int WORLD_TICKS = 2;
    /** ...and in the menus (once a second: Candela sees the game running). */
    private static final int MENU_TICKS = 20;

    private final Vitals vitals = new Vitals();
    private final Totem totem = new Totem();
    private Pusher pusher;
    private boolean inWorld;
    private Object lastPlayer;
    private String dimension = "";
    private int ticks;
    private boolean urgent;

    /** One client tick. */
    public void tick(Object minecraft) {
        Object player = Game.player(minecraft);
        Object level = Game.level(minecraft);
        boolean now = player != null && level != null;
        if (now != inWorld) {
            inWorld = now;
            lastPlayer = null;
            dimension = "";
            happened(now ? vitals.joined() : vitals.left());
        }
        if (now) {
            // The game makes a new player on a respawn and in a portal. With the
            // immediate respawn rule, only the old one ever was dead.
            if (lastPlayer != null && lastPlayer != player) {
                happened(vitals.replaced(PlayerLook.health(lastPlayer) <= 0));
            }
            lastPlayer = player;
            happened(vitals.observe(player, PlayerLook.health(player), PlayerLook.maxHealth(player),
                    PlayerLook.absorption(player), PlayerLook.hurtTime(player), PlayerLook.xpLevel(player)));
            if (totem.appeared(minecraft, player)) {
                happened(vitals.totem());
            }
            String dim = WorldLook.dimension(level);
            if (!dim.equals(dimension)) {
                dimension = dim;
                urgent = true;
            }
        }

        if (!Settings.sendGameState()) {
            if (pusher != null) {
                pusher.close();
                pusher = null;
                Candela.LOG.info("send_game_state is off: nothing goes to Candela");
            }
            return;
        }
        if (pusher == null) {
            pusher = Pusher.forGame(Candela.LOG::info);
            urgent = true;
        }
        ticks++;
        if (!urgent && ticks < (now ? WORLD_TICKS : MENU_TICKS)) {
            return;
        }
        ticks = 0;
        urgent = false;
        Snapshot s = new Snapshot();
        if (now) {
            s.inWorld = true;
            PlayerLook.look(minecraft, player, s);
            WorldLook.look(player, level, s);
        }
        s.inMenu = !now || Game.screenOpen(minecraft);
        s.paused = Game.paused(minecraft);
        pusher.offer(StateJson.write(s.counters(vitals), Candela.VERSION));
    }

    private void happened(int what) {
        if (what != 0) {
            urgent = true;
        }
    }
}
