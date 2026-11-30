package lt.autoservisas.domain.estimate;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * One line of a repair order: labor (hours x hourly rate) or a part (quantity x price).
 * Prices are without VAT.
 */
public record RepairLine(String description, LineType type, BigDecimal quantity, BigDecimal unitPrice) {

    private static final int MAX_DECIMALS = 2;

    public RepairLine {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required");
        }
        if (type == null) {
            throw new IllegalArgumentException("Line type is required");
        }
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Unit price must not be negative");
        }
        if (hasTooManyDecimals(quantity) || hasTooManyDecimals(unitPrice)) {
            throw new IllegalArgumentException("At most " + MAX_DECIMALS + " decimal places are allowed");
        }
    }

    public BigDecimal total() {
        return quantity.multiply(unitPrice).setScale(MAX_DECIMALS, RoundingMode.HALF_UP);
    }

    private static boolean hasTooManyDecimals(BigDecimal number) {
        return number.stripTrailingZeros().scale() > MAX_DECIMALS;
    }
}
