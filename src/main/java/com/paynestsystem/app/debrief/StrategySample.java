package com.paynestsystem.app.debrief;

import java.math.BigDecimal;

/**
 * Capstone 4 prep - Strategy pattern sample.
 *
 * This file demonstrates the Strategy pattern on purpose OUTSIDE the
 * Capstone 4 routing domain: a checkout that swaps how it computes a fee,
 * without the calling code changing.
 *
 * It deliberately gives no Capstone 4 answers: no RoutingRule, no
 * Transaction, no provider selection. Use it to recognise the pattern's
 * shape (interface, concrete strategies, a context that delegates), then
 * apply that shape to the brief yourself.
 */
public class StrategySample {

    /** The strategy: one operation, several interchangeable implementations. */
    interface FeeStrategy {
        BigDecimal fee(BigDecimal amount);
        String name();
    }

    static class FlatFee implements FeeStrategy {
        public BigDecimal fee(BigDecimal amount) { return new BigDecimal("2.50"); }
        public String name() { return "flat fee"; }
    }

    static class PercentageFee implements FeeStrategy {
        public BigDecimal fee(BigDecimal amount) {
            return amount.multiply(new BigDecimal("0.015"));
        }
        public String name() { return "1.5% fee"; }
    }

    /** The context: it depends on the interface, never on a concrete class. */
    static class Checkout {
        private FeeStrategy feeStrategy;

        Checkout(FeeStrategy feeStrategy) { this.feeStrategy = feeStrategy; }

        void setFeeStrategy(FeeStrategy feeStrategy) { this.feeStrategy = feeStrategy; }

        void printTotal(BigDecimal amount) {
            BigDecimal total = amount.add(feeStrategy.fee(amount));
            System.out.println("amount=" + amount + " fee=" + feeStrategy.fee(amount)
                    + " (" + feeStrategy.name() + ") total=" + total);
        }
    }

    public static void main(String[] args) {
        Checkout checkout = new Checkout(new FlatFee());
        checkout.printTotal(new BigDecimal("100.00"));

        // Swapping behaviour at runtime: the calling code does not change.
        checkout.setFeeStrategy(new PercentageFee());
        checkout.printTotal(new BigDecimal("100.00"));
    }
}
