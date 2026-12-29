package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BackoffTest {
    @Test
    void waits_grow_to_the_most_and_a_success_ends_them() {
        Backoff b = new Backoff(1000, 10_000);
        assertTrue(b.ready(0));
        assertEquals(0, b.remaining(0));
        long now = 5_000;
        long[] waits = {1000, 2000, 4000, 8000, 10_000, 10_000};
        for (long wait : waits) {
            b.failed(now);
            assertEquals(wait, b.delay());
            assertFalse(b.ready(now + wait - 1));
            assertEquals(1, b.remaining(now + wait - 1));
            assertTrue(b.ready(now + wait));
            now += wait;
        }
        assertEquals(waits.length, b.failures());
        b.succeeded();
        assertTrue(b.ready(now));
        assertEquals(0, b.failures());
        b.failed(now);
        assertEquals(1000, b.delay());
    }

    @Test
    void nonsense_is_refused() {
        assertThrows(IllegalArgumentException.class, () -> new Backoff(0, 10));
        assertThrows(IllegalArgumentException.class, () -> new Backoff(10, 5));
    }
}
