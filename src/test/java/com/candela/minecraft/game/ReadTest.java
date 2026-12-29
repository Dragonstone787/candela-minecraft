package com.candela.minecraft.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReadTest {
    /** The same thing in three generations of names. */
    static class New {
        private float getHealth() {
            return 7;
        }
    }

    static class Middle {
        protected float m_21223_() {
            return 8;
        }
    }

    static class Old {
        public float func_110143_aJ() {
            return 9;
        }
    }

    static class Player extends Old implements Level {
        private int food = 12;

        boolean has(Object effect) {
            return "speed".equals(effect);
        }

        int broken() {
            throw new IllegalStateException("another mod's fault");
        }

        void close() {
            food = 0;
        }
    }

    interface Level {
        default boolean isRaining() {
            return true;
        }
    }

    private final Read health = Read.of("getHealth", "m_21223_", "func_110143_aJ");

    @Test
    void whichever_name_is_there_is_used() {
        assertEquals(7, health.number(new New(), 0));
        assertEquals(8, health.number(new Middle(), 0));
        assertEquals(9, health.number(new Player(), 0), "from the class above");
        assertEquals(12, Read.of("foodLevel", "food").whole(new Player(), 0), "a private field");
        assertTrue(Read.of("isRaining").flag(new Player()), "from an interface");
    }

    @Test
    void arguments_have_to_fit() {
        Read has = Read.of("has");
        assertTrue(has.flag(new Player(), "speed"));
        assertFalse(has.flag(new Player(), "poison"));
        assertNull(has.from(new Player()));
        assertFalse(has.isIn(new Player(), 1, 2));
    }

    @Test
    void what_isnt_there_or_fails_is_nothing() {
        Read freezing = Read.of("getPercentFrozen", "m_146889_");
        assertNull(freezing.from(new Player()));
        assertNull(freezing.from(null));
        assertEquals(-1, freezing.number(new Player(), -1));
        assertEquals("", freezing.text(new Player()));
        assertEquals(3, Read.of("broken").whole(new Player(), 3));
    }

    @Test
    void fields_can_be_set_and_methods_run() {
        Player p = new Player();
        Read food = Read.of("food");
        assertTrue(food.set(p, 5));
        assertEquals(5, food.whole(p, 0));
        assertTrue(Read.of("close").run(p));
        assertEquals(0, food.whole(p, 9));
        assertFalse(Read.of("nothing").run(p));
        assertFalse(Read.of("nothing").set(p, 1));
    }
}
