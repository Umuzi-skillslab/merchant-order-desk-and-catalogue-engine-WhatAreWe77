package com.paynestsystem.app.providers;

import java.math.BigDecimal;
import java.util.Random;

import com.paynestsystem.app.domain.Transaction;

/**
 * Provider A — honest simulation.
 *
 * <p>Behaviour:
 * <ul>
 *   <li>Refuses when unavailable (see {@link #setAvailable(boolean)}).</li>
 *   <li>Intermittently declines 1-in-10 charges (deterministic seed for demos).</li>
 *   <li>Rejects amounts below R1.00 — documented business rule.</li>
 *   <li>Accepts everything else — documented success path.</li>
 * </ul>
 */
public class ProviderA extends BasePaymentProvider {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1.00");

    private final Random random = new Random(1L);   // seeded → reproducible demos

    public String name() {
        return "ProviderA";
    }

    @Override
    public boolean canProcess(Transaction transaction) {
        return transaction.getAmount().compareTo(MIN_AMOUNT) >= 0;
    }

    @Override
    public boolean process(Transaction transaction) {
        if (!isAvailable()) {
            return false;                                // documented: unavailable
        }
        if (random.nextInt(10) == 0) {
            return false;                                // documented: intermittent decline
        }
        return canProcess(transaction);
    }
}