package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.routing.RoutingConfig;

/**
 * Terminal rule. It is consulted only after every earlier rule has declined,
 * and the engine short-circuits unsupported banks <b>before</b> reaching it.
 * Returning {@code true} is therefore the coherent policy: by the time we get
 * here, fallback <b>is</b> the right answer.
 * Fallback when no primary rule matches (Capstone 3 — students define when this applies).
 */
public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(int priority, RoutingConfig config, PaymentProvider provider) {
        super(priority, config, provider);
        if (config == null) {
            throw new IllegalArgumentException("FallbackRule requires a RoutingConfig");
        }
        if (provider == null) {
            throw new IllegalArgumentException("Fallback rule provider is required");
        }
    }

    @Override
    public boolean matches(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required");
        }
        if (config == null) {
            return true;
        }
        return config.getSupportedBanks().contains(transaction.getBank());
    }
}
