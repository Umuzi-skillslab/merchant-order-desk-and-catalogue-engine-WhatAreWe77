package com.paynestsystem.app.providers;

import com.paynestsystem.app.domain.Transaction;

/**
 * External payment rail abstraction.
 */
public interface PaymentProvider {

    /**
     * Attempts to process the transaction through this provider.
     *
     * @param transaction the transaction to process
     * @return true if processing succeeded
     */
    boolean process(Transaction transaction);

    /**
     * @return true if this provider can process the transaction's characteristics
     */
    default boolean canProcess(Transaction transaction) {
        return true;
    }

    /**
     * @return true if this provider is currently available for routing
     */
    boolean isAvailable();
}
