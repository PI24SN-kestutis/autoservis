package lt.autoservisas.domain.estimate;

import java.math.BigDecimal;

/** Calculated price of a repair order. All amounts are in euros with two decimal places. */
public record Estimate(
        BigDecimal laborTotal,
        BigDecimal partsTotal,
        BigDecimal discount,
        BigDecimal netTotal,
        BigDecimal vat,
        BigDecimal total) {
}
