package com.paynestsystem.app.routing;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

import com.paynestsystem.app.providers.PaymentProvider;

public class RoutingConfig {

    private final BigDecimal highValueThreshold;
    private final BigDecimal lowValueThreshold;
    private final Set<String> supportedBanks;

    private final PaymentProvider amountHighProvider;
    private final PaymentProvider amountLowProvider;
    private final PaymentProvider bankSupportProvider;
    private final PaymentProvider fallbackProvider;

    public RoutingConfig(
            BigDecimal highValueThreshold,
            BigDecimal lowValueThreshold,
            Set<String> supportedBanks,
            PaymentProvider amountHighProvider,
            PaymentProvider amountLowProvider,
            PaymentProvider bankSupportedProvider,
            PaymentProvider fallbackProvider) {

        this.highValueThreshold = Objects.requireNonNull( highValueThreshold);
        this.lowValueThreshold = Objects.requireNonNull(lowValueThreshold);
        this.supportedBanks = Set.copyOf(Objects.requireNonNull(supportedBanks));
        this.amountHighProvider = Objects.requireNonNull(amountHighProvider);
        this.amountLowProvider = Objects.requireNonNull(amountLowProvider);
        this.bankSupportProvider = Objects.requireNonNull(bankSupportedProvider);
        this.fallbackProvider = Objects.requireNonNull(fallbackProvider);

        if (lowValueThreshold.compareTo(highValueThreshold) >= 0) {
            throw new IllegalArgumentException("Low value threshold must be less than high value threshold");
        }
    }

    public BigDecimal getHighValueThreshold() {
        return highValueThreshold;
    }
    public BigDecimal getLowValueThreshold() {
        return lowValueThreshold;
    }
    public Set<String> getSupportedBanks() {
        return supportedBanks;
    }
    public PaymentProvider getAmountHighProvider() {
        return amountHighProvider;
    }
    public PaymentProvider getAmountLowProvider() {
        return amountLowProvider;
    }
    public PaymentProvider getBankSupportedProvider() {
        return bankSupportProvider;
    }
    public PaymentProvider getFallbackProvider() {
        return fallbackProvider;
    }
}

