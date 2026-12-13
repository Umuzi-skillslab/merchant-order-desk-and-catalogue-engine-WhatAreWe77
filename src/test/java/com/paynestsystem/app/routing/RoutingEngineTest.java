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
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.providers.ProviderA;
import com.paynestsystem.app.providers.ProviderB;
import com.paynestsystem.app.risk.BasicRiskEvaluator;
import com.paynestsystem.app.risk.RiskLevel;
import com.paynestsystem.app.rules.AbstractRoutingRule;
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
        assertEquals(
                List.of("AmountRoutingRule: matched; selected ProviderB"),
                decision.getAppliedRules());
    }

    @Test
    void unsupportedBankDoesNotRouteOrUseFallback() {
        Fixture fixture = fixture();
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "UNKNOWN", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("Unsupported bank"));
        assertEquals(
                List.of("BankSupportRule: rejected unsupported bank"),
                decision.getAppliedRules());
    }

    @Test
    void unavailablePrimaryProviderUsesFallbackProvider() {
        Fixture fixture = fixture();
        fixture.providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertTrue(decision.getSelectedProvider() instanceof ProviderB);
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("primary rule matched"));
        assertTrue(decision.getReason().contains("provider was unavailable"));
        assertEquals(
                List.of(
                        "AmountRoutingRule: matched; ProviderA unavailable",
                        "BankSupportRule: matched; ProviderA unavailable",
                        "FallbackRule: matched; selected ProviderB"),
                decision.getAppliedRules());
    }

    @Test
    void fallbackDoesNotSelectProviderThatCannotProcessAmount() {
        Fixture fixture = fixture();
        fixture.providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("12000.00"), "ABSA", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("ProviderB cannot process transaction"));
        assertEquals(
                List.of(
                        "AmountRoutingRule: matched; ProviderA unavailable",
                        "BankSupportRule: matched; ProviderA unavailable",
                        "FallbackRule: matched; ProviderB cannot process transaction"),
                decision.getAppliedRules());
    }

    @Test
    void fallbackProviderUnavailableIsReportedAsNoEligibleProvider() {
        Fixture fixture = fixture();
        fixture.providerA.setAvailable(false);
        fixture.providerB.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", timestamp);

        RouteDecision decision = fixture.engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("ProviderA unavailable"));
        assertTrue(decision.getReason().contains("ProviderB unavailable"));
        assertEquals(
            "FallbackRule: matched; ProviderB unavailable",
            decision.getAppliedRules().get(2));
    }

    @Test
    void rulesAreCheckedByPriorityEvenWhenSuppliedOutOfOrder() {
        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();
        RoutingConfig config = routingConfig();
        List<RoutingRule> rules = List.of(
                new LaterPriorityRule(20, config, providerB, true),
                new EarlierPriorityRule(10, config, providerA, false),
                new FallbackRule(30, config, providerB));
        DefaultRoutingEngine engine = new DefaultRoutingEngine(rules, List.of(providerA, providerB));

        RouteDecision decision = engine.route(
                new Transaction(new BigDecimal("500.00"), "ABSA", timestamp));

        assertTrue(decision.getSelectedProvider() instanceof ProviderB);
        assertEquals(
                List.of(
                        "EarlierPriorityRule: no match",
                        "LaterPriorityRule: matched; selected ProviderB"),
                decision.getAppliedRules());
    }

    @Test
    void equalPriorityRulesUseClassNameTieBreaker() {
        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();
        RoutingConfig config = routingConfig();
        List<RoutingRule> rules = List.of(
                new ZuluTieRule(10, config, providerB),
                new AlphaTieRule(10, config, providerA),
                new FallbackRule(20, config, providerB));
        DefaultRoutingEngine engine = new DefaultRoutingEngine(rules, List.of(providerA, providerB));

        RouteDecision decision = engine.route(
                new Transaction(new BigDecimal("500.00"), "ABSA", timestamp));

        assertTrue(decision.getSelectedProvider() instanceof ProviderA);
        assertEquals(
                List.of("AlphaTieRule: matched; selected ProviderA"),
                decision.getAppliedRules());
    }

    @Test
    void fallbackReasonReportsWhenNoPrimaryRuleMatched() {
        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();
        RoutingConfig config = routingConfig();
        List<RoutingRule> rules = List.of(
                new LaterPriorityRule(20, config, providerA, false),
                new EarlierPriorityRule(10, config, providerA, false),
                new FallbackRule(30, config, providerB));
        DefaultRoutingEngine engine = new DefaultRoutingEngine(rules, List.of(providerA, providerB));

        RouteDecision decision = engine.route(
                new Transaction(new BigDecimal("500.00"), "ABSA", timestamp));

        assertTrue(decision.getSelectedProvider() instanceof ProviderB);
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("no primary rule matched"));
        assertEquals(
                List.of(
                        "EarlierPriorityRule: no match",
                        "LaterPriorityRule: no match",
                        "FallbackRule: matched; selected ProviderB"),
                decision.getAppliedRules());
    }

    @Test
    void amountRulesMatchOnlyOutsideConfiguredThresholds() {
        Fixture fixture = fixture();

        RouteDecision belowLow = fixture.engine.route(
                new Transaction(new BigDecimal("99.99"), "ABSA", timestamp));
        RouteDecision atLow = fixture.engine.route(
                new Transaction(new BigDecimal("100.00"), "ABSA", timestamp));
        RouteDecision atHigh = fixture.engine.route(
                new Transaction(new BigDecimal("1000.00"), "ABSA", timestamp));
        RouteDecision aboveHigh = fixture.engine.route(
                new Transaction(new BigDecimal("1000.01"), "ABSA", timestamp));

        assertTrue(belowLow.getSelectedProvider() instanceof ProviderB);
        assertEquals("AmountRoutingRule: matched; selected ProviderB",
                belowLow.getAppliedRules().get(0));
        assertTrue(atLow.getSelectedProvider() instanceof ProviderA);
        assertEquals("AmountRoutingRule: no match", atLow.getAppliedRules().get(0));
        assertTrue(atHigh.getSelectedProvider() instanceof ProviderA);
        assertEquals("AmountRoutingRule: no match", atHigh.getAppliedRules().get(0));
        assertTrue(aboveHigh.getSelectedProvider() instanceof ProviderA);
        assertEquals("AmountRoutingRule: matched; selected ProviderA",
                aboveHigh.getAppliedRules().get(0));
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
        RoutingConfig config = routingConfig();

        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(10, config, providerA, providerB),
                new BankSupportRule(20, config, providerA),
                new FallbackRule(30, config, providerB));

        return new Fixture(
                new DefaultRoutingEngine(rules, List.of(providerA, providerB)),
                providerA,
                providerB);
    }

    private RoutingConfig routingConfig() {
        return new RoutingConfig(
                new BigDecimal("1000.00"),
                new BigDecimal("100.00"),
                Set.of("ABSA", "FNB", "CAPITEC"));
    }

    private record Fixture(
            DefaultRoutingEngine engine,
            ProviderA providerA,
            ProviderB providerB) {
    }

    private abstract static class TestRoutingRule extends AbstractRoutingRule {

        private final boolean matched;

        private TestRoutingRule(
                int priority,
                RoutingConfig config,
                PaymentProvider provider,
                boolean matched) {
            super(priority, config, provider);
            this.matched = matched;
        }

        @Override
        public boolean matches(Transaction transaction) {
            return matched;
        }
    }

    private static final class EarlierPriorityRule extends TestRoutingRule {
        private EarlierPriorityRule(
                int priority,
                RoutingConfig config,
                PaymentProvider provider,
                boolean matched) {
            super(priority, config, provider, matched);
        }
    }

    private static final class LaterPriorityRule extends TestRoutingRule {
        private LaterPriorityRule(
                int priority,
                RoutingConfig config,
                PaymentProvider provider,
                boolean matched) {
            super(priority, config, provider, matched);
        }
    }

    private static final class AlphaTieRule extends TestRoutingRule {
        private AlphaTieRule(int priority, RoutingConfig config, PaymentProvider provider) {
            super(priority, config, provider, true);
        }
    }

    private static final class ZuluTieRule extends TestRoutingRule {
        private ZuluTieRule(int priority, RoutingConfig config, PaymentProvider provider) {
            super(priority, config, provider, true);
        }
    }
}
