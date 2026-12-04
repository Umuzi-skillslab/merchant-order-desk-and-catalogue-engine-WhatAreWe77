package com.paynestsystem.app.routing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.ProviderA;
import com.paynestsystem.app.providers.ProviderB;
import com.paynestsystem.app.rules.AmountRoutingRule;
import com.paynestsystem.app.rules.BankSupportRule;
import com.paynestsystem.app.rules.FallbackRule;
import com.paynestsystem.app.rules.RoutingRule;
import com.paynestsystem.app.risk.BasicRiskEvaluator;
import com.paynestsystem.app.risk.RiskLevel;

public class RoutingDemo {

    public static void main(String[] args) {
        var providerA = new ProviderA();
        var providerB = new ProviderB();

        var config = new RoutingConfig(
                new BigDecimal("1000.00"),
                new BigDecimal("100.00"),
                Set.of("ABSA", "FNB", "CAPITEC"),
                providerA,
                providerB,
                providerA,
                providerB);

        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(10, config),
                new BankSupportRule(20, config),
                new FallbackRule(30, config));
        var engine = new DefaultRoutingEngine(rules, List.of(providerA, providerB));
        var logger = new DecisionLogger();
        var riskEvaluator = new BasicRiskEvaluator();

        printScenario(
                "LOW-AMOUNT",
                new Transaction(new BigDecimal("50.00"), "FNB",
                        Instant.parse("2026-12-04T10:00:00Z")),
                engine, riskEvaluator, logger);

        printScenario(
                "UNSUPPORTED-BANK",
                new Transaction(new BigDecimal("500.00"), "UNKNOWN",
                        Instant.parse("2026-12-04T10:05:00Z")),
                engine, riskEvaluator, logger);

        providerA.setAvailable(false);
        printScenario(
                "PROVIDER-A-DOWN",
                new Transaction(new BigDecimal("5000.00"), "ABSA",
                        Instant.parse("2026-12-04T10:10:00Z")),
                engine, riskEvaluator, logger);
    }

    private static void printScenario(
            String scenario,
            Transaction transaction,
            RoutingEngine engine,
            BasicRiskEvaluator riskEvaluator,
            DecisionLogger logger) {
        RiskLevel risk = riskEvaluator.evaluate(transaction);
        RouteDecision decision = engine.route(transaction);
        if (decision.getSelectedProvider() != null) {
            decision = decision.withProviderOutcome(
                    decision.getSelectedProvider().process(transaction));
        }
        PaymentAttemptResult attempt =
                new PaymentAttemptResult(transaction, risk, decision);

        System.out.println("[Scenario=" + scenario + "] "
                + attempt.auditLine());
    }
}