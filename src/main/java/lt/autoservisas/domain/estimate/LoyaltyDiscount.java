package lt.autoservisas.domain.estimate;

import java.math.BigDecimal;

/** Discount for returning customers, based on the number of completed visits. */
public final class LoyaltyDiscount {

    static final int SILVER_VISITS = 3;
    static final int GOLD_VISITS = 10;

    private static final BigDecimal NONE = BigDecimal.ZERO;
    private static final BigDecimal SILVER_RATE = new BigDecimal("0.05");
    private static final BigDecimal GOLD_RATE = new BigDecimal("0.10");

    private LoyaltyDiscount() {
    }

    public static BigDecimal rateFor(int completedVisits) {
        if (completedVisits < 0) {
            throw new IllegalArgumentException("Completed visits must not be negative");
        }
        if (completedVisits >= GOLD_VISITS) {
            return GOLD_RATE;
        }
        return completedVisits >= SILVER_VISITS ? SILVER_RATE : NONE;
    }
}
