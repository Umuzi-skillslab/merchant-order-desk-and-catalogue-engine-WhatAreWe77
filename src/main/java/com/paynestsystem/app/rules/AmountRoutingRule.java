package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.routing.RoutingConfig;

/**
 * Example rule keyed on amount (Capstone 3 — students define thresholds and behavior).
 */
public class AmountRoutingRule extends AbstractRoutingRule {

    private final PaymentProvider highValueProvider;
    private final PaymentProvider lowValueProvider;

    public AmountRoutingRule(
            int priority,
            RoutingConfig config,
            PaymentProvider highValueProvider,
            PaymentProvider lowValueProvider) {
        super(priority, config);
        if (config == null) {
            throw new IllegalArgumentException("AmountRoutingRule requires a RoutingConfig");
        }
        if (highValueProvider == null || lowValueProvider == null) {
            throw new IllegalArgumentException("Amount rule providers are required");
        }
        this.highValueProvider = highValueProvider;
        this.lowValueProvider = lowValueProvider;
    }

    @Override
    public PaymentProvider providerFor(Transaction transaction) {
        if (config == null) {
            throw new IllegalStateException("AmountRoutingRule requires a RoutingConfig");
        }
        return transaction.getAmount().compareTo(config.getHighValueThreshold()) > 0
                ? highValueProvider
                : lowValueProvider;
    }

    @Override
    public boolean matches(Transaction transaction) {
        if (config == null) {
            throw new IllegalStateException("AmountRoutingRule requires a RoutingConfig");
        }
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required");
        }
        return transaction.getAmount().compareTo(config.getHighValueThreshold()) > 0
                || transaction.getAmount().compareTo(config.getLowValueThreshold()) < 0;
    }
}

