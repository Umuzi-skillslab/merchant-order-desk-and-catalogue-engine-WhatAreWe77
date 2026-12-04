package com.paynestsystem.app.risk;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.paynestsystem.app.domain.Transaction;

/**
 * First-pass, explainable amount and velocity risk evaluator.
 */
public class BasicRiskEvaluator implements RiskEvaluator {

    private static final BigDecimal DEFAULT_MEDIUM_AMOUNT = new BigDecimal("1000.00");
    private static final BigDecimal DEFAULT_HIGH_AMOUNT = new BigDecimal("10000.00");
    private static final Duration DEFAULT_VELOCITY_WINDOW = Duration.ofMinutes(10);
    private static final int DEFAULT_MEDIUM_VELOCITY = 3;
    private static final int DEFAULT_HIGH_VELOCITY = 5;

    private final BigDecimal mediumAmountThreshold;
    private final BigDecimal highAmountThreshold;
    private final Duration velocityWindow;
    private final int mediumVelocity;
    private final int highVelocity;
    private final Map<String, Deque<Instant>> bankHistory = new ConcurrentHashMap<>();

    public BasicRiskEvaluator() {
        this(DEFAULT_MEDIUM_AMOUNT, DEFAULT_HIGH_AMOUNT);
    }

    public BasicRiskEvaluator(BigDecimal mediumAmountThreshold, BigDecimal highAmountThreshold) {
        this(mediumAmountThreshold, highAmountThreshold,
                DEFAULT_VELOCITY_WINDOW, DEFAULT_MEDIUM_VELOCITY, DEFAULT_HIGH_VELOCITY);
    }

    public BasicRiskEvaluator(
            BigDecimal mediumAmountThreshold,
            BigDecimal highAmountThreshold,
            Duration velocityWindow,
            int mediumVelocity,
            int highVelocity) {
        if (mediumAmountThreshold == null || highAmountThreshold == null
                || mediumAmountThreshold.compareTo(BigDecimal.ZERO) < 0
                || mediumAmountThreshold.compareTo(highAmountThreshold) >= 0) {
            throw new IllegalArgumentException("Invalid risk amount thresholds");
        }
        if (velocityWindow == null || velocityWindow.isZero() || velocityWindow.isNegative()
                || mediumVelocity < 1 || highVelocity < mediumVelocity) {
            throw new IllegalArgumentException("Invalid velocity policy");
        }
        this.mediumAmountThreshold = mediumAmountThreshold;
        this.highAmountThreshold = highAmountThreshold;
        this.velocityWindow = velocityWindow;
        this.mediumVelocity = mediumVelocity;
        this.highVelocity = highVelocity;
    }

    @Override
    public RiskLevel evaluate(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required");
        }

        RiskLevel amountRisk;
        if (transaction.getAmount().compareTo(highAmountThreshold) >= 0) {
            amountRisk = RiskLevel.HIGH;
        } else if (transaction.getAmount().compareTo(mediumAmountThreshold) >= 0) {
            amountRisk = RiskLevel.MEDIUM;
        } else {
            amountRisk = RiskLevel.LOW;
        }

        Instant now = transaction.getTimestamp();
        Deque<Instant> history = bankHistory.computeIfAbsent(
                transaction.getBank(), ignored -> new ArrayDeque<>());
        synchronized (history) {
            history.removeIf(timestamp -> timestamp.isBefore(now.minus(velocityWindow)));
            history.addLast(now);

            int attempts = history.size();
            if (attempts >= highVelocity) {
                return RiskLevel.HIGH;
            }
            if (attempts >= mediumVelocity && amountRisk.ordinal() < RiskLevel.MEDIUM.ordinal()) {
                return RiskLevel.MEDIUM;
            }
        }

        return amountRisk;
    }
}
