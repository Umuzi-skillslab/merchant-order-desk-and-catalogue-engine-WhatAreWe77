package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.routing.RoutingConfig;

/**
 * Shared priority and routing configuration base for routing rules.
 */
public abstract class AbstractRoutingRule implements RoutingRule {

    protected final int priority;
    protected final RoutingConfig config;
    private final PaymentProvider provider;

    protected AbstractRoutingRule(int priority) {
        this(priority, null, null);
    }

    protected AbstractRoutingRule(int priority, RoutingConfig config) {
        this(priority, config, null);
    }

    protected AbstractRoutingRule(int priority, RoutingConfig config, PaymentProvider provider) {
        this.priority = priority;
        this.config = config;
        this.provider = provider;
    }

    public RoutingConfig config() {
        return config;
    }

    @Override
    public PaymentProvider providerFor(Transaction transaction) {
        return provider;
    }

    @Override
    public final int priority() {
        return priority;
    }
}

