package com.flightcentre.scheduling.repository;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates IDs of the form {@code prefix-NN} (zero-padded to two digits, but
 * grows beyond that automatically). Thread-safe.
 *
 * <p>Each repository owns its own generator. Seeds insert with hard-coded IDs
 * via {@link #advanceTo(long)} so subsequent client-created entities don't
 * collide.
 */
public final class IdGenerator {

    private final String prefix;
    private final AtomicLong counter = new AtomicLong(0);

    public IdGenerator(String prefix) {
        this.prefix = prefix;
    }

    public String next() {
        long n = counter.incrementAndGet();
        return prefix + "-" + (n < 100 ? String.format("%02d", n) : String.valueOf(n));
    }

    /** Advance the counter so the next ID is at least {@code value + 1}. */
    public void advanceTo(long value) {
        counter.updateAndGet(current -> Math.max(current, value));
    }
}
