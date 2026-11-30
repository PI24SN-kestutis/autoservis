package lt.autoservisas.domain.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumberTest {

    @ParameterizedTest
    @ValueSource(strings = {"+37061234567", "+370 612 34567", "861234567", "061234567", "(8-612) 34567"})
    void lithuanianSpellingsAreNormalisedToTheSameValue(String input) {
        assertThat(new PhoneNumber(input).value()).isEqualTo("+37061234567");
    }

    @ParameterizedTest
    @ValueSource(strings = {"+12345678", "+123456789012345"})
    void shortestAndLongestInternationalNumbersAreAccepted(String input) {
        assertThat(new PhoneNumber(input).value()).isEqualTo(input);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "+1234567", "+1234567890123456", "+3706123456", "+370612345678",
        "61234567", "+012345678", "phone"})
    void invalidNumbersAreRejected(String input) {
        assertThatIllegalArgumentException().isThrownBy(() -> new PhoneNumber(input));
    }
}
