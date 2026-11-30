package lt.autoservisas.domain.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PlateNumberTest {

    @ParameterizedTest
    @ValueSource(strings = {"ABC123", "abc123", "ABC 123", "abc-123", " ABC123 "})
    void differentSpellingsAreNormalisedToTheSameValue(String input) {
        assertThat(new PlateNumber(input).value()).isEqualTo("ABC123");
    }

    @ParameterizedTest
    @ValueSource(strings = {"AB", "ABCD1234"})
    void shortestAndLongestAllowedValuesAreAccepted(String input) {
        assertThat(new PlateNumber(input).value()).isEqualTo(input);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"A", "ABCD12345", "ABC_123", "ĄBC123", "---"})
    void invalidValuesAreRejected(String input) {
        assertThatIllegalArgumentException().isThrownBy(() -> new PlateNumber(input));
    }
}
