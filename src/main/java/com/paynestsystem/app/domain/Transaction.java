package com.paynestsystem.app.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Represents a payment transaction for routing and risk evaluation (Capstone 3).
 */
public class Transaction {

    private final BigDecimal amount;
    private final String bank;
    private final Instant timestamp;

    public Transaction(BigDecimal amount, String bank, Instant timestamp) {
        if (amount == null || bank == null || timestamp == null) {
            throw new IllegalArgumentException("Bank/Amount/Timestamp required");
        }
        this.amount = amount.setScale(2, RoundingMode.HALF_EVEN);
        this.bank = bank;
        this.timestamp = timestamp;
    }

    public static Transaction of(double amount, String bank, Instant timestamp) {
        return new Transaction(BigDecimal.valueOf(amount), bank, timestamp);
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getBank() {
        return bank;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
    
    public double getAmountAsDouble() {
        return amount.doubleValue();
    }
}
