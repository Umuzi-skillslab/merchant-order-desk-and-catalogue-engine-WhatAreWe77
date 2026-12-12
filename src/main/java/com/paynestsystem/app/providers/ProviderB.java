package com.paynestsystem.app.providers;

import java.math.BigDecimal;

import com.paynestsystem.app.domain.Transaction;

/**
 * Provider B — honest simulation.
 *
 * <p>Behaviour:
 * <ul>
 *   <li>Refuses when unavailable.</li>
 *   <li>Never intermittently declines (stable provider).</li>
 *   <li>Rejects amounts above R10,000.00 — documented business rule.</li>
 *   <li>Accepts everything else — documented success path.</li>
 * </ul>
 */
public class ProviderB extends BasePaymentProvider {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000.00");

    public String name() {
        return "ProviderB";
    }

    @Override
    public boolean canProcess(Transaction transaction) {
        return transaction.getAmount().compareTo(MAX_AMOUNT) <= 0;
    }

    @Override
    public boolean process(Transaction transaction) {
        if (!isAvailable()) {
            return false;                                // documented: unavailable
        }
        return canProcess(transaction);
    }
}

