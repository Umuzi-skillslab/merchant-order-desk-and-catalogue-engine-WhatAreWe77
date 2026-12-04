package com.paynestsystem.app.routing;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.risk.RiskLevel;

/**
 * End-to-end result for one routable payment attempt.
 */
public class PaymentAttemptResult {

    private final Transaction transaction;
    private final RiskLevel riskLevel;
    private final RouteDecision routeDecision;

    public PaymentAttemptResult(
            Transaction transaction,
            RiskLevel riskLevel,
            RouteDecision routeDecision) {
        if (transaction == null || riskLevel == null || routeDecision == null) {
            throw new IllegalArgumentException("Attempt inputs are required");
        }
        this.transaction = transaction;
        this.riskLevel = riskLevel;
        this.routeDecision = routeDecision;
    }

    public Transaction getTransaction() {
        return transaction;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public RouteDecision getRouteDecision() {
        return routeDecision;
    }

    public String auditLine() {
        String provider = routeDecision.getSelectedProvider() == null
                ? "none"
                : routeDecision.getSelectedProvider().getClass().getSimpleName();
        return "[PaymentAttempt]"
                + " amount=" + transaction.getAmount()
                + " bank=" + transaction.getBank()
                + " risk=" + riskLevel
                + " provider=" + provider
                + " fallback=" + routeDecision.isFallbackUsed()
                + " processing=" + routeDecision.getProcessingOutcome()
                + " appliedRules=" + routeDecision.getAppliedRules()
                + " reason=\"" + routeDecision.getReason() + "\"";
    }
}
