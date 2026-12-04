package com.paynestsystem.app.risk;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.paynestsystem.app.domain.Transaction;

class BasicRiskEvaluatorTest {

    @Test
    void amountTiersProduceLowMediumAndHighRisk() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(new BigDecimal("99.99"), "FNB", timestamp)));
        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(new BigDecimal("999.99"), "FNB", timestamp)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(new BigDecimal("1000.00"), "ABSA", timestamp)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(new BigDecimal("9999.99"), "ABSA", timestamp)));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(new BigDecimal("10000.00"), "CAPITEC", timestamp)));
    }

    @Test
    void thirdAttemptInTenMinutesRaisesLowRiskToMedium() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp)));
        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60))));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(120))));
    }

    @Test
    void fifthAttemptInTenMinutesRaisesRiskToHigh() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60)));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(120)));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(180)));

        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(240))));
    }

    @Test
    void fourthAttemptRaisesLowRiskToMediumButNotHigh() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        for (int attempt = 1; attempt <= 4; attempt++) {
            RiskLevel risk = evaluator.evaluate(
                    new Transaction(BigDecimal.ONE, "FNB",
                            timestamp.plusSeconds(attempt * 60L)));
            assertEquals(attempt >= 3 ? RiskLevel.MEDIUM : RiskLevel.LOW, risk);
        }
    }

    @Test
    void attemptsOlderThanTenMinutesDoNotContributeToVelocity() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp));

        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(660))));
    }

    @Test
    void attemptExactlyAtTenMinuteBoundaryRemainsInWindow() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60)));

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(600))));
    }

    @Test
    void eachBankHasIndependentVelocityHistory() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60)));

        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "ABSA", timestamp.plusSeconds(120))));
    }

    @Test
    void velocityDoesNotLowerAnExistingMediumOrHighAmountRisk() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(new BigDecimal("1000.00"), "FNB", timestamp)));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(new BigDecimal("10000.00"), "FNB", timestamp.plusSeconds(60))));
    }

    @Test
    void customVelocityAndAmountPoliciesAreApplied() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator(
                new BigDecimal("500.00"),
                new BigDecimal("5000.00"),
                Duration.ofMinutes(5),
                2,
                4);
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(new BigDecimal("500.00"), "FNB", timestamp)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60))));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(120))));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(180))));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(new BigDecimal("5000.00"), "ABSA", timestamp.plusSeconds(240))));
    }

    @Test
    void invalidRiskPolicyThrowsClearExceptions() {
        assertThrows(IllegalArgumentException.class,
                () -> new BasicRiskEvaluator(
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00")));
        assertThrows(IllegalArgumentException.class,
                () -> new BasicRiskEvaluator(
                        new BigDecimal("1000.00"),
                        new BigDecimal("10000.00"),
                        Duration.ZERO,
                        3,
                        5));
        assertThrows(IllegalArgumentException.class,
                () -> new BasicRiskEvaluator().evaluate(null));
    }
}
