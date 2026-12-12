package com.paynestsystem.app.routing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.ProviderA;
import com.paynestsystem.app.providers.ProviderB;
import com.paynestsystem.app.risk.BasicRiskEvaluator;
import com.paynestsystem.app.risk.RiskLevel;
import com.paynestsystem.app.rules.AmountRoutingRule;
import com.paynestsystem.app.rules.BankSupportRule;
import com.paynestsystem.app.rules.FallbackRule;
import com.paynestsystem.app.rules.RoutingRule;

class RoutingEngineTest {

    private final Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

    @Test
    void lowAmountRoutesToLowAmountProvider() {
        Fixture fixture = fixture();
        Transaction transaction = new Transaction(new BigDecimal("50.00"), "FNB", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertTrue(decision.getSelectedProvider() instanceof ProviderB);
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("AmountRoutingRule"));
    }

    @Test
    void unsupportedBankDoesNotRouteOrUseFallback() {
        Fixture fixture = fixture();
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "UNKNOWN", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("Unsupported bank"));
        assertEquals(List.of("BankSupportRule"), decision.getAppliedRules());
    }

    @Test
    void unavailablePrimaryProviderUsesFallbackProvider() {
        Fixture fixture = fixture();
        fixture.providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertTrue(decision.getSelectedProvider() instanceof ProviderB);
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("FallbackRule"));
    }

    @Test
    void fallbackDoesNotSelectProviderThatCannotProcessAmount() {
        Fixture fixture = fixture();
        fixture.providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("12000.00"), "ABSA", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("No available provider can process"));
        assertTrue(decision.getAppliedRules().contains("FallbackRule"));
    }

    @Test
    void paymentAttemptCombinesRiskRoutingAndProviderOutcome() {
        Fixture fixture = fixture();
        Transaction transaction = new Transaction(new BigDecimal("50.00"), "FNB", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);
        decision = decision.withProviderOutcome(
                decision.getSelectedProvider().process(transaction));
        PaymentAttemptResult attempt = new PaymentAttemptResult(
                transaction,
                new BasicRiskEvaluator().evaluate(transaction),
                decision);

        assertEquals(RiskLevel.LOW, attempt.getRiskLevel());
        assertTrue(attempt.getRouteDecision().getSelectedProvider() instanceof ProviderB);
        assertEquals(
                RouteDecision.ProviderProcessingOutcome.SUCCESS,
                attempt.getRouteDecision().getProcessingOutcome());
        assertTrue(attempt.auditLine().contains("risk=LOW"));
        assertTrue(attempt.auditLine().contains("processing=SUCCESS"));
    }

    private Fixture fixture() {
        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();
        RoutingConfig config = new RoutingConfig(
                new BigDecimal("1000.00"),
                new BigDecimal("100.00"),
                Set.of("ABSA", "FNB", "CAPITEC"));

        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(10, config, providerA, providerB),
                new BankSupportRule(20, config, providerA),
                new FallbackRule(30, config, providerB));

        return new Fixture(
                new DefaultRoutingEngine(rules, List.of(providerA, providerB)),
                providerA);
    }

    private record Fixture(DefaultRoutingEngine engine, ProviderA providerA) {
    }
}
