package com.paynestsystem.app.rules;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.routing.RoutingConfig;

/**
 * Example rule keyed on amount (Capstone 3 — students define thresholds and behavior).
 */
public class AmountRoutingRule extends AbstractRoutingRule {

    public AmountRoutingRule(int priority) {super(priority);}

    public AmountRoutingRule(int priority, RoutingConfig config) {
        super(priority, config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        if (config == null) {
            throw new IllegalStateException("AmountRoutingRule requires a RoutingConfig");
        }
        return transaction.getAmount().compareTo(config.getHighValueThreshold()) > 0
                || transaction.getAmount().compareTo(config.getLowValueThreshold()) < 0;
        // TODO: Compare transaction.getAmount() against configured thresholds
    }
}

