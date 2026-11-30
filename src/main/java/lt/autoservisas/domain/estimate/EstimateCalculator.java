package lt.autoservisas.domain.estimate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Calculates an estimate. The loyalty discount applies to labor only,
 * VAT is calculated from the amount after the discount.
 */
public class EstimateCalculator {

    static final BigDecimal VAT_RATE = new BigDecimal("0.21");

    private static final int CENTS = 2;

    public Estimate calculate(List<RepairLine> lines, int completedVisits) {
        if (lines == null) {
            throw new IllegalArgumentException("Lines are required");
        }
        BigDecimal labor = sum(lines, LineType.LABOR);
        BigDecimal parts = sum(lines, LineType.PART);
        BigDecimal discount = toCents(labor.multiply(LoyaltyDiscount.rateFor(completedVisits)));
        BigDecimal net = labor.add(parts).subtract(discount);
        BigDecimal vat = toCents(net.multiply(VAT_RATE));
        return new Estimate(labor, parts, discount, net, vat, net.add(vat));
    }

    private static BigDecimal sum(List<RepairLine> lines, LineType type) {
        return lines.stream()
                .filter(line -> line.type() == type)
                .map(RepairLine::total)
                .reduce(toCents(BigDecimal.ZERO), BigDecimal::add);
    }

    private static BigDecimal toCents(BigDecimal amount) {
        return amount.setScale(CENTS, RoundingMode.HALF_UP);
    }
}
