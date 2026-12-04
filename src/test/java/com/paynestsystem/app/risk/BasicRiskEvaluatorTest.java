package com.paynestsystem.app.risk;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import com.paynestsystem.app.domain.Transaction;

class BasicRiskEvaluatorTest {

    @Test
    void amountTiersProduceLowMediumAndHighRisk() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        assertEquals(RiskLevel.LOW, evaluator.evaluate(
                new Transaction(new BigDecimal("99.99"), "FNB", timestamp)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(new BigDecimal("1000.00"), "ABSA", timestamp)));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(
                new Transaction(new BigDecimal("10000.00"), "CAPITEC", timestamp)));
    }

    @Test
    void velocityRaisesRiskForRepeatedBankAttempts() {
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator();
        Instant timestamp = Instant.parse("2026-12-04T10:00:00Z");

        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp));
        evaluator.evaluate(new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(60)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(
                new Transaction(BigDecimal.ONE, "FNB", timestamp.plusSeconds(120))));
    }
}
