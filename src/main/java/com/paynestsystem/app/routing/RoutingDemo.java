package com.paynestsystem.app.routing;

import java.math.BigDecimal;
import java.util.Set;

import com.paynestsystem.app.providers.ProviderA;
import com.paynestsystem.app.providers.ProviderB;

public class RoutingDemo {

    public static void main(String[] args) {
        var providerA = new ProviderA();
        var providerB = new ProviderB();

        var config = new RoutingConfig(
                new BigDecimal("1000.00"),           // highValueThreshold
                new BigDecimal("10.00"),             // lowValueThreshold
                Set.of("ABSA", "FNB", "CAPITEC"),    // supportedBanks
                providerA,                           // amountHighProvider
                providerB,                           // amountLowProvider
                providerA,                           // bankSupportProvider
                providerB);                          // fallbackProvider

        System.out.println("config built: high=" + config.getHighValueThreshold());
    }
}