package com.paynestsystem.app.routing;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;


public class RoutingConfig {

    private final BigDecimal highValueThreshold;
    private final BigDecimal lowValueThreshold;
    private final Set<String> supportBanks;

    public RoutingConfig(
            BigDecimal highValueThreshold,
            BigDecimal lowValueThreshold,
            Set<String> supportedBanks) {

        this.highValueThreshold = Objects.requireNonNull(highValueThreshold);
        this.lowValueThreshold = Objects.requireNonNull(lowValueThreshold);
        this.supportBanks = Set.copyOf(Objects.requireNonNull(supportedBanks));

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
        return supportBanks;
    }
}
