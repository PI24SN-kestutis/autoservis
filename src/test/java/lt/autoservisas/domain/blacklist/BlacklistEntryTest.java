package lt.autoservisas.domain.blacklist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.LocalDate;
import lt.autoservisas.domain.vehicle.PlateNumber;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class BlacklistEntryTest {

    private static final PlateNumber PLATE = new PlateNumber("ABC123");
    private static final LocalDate CREATED = LocalDate.of(2026, 1, 10);
    private static final LocalDate EXPIRES = LocalDate.of(2026, 1, 20);

    private static BlacklistEntry entry(LocalDate validUntil) {
        return BlacklistEntry.create(PLATE, null, BlacklistLevel.BLOCKED, "Unpaid invoice", CREATED, validUntil);
    }

    @ParameterizedTest(name = "{0} -> active: {1}")
    @CsvSource({
        "2026-01-09, false",
        "2026-01-10, true",
        "2026-01-20, true",
        "2026-01-21, false"
    })
    void entryIsActiveFromCreationToExpiryInclusive(LocalDate date, boolean active) {
        assertThat(entry(EXPIRES).isActiveOn(date)).isEqualTo(active);
    }

    @Test
    void entryWithoutExpiryStaysActive() {
        assertThat(entry(null).isActiveOn(CREATED.plusYears(10))).isTrue();
    }

    @Test
    void removedEntryIsInactiveFromTheRemovalDay() {
        LocalDate removal = CREATED.plusDays(5);

        BlacklistEntry removed = entry(null).remove(removal);

        assertThat(removed.isActiveOn(removal.minusDays(1))).isTrue();
        assertThat(removed.isActiveOn(removal)).isFalse();
    }

    @Test
    void entryCannotBeRemovedTwice() {
        BlacklistEntry removed = entry(null).remove(CREATED);

        assertThatIllegalStateException().isThrownBy(() -> removed.remove(CREATED));
    }

    @Test
    void removalDateMustBePresentAndNotBeforeCreation() {
        assertThatIllegalArgumentException().isThrownBy(() -> entry(null).remove(null));
        assertThatIllegalArgumentException().isThrownBy(() -> entry(null).remove(CREATED.minusDays(1)));
    }

    @Test
    void expiryOnTheCreationDayIsAllowed() {
        assertThat(entry(CREATED).isActiveOn(CREATED)).isTrue();
    }

    @Test
    void expiryBeforeCreationIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> entry(CREATED.minusDays(1)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void reasonIsMandatory(String reason) {
        assertThatIllegalArgumentException().isThrownBy(() -> BlacklistEntry.create(
                PLATE, null, BlacklistLevel.WARNING, reason, CREATED, null));
    }

    @Test
    void plateOrPhoneLevelAndCreationDateAreMandatory() {
        assertThatIllegalArgumentException().isThrownBy(() -> BlacklistEntry.create(
                null, null, BlacklistLevel.WARNING, "Reason", CREATED, null));
        assertThatIllegalArgumentException().isThrownBy(() -> BlacklistEntry.create(
                PLATE, null, null, "Reason", CREATED, null));
        assertThatIllegalArgumentException().isThrownBy(() -> BlacklistEntry.create(
                PLATE, null, BlacklistLevel.WARNING, "Reason", null, null));
    }
}
