package com.paynestsystem.app.routing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
        Set<String> providerFailures = new LinkedHashSet<>();
        boolean bankSupported = config.getSupportedBanks().contains(transaction.getBank());
        boolean primaryRuleMatched = false;
        boolean primaryProviderUnavailable = false;
        boolean primaryProviderIneligible = false;
        boolean primaryProviderUnconfigured = false;

        if (!bankSupported) {
            return new RouteDecision(
                    null,
                    "Unsupported bank: " + transaction.getBank() + "; fallback does not apply",
                    List.of("BankSupportRule: rejected unsupported bank"),
                    false);
        }

        for (RoutingRule rule : rules) {
            if (!rule.matches(transaction)) {
                audit.add(ruleName(rule) + ": no match");
                continue;
            }

            boolean isFallback = rule instanceof FallbackRule;
            if (!isFallback) {
                primaryRuleMatched = true;
            }
            PaymentProvider chosen = rule.providerFor(transaction);

            if (chosen == null) {
                audit.add(ruleName(rule) + ": matched; no provider configured");
                providerFailures.add("No provider configured for " + ruleName(rule));
                if (!isFallback) {
                    primaryProviderUnconfigured = true;
                }
                continue;
            }

            String providerName = chosen.getClass().getSimpleName();
            if (!chosen.isAvailable()) {
                audit.add(ruleName(rule) + ": matched; " + providerName + " unavailable");
                providerFailures.add(providerName + " unavailable");
                if (!isFallback) {
                    primaryProviderUnavailable = true;
                }
                continue;
            }

            if (!chosen.canProcess(transaction)) {
                audit.add(ruleName(rule) + ": matched; " + providerName + " cannot process transaction");
                providerFailures.add(providerName + " cannot process transaction");
                if (!isFallback) {
                    primaryProviderIneligible = true;
                }
                continue;
            }

            audit.add(ruleName(rule) + ": matched; selected " + providerName);
            return new RouteDecision(
                    chosen,
                    describe(
                            rule,
                            transaction,
                            primaryRuleMatched,
                            primaryProviderUnavailable,
                            primaryProviderIneligible,
                            primaryProviderUnconfigured)
                            + " [winner: " + ruleName(rule)
                            + ", priority: " + rule.priority()
                            + ", consulted=" + audit.size() + "]",
                    audit,
                    isFallback);
        }

        String reason = providerFailures.isEmpty()
                ? "No routing rule matched"
                : "No eligible provider: " + String.join("; ", providerFailures);
        return new RouteDecision(null, reason, audit, false);
    }

    private String describe(
            RoutingRule rule,
            Transaction transaction,
            boolean primaryRuleMatched,
            boolean primaryProviderUnavailable,
            boolean primaryProviderIneligible,
            boolean primaryProviderUnconfigured) {
        if (rule instanceof AmountRoutingRule) {
            return transaction.getAmount().compareTo(config.getHighValueThreshold()) > 0
                    ? "amount " + transaction.getAmount() + " > high threshold " + config.getHighValueThreshold()
                    : "amount " + transaction.getAmount() + " < low threshold " + config.getLowValueThreshold();
        }
        if (rule instanceof BankSupportRule) {
            return "bank '" + transaction.getBank() + "' supported; standard provider";
        }
        if (rule instanceof FallbackRule) {
            if (!primaryRuleMatched) {
                return "fallback engaged: no primary rule matched for bank '" + transaction.getBank() + "'";
            }
            if (primaryProviderUnavailable) {
                return "fallback engaged: a primary rule matched, but its provider was unavailable";
            }
            if (primaryProviderIneligible) {
                return "fallback engaged: a primary rule matched, but its provider could not process the transaction";
            }
            if (primaryProviderUnconfigured) {
                return "fallback engaged: a primary rule matched, but no provider was configured";
            }
            return "fallback engaged: no primary provider qualified";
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
