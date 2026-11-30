package lt.autoservisas.domain.estimate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RepairLineTest {

    private static RepairLine line(String quantity, String unitPrice) {
        return new RepairLine("Oil filter", LineType.PART, new BigDecimal(quantity), new BigDecimal(unitPrice));
    }

    @ParameterizedTest(name = "{0} x {1} = {2}")
    @CsvSource({
        "2,    12.50, 25.00",
        "0.01, 0.01,  0.00",
        "1.5,  33.33, 50.00",
        "1,    0,     0.00"
    })
    void totalIsRoundedToCents(String quantity, String unitPrice, String expected) {
        assertThat(line(quantity, unitPrice).total()).isEqualTo(new BigDecimal(expected));
    }

    @Test
    void trailingZerosAreNotCountedAsExtraDecimals() {
        assertThat(line("1.500", "10.000").total()).isEqualTo(new BigDecimal("15.00"));
    }

    @ParameterizedTest(name = "quantity {0}, price {1}")
    @CsvSource({
        "0,     10",
        "-1,    10",
        "1,     -0.01",
        "0.001, 10",
        "1,     10.001"
    })
    void invalidAmountsAreRejected(String quantity, String unitPrice) {
        assertThatIllegalArgumentException().isThrownBy(() -> line(quantity, unitPrice));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void blankDescriptionIsRejected(String description) {
        assertThatIllegalArgumentException().isThrownBy(
                () -> new RepairLine(description, LineType.PART, BigDecimal.ONE, BigDecimal.TEN));
    }

    @Test
    void missingValuesAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> new RepairLine("Work", null, BigDecimal.ONE, BigDecimal.TEN));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new RepairLine("Work", LineType.LABOR, null, BigDecimal.TEN));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new RepairLine("Work", LineType.LABOR, BigDecimal.ONE, null));
    }
}
