package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VitalsTest {
    final Vitals v = new Vitals();
    final Object player = new Object();

    @Test
    void health_lost_is_damage_and_a_new_player_is_not() {
        assertEquals(Vitals.JOINED, v.joined());
        assertEquals(1, v.session());
        assertEquals(0, v.observe(player, 20, 20, 0, 0, 0));
        assertEquals(Vitals.DAMAGE, v.observe(player, 17, 20, 0, 10, 0));
        assertEquals(3, v.damage());
        // Healing, the hurt animation running down: nothing.
        assertEquals(0, v.observe(player, 18, 20, 0, 8, 0));
        // Through a portal: Minecraft's new player object starts a new baseline.
        assertEquals(0, v.observe(new Object(), 12, 20, 0, 0, 0));
        assertEquals(3, v.damage());
    }

    @Test
    void golden_hearts_count_when_they_are_hit_away() {
        v.joined();
        v.observe(player, 20, 20, 8, 0, 0);
        // A hit taken by the golden hearts only (the hurt animation starts again).
        assertEquals(Vitals.DAMAGE, v.observe(player, 20, 20, 3, 10, 0));
        assertEquals(5, v.damage());
        // The absorption effect running out: no hit, no damage.
        assertEquals(0, v.observe(player, 20, 20, 0, 8, 0));
        assertEquals(5, v.damage());
        // A hit through both.
        v.observe(player, 20, 20, 4, 6, 0);
        assertEquals(Vitals.DAMAGE, v.observe(player, 18, 20, 0, 10, 0));
        assertEquals(11, v.damage());
    }

    @Test
    void deaths_and_respawns() {
        v.joined();
        v.observe(player, 4, 20, 0, 0, 3);
        assertEquals(Vitals.DAMAGE | Vitals.DEATH, v.observe(player, 0, 20, 0, 10, 3));
        assertEquals(1, v.deaths());
        // The death screen stays: nothing more.
        assertEquals(0, v.observe(player, 0, 20, 0, 8, 3));
        // Respawned: a new player object, fewer levels (no level up, no damage).
        assertEquals(Vitals.RESPAWN, v.observe(new Object(), 20, 20, 0, 0, 0));
        assertEquals(1, v.respawns());
        assertEquals(4, v.damage());
        // Minecraft replacing the player of a death the ticks didn't see (no death
        // screen with the immediate respawn rule).
        Object next = new Object();
        v.observe(next, 3, 20, 0, 0, 0);
        assertEquals(Vitals.DEATH, v.replaced(true));
        assertEquals(0, v.replaced(true));
        assertEquals(Vitals.RESPAWN, v.observe(new Object(), 20, 20, 0, 0, 0));
        assertEquals(2, v.deaths());
        assertEquals(2, v.respawns());
        // A portal: the old player was alive.
        assertEquals(0, v.replaced(false));
        // Joining a world while dead (left on the death screen) is no death.
        v.left();
        v.joined();
        assertEquals(0, v.observe(new Object(), 0, 20, 0, 0, 0));
        assertEquals(2, v.deaths());
    }

    @Test
    void low_health_has_some_slack() {
        v.joined();
        v.observe(player, 20, 20, 0, 0, 0);
        assertEquals(Vitals.DAMAGE | Vitals.LOW_HEALTH, v.observe(player, 6, 20, 0, 10, 0));
        assertTrue(v.lowHealth());
        // Healing a little isn't enough...
        v.observe(player, 8, 20, 0, 0, 0);
        assertTrue(v.lowHealth());
        // ...above 40 % is.
        v.observe(player, 8.5, 20, 0, 0, 0);
        assertFalse(v.lowHealth());
        // Dead is not low.
        v.observe(player, 2, 20, 0, 10, 0);
        assertTrue(v.lowHealth());
        v.observe(player, 0, 20, 0, 10, 0);
        assertFalse(v.lowHealth());
        // Health boosts count: 12 of 40 is low.
        v.observe(new Object(), 12, 40, 0, 0, 0);
        assertTrue(v.lowHealth());
        v.left();
        assertFalse(v.lowHealth());
    }

    @Test
    void levels_sessions_and_totems() {
        v.joined();
        v.observe(player, 20, 20, 0, 0, 4);
        assertEquals(Vitals.LEVEL_UP, v.observe(player, 20, 20, 0, 0, 5));
        assertEquals(0, v.observe(player, 20, 20, 0, 0, 2));
        assertEquals(Vitals.LEFT, v.left());
        assertEquals(1, v.session());
        v.joined();
        assertEquals(2, v.session());
        // The first look in a world is a baseline.
        assertEquals(0, v.observe(player, 20, 20, 0, 0, 30));
        assertEquals(Vitals.TOTEM, v.totem());
        assertEquals(1, v.totems());
    }
}
