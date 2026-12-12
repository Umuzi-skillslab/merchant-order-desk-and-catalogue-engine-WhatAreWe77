package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;

/**
 * A rule that may influence which payment provider is selected (Capstone 3).
 */
public interface RoutingRule {

    /**
     * @param transaction the transaction being routed
     * @return true if this rule applies to the transaction
     */
    boolean matches(Transaction transaction);

    /**
     * Lower numbers typically mean higher priority (students define policy).
     *
     * @return priority value for ordering rules
     */
    int priority();

    /**
     * Selects this rule's configured provider for the transaction.
     *
     * @param transaction the transaction being routed
     * @return the configured provider, or {@code null} if this rule has none
     */
    PaymentProvider providerFor(Transaction transaction);
}
