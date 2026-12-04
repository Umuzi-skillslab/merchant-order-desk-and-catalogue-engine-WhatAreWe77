package com.paynestsystem.app.routing;

/**
 * Structured console audit hook for routing decisions.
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
                + " processing=" + decision.getProcessingOutcome()
                + " appliedRules=" + decision.getAppliedRules()
                + " reason=\"" + decision.getReason() + "\"");
    }
}
