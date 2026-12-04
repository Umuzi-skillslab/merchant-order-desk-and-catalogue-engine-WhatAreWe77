package com.paynestsystem.app.routing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.paynestsystem.app.providers.PaymentProvider;

/**
 * Result of a routing decision, including provider processing outcome when attempted.
 */
public class RouteDecision {

    public enum ProviderProcessingOutcome {
        NOT_ATTEMPTED,
        SUCCESS,
        FAILURE
    }

    private final PaymentProvider selectedProvider;
    private final String reason;
    private final List<String> appliedRules;
    private final boolean fallbackUsed;
    private final ProviderProcessingOutcome processingOutcome;

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed) {
        this(selectedProvider, reason, appliedRules, fallbackUsed,
                ProviderProcessingOutcome.NOT_ATTEMPTED);
    }

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed,
            ProviderProcessingOutcome processingOutcome) {
        this.selectedProvider = selectedProvider;
        this.reason = reason;
        this.appliedRules = appliedRules != null
                ? new ArrayList<>(appliedRules)
                : new ArrayList<>();
        this.fallbackUsed = fallbackUsed;
        this.processingOutcome = processingOutcome != null
                ? processingOutcome
                : ProviderProcessingOutcome.NOT_ATTEMPTED;
    }

    public PaymentProvider getSelectedProvider() {
        return selectedProvider;
    }

    public String getReason() {
        return reason;
    }

    public List<String> getAppliedRules() {
        return Collections.unmodifiableList(appliedRules);
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    public ProviderProcessingOutcome getProcessingOutcome() {
        return processingOutcome;
    }

    public RouteDecision withProviderOutcome(boolean succeeded) {
        return new RouteDecision(
                selectedProvider,
                reason,
                appliedRules,
                fallbackUsed,
                succeeded
                        ? ProviderProcessingOutcome.SUCCESS
                        : ProviderProcessingOutcome.FAILURE);
    }
}
