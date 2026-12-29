package com.candela.minecraft.core;

/**
 * How long to wait before trying Candela again: {@code first} after a failure,
 * twice as long after each further one, never more than {@code max}; nothing
 * after a success. Times are milliseconds of any clock that only goes forward.
 */
public final class Backoff {
    private final long first;
    private final long max;
    private long delay;
    private long notBefore;
    private int failures;

    public Backoff(long first, long max) {
        if (first <= 0 || max < first) {
            throw new IllegalArgumentException("0 < first <= max");
        }
        this.first = first;
        this.max = max;
    }

    /** Whether it is time to try again. */
    public boolean ready(long now) {
        return failures == 0 || now >= notBefore;
    }

    /** How long until it is time to try again (0 when it is). */
    public long remaining(long now) {
        return ready(now) ? 0 : notBefore - now;
    }

    /** A try failed at {@code now}. */
    public void failed(long now) {
        delay = failures == 0 ? first : Math.min(max, delay * 2);
        failures++;
        notBefore = now + delay;
    }

    /** A try worked: the next failure starts from {@code first} again. */
    public void succeeded() {
        failures = 0;
        delay = 0;
        notBefore = 0;
    }

    /** Failures since the last success. */
    public int failures() {
        return failures;
    }

    /** The wait after the last failure (0 after a success). */
    public long delay() {
        return delay;
    }
}
