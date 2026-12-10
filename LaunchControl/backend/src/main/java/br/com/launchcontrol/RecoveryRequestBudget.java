package br.com.launchcontrol;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Bounds recovery work per destination and across this application instance. */
final class RecoveryRequestBudget {

    private final int maxPerEmail;
    private final int maxTotal;
    private final long windowNanos;
    private final LongSupplier ticker;
    private final Map<String, Integer> attempts = new HashMap<>();
    private long windowStart;
    private int total;

    RecoveryRequestBudget(int maxPerEmail, int maxTotal, Duration window, LongSupplier ticker) {
        if (maxPerEmail < 1 || maxTotal < maxPerEmail || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("Invalid recovery request budget");
        }
        this.maxPerEmail = maxPerEmail;
        this.maxTotal = maxTotal;
        this.windowNanos = window.toNanos();
        this.ticker = Objects.requireNonNull(ticker);
        this.windowStart = ticker.getAsLong();
    }

    synchronized boolean allow(String emailHash) {
        long now = ticker.getAsLong();
        if (now - windowStart >= windowNanos) {
            attempts.clear();
            windowStart = now;
            total = 0;
        }
        if (total >= maxTotal) return false;
        int current = attempts.getOrDefault(emailHash, 0);
        if (current >= maxPerEmail) return false;
        attempts.put(emailHash, current + 1);
        total++;
        return true;
    }
}
