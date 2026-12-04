package com.paynestsystem.app.rules;

import com.paynestsystem.app.routing.RoutingConfig;
/**
 * Optional base for routing rules — shared priority wiring only (Capstone 3 skeleton).
 */
public abstract class AbstractRoutingRule implements RoutingRule {

    protected final int priority;
    protected final RoutingConfig config;

    protected AbstractRoutingRule(int priority) {
        this(priority, null);
    }

    protected AbstractRoutingRule(int priority, RoutingConfig config) {
        this.priority = priority;
        this.config = config;
    }

    public RoutingConfig config() {
        return config;
    }

    @Override
    public final int priority() {
        return priority;
    }
}

