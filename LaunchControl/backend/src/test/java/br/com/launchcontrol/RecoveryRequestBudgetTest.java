package br.com.launchcontrol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RecoveryRequestBudgetTest {

    @Test
    void limitsEachDestinationAndRefreshesTheWindow() {
        var ticks = new AtomicLong();
        var budget = new RecoveryRequestBudget(2, 4, Duration.ofMinutes(15), ticks::get);
        assertTrue(budget.allow("first-hash"));
        assertTrue(budget.allow("first-hash"));
        assertFalse(budget.allow("first-hash"));
        assertTrue(budget.allow("other-hash"));
        ticks.set(Duration.ofMinutes(15).toNanos() - 1);
        assertFalse(budget.allow("first-hash"));
        ticks.incrementAndGet();
        assertTrue(budget.allow("first-hash"));
    }

    @Test
    void boundsAllRecoveryWorkAndDoesNotChargeRejectedDuplicates() {
        var budget = new RecoveryRequestBudget(1, 2, Duration.ofMinutes(15), () -> 0);
        assertTrue(budget.allow("first-hash"));
        assertFalse(budget.allow("first-hash"));
        assertTrue(budget.allow("second-hash"));
        assertFalse(budget.allow("third-hash"));
    }

    @Test
    void keepsQuotaAtomicForConcurrentRequests() {
        var budget = new RecoveryRequestBudget(3, 10, Duration.ofMinutes(15), () -> 0);
        long accepted = IntStream.range(0, 16).parallel()
            .filter(index -> budget.allow("shared-destination-hash")).count();
        assertEquals(3, accepted);
    }
}
