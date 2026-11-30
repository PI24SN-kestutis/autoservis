package lt.autoservisas.domain.estimate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class EstimateCalculatorTest {

    private final EstimateCalculator calculator = new EstimateCalculator();

    private static RepairLine labor(String hours, String rate) {
        return new RepairLine("Labor", LineType.LABOR, new BigDecimal(hours), new BigDecimal(rate));
    }

    private static RepairLine part(String quantity, String price) {
        return new RepairLine("Part", LineType.PART, new BigDecimal(quantity), new BigDecimal(price));
    }

    private static BigDecimal euros(String amount) {
        return new BigDecimal(amount);
    }

    @Test
    void newCustomerPaysFullPriceWithVat() {
        Estimate estimate = calculator.calculate(List.of(labor("2", "40"), part("1", "20")), 0);

        assertThat(estimate).isEqualTo(new Estimate(
                euros("80.00"), euros("20.00"), euros("0.00"),
                euros("100.00"), euros("21.00"), euros("121.00")));
    }

    @Test
    void loyaltyDiscountAppliesToLaborOnly() {
        Estimate estimate = calculator.calculate(List.of(labor("2", "50"), part("2", "100")), 10);

        assertThat(estimate.discount()).isEqualTo(euros("10.00"));
        assertThat(estimate.partsTotal()).isEqualTo(euros("200.00"));
        assertThat(estimate.netTotal()).isEqualTo(euros("290.00"));
        assertThat(estimate.total()).isEqualTo(euros("350.90"));
    }

    @Test
    void discountAndVatAreRoundedHalfUp() {
        // discount: 10.10 * 0.05 = 0.505 -> 0.51; VAT: 9.59 * 0.21 = 2.0139 -> 2.01
        Estimate estimate = calculator.calculate(List.of(labor("1", "10.10")), 3);

        assertThat(estimate.discount()).isEqualTo(euros("0.51"));
        assertThat(estimate.vat()).isEqualTo(euros("2.01"));
        assertThat(estimate.total()).isEqualTo(euros("11.60"));
    }

    @Test
    void severalLinesOfTheSameTypeAreSummed() {
        Estimate estimate = calculator.calculate(
                List.of(labor("1", "30"), labor("0.5", "30"), part("4", "7.25"), part("1", "1")), 0);

        assertThat(estimate.laborTotal()).isEqualTo(euros("45.00"));
        assertThat(estimate.partsTotal()).isEqualTo(euros("30.00"));
    }

    @Test
    void emptyOrderCostsNothing() {
        Estimate estimate = calculator.calculate(List.of(), 5);

        assertThat(estimate.total()).isEqualTo(euros("0.00"));
    }

    @Test
    void missingLinesAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> calculator.calculate(null, 0));
    }

    @Test
    void negativeVisitCountIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> calculator.calculate(List.of(), -1));
    }
}
