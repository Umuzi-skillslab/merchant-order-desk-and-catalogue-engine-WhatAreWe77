package com.paynestsystem.app.routing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.paynestsystem.app.domain.Transaction;
import com.paynestsystem.app.providers.PaymentProvider;
import com.paynestsystem.app.rules.AbstractRoutingRule;
import com.paynestsystem.app.rules.AmountRoutingRule;
import com.paynestsystem.app.rules.BankSupportRule;
import com.paynestsystem.app.rules.FallbackRule;
import com.paynestsystem.app.rules.RoutingRule;

/**
 * Routes transactions using rules ordered by ascending priority, then fully-qualified
 * class name as a deterministic tie-breaker. Each rule selects its configured
 * provider, so adding a rule or provider does not require changing the routing loop.
 */
public class DefaultRoutingEngine implements RoutingEngine {

    private final List<RoutingRule> rules;
    private final RoutingConfig config;

    public DefaultRoutingEngine(List<RoutingRule> rules, List<PaymentProvider> providers) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("At least one routing rule is required");
        }
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("At least one payment provider is required");
        }

        List<RoutingRule> copy = new ArrayList<>(rules);
        copy.sort(Comparator.comparingInt(RoutingRule::priority)
                .thenComparing(rule -> rule.getClass().getName()));

        if (copy.stream().noneMatch(FallbackRule.class::isInstance)) {
            throw new IllegalArgumentException("At least one FallbackRule is required");
        }

        this.rules = List.copyOf(copy);
        this.config = resolveConfig(this.rules);
    }

    @Override
    public RouteDecision route(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction is required");

        List<String> audit = new ArrayList<>();
        boolean bankSupported = config.getSupportedBanks().contains(transaction.getBank());
        boolean matchedRule = false;

        if (!bankSupported) {
            return new RouteDecision(
                    null,
                    "Unsupported bank: " + transaction.getBank() + "; fallback does not apply",
                    List.of("BankSupportRule"),
                    false);
        }

        for (RoutingRule rule : rules) {
            if (!rule.matches(transaction)) {
                continue;
            }

            matchedRule = true;
            audit.add(ruleName(rule));
            boolean isFallback = rule instanceof FallbackRule;
            PaymentProvider chosen = rule.providerFor(transaction);

            if (chosen == null || !chosen.isAvailable() || !chosen.canProcess(transaction)) {
                continue;
            }

            return new RouteDecision(
                    chosen,
                    describe(rule, transaction)
                            + " [winner: " + ruleName(rule)
                            + ", priority: " + rule.priority()
                            + ", consulted=" + audit.size() + "]",
                    audit,
                    isFallback);
        }

        String reason = matchedRule
                ? "No available provider can process transaction"
                : "No routing rule matched";
        return new RouteDecision(null, reason, audit, false);
    }

    private String describe(RoutingRule rule, Transaction transaction) {
        if (rule instanceof AmountRoutingRule) {
            return transaction.getAmount().compareTo(config.getHighValueThreshold()) > 0
                    ? "amount " + transaction.getAmount() + " > high threshold " + config.getHighValueThreshold()
                    : "amount " + transaction.getAmount() + " < low threshold " + config.getLowValueThreshold();
        }
        if (rule instanceof BankSupportRule) {
            return "bank '" + transaction.getBank() + "' supported; standard provider";
        }
        if (rule instanceof FallbackRule) {
            return "fallback engaged: bank '" + transaction.getBank()
                    + "' is supported but no primary rule qualified";
        }
        return "rule matched";
    }

    private static String ruleName(RoutingRule rule) {
        return rule.getClass().getSimpleName();
    }

    private static RoutingConfig resolveConfig(List<RoutingRule> rules) {
        return rules.stream()
                .filter(AbstractRoutingRule.class::isInstance)
                .map(rule -> (AbstractRoutingRule) rule)
                .map(AbstractRoutingRule::config)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No RoutingConfig found in rules"));
    }
}
