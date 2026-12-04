package com.paynestsystem.app.routing;

/**
 * Minimal audit hook for routing decisions (Capstone 3 — replace with structured logging).
 */
public class DecisionLogger {

    public void log(RouteDecision decision) {
        if (decision == null) {
            throw new IllegalArgumentException("RouteDecision is required");
        }

        String provider = decision.getSelectedProvider() == null
                ? "none"
                : decision.getSelectedProvider().getClass().getSimpleName();
        System.out.println("[RouteDecision]"
                + " provider=" + provider
                + " fallback=" + decision.isFallbackUsed()
                + " appliedRules=" + decision.getAppliedRules()
                + " reason=\"" + decision.getReason() + "\"");
    }
}
