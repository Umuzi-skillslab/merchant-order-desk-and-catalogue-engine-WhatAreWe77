package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.routing.RoutingConfig;

/**
 * Example rule based on bank / rail support (Capstone 3 — students maintain allow-lists).
 */
public class BankSupportRule extends AbstractRoutingRule {

    public BankSupportRule(int priority, RoutingConfig config, PaymentProvider provider) {
        super(priority, config, provider);
        if (config == null) {
            throw new IllegalArgumentException("BankSupportRule requires a RoutingConfig");
        }
        if (provider == null) {
            throw new IllegalArgumentException("Bank support rule provider is required");
        }
    }

    @Override
    public boolean matches(Transaction transaction) {
        if (config == null) {
            throw new IllegalStateException("BankSupportRule requires a RoutingConfig");
        }
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required");
        }
        return config.getSupportedBanks().contains(transaction.getBank());
    }
}
