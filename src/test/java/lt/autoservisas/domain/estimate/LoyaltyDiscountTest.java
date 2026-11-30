package lt.autoservisas.domain.estimate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoyaltyDiscountTest {

    @ParameterizedTest(name = "{0} visits -> rate {1}")
    @CsvSource({
        "0,   0",
        "2,   0",
        "3,   0.05",
        "9,   0.05",
        "10,  0.10",
        "500, 0.10"
    })
    void rateChangesExactlyAtTheBoundaries(int visits, String expectedRate) {
        assertThat(LoyaltyDiscount.rateFor(visits)).isEqualByComparingTo(expectedRate);
    }

    @Test
    void negativeVisitCountIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> LoyaltyDiscount.rateFor(-1));
    }
}
