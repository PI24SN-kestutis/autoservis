package lt.autoservisas.domain.blacklist;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.vehicle.PlateNumber;
import org.junit.jupiter.api.Test;

class BlacklistPolicyTest {

    private static final PlateNumber LISTED_PLATE = new PlateNumber("BAD001");
    private static final PlateNumber OTHER_PLATE = new PlateNumber("ABC123");
    private static final PhoneNumber LISTED_PHONE = new PhoneNumber("+37060000001");
    private static final PhoneNumber OTHER_PHONE = new PhoneNumber("+37060000002");
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);

    private final BlacklistPolicy policy = new BlacklistPolicy();

    private static BlacklistEntry entry(PlateNumber plate, PhoneNumber phone, BlacklistLevel level, String reason) {
        return BlacklistEntry.create(plate, phone, level, reason, TODAY.minusDays(30), null);
    }

    @Test
    void unlistedCustomerIsClear() {
        List<BlacklistEntry> entries = List.of(entry(LISTED_PLATE, LISTED_PHONE, BlacklistLevel.BLOCKED, "Fraud"));

        BlacklistVerdict verdict = policy.check(entries, OTHER_PLATE, OTHER_PHONE, TODAY);

        assertThat(verdict.level()).isEmpty();
        assertThat(verdict.isBlocked()).isFalse();
    }

    @Test
    void listedVehicleIsFoundEvenWithANewOwner() {
        List<BlacklistEntry> entries = List.of(entry(LISTED_PLATE, null, BlacklistLevel.BLOCKED, "Fraud"));

        assertThat(policy.check(entries, LISTED_PLATE, OTHER_PHONE, TODAY).isBlocked()).isTrue();
    }

    @Test
    void listedOwnerIsFoundEvenWithAnotherVehicle() {
        List<BlacklistEntry> entries = List.of(entry(null, LISTED_PHONE, BlacklistLevel.BLOCKED, "Fraud"));

        assertThat(policy.check(entries, OTHER_PLATE, LISTED_PHONE, TODAY).isBlocked()).isTrue();
    }

    @Test
    void warningDoesNotBlock() {
        List<BlacklistEntry> entries = List.of(entry(LISTED_PLATE, null, BlacklistLevel.WARNING, "Late payer"));

        BlacklistVerdict verdict = policy.check(entries, LISTED_PLATE, OTHER_PHONE, TODAY);

        assertThat(verdict.level()).contains(BlacklistLevel.WARNING);
        assertThat(verdict.isBlocked()).isFalse();
        assertThat(verdict.reasons()).containsExactly("Late payer");
    }

    @Test
    void strictestLevelWinsWhenSeveralEntriesMatch() {
        List<BlacklistEntry> entries = List.of(
                entry(null, LISTED_PHONE, BlacklistLevel.BLOCKED, "Fraud"),
                entry(LISTED_PLATE, null, BlacklistLevel.WARNING, "Late payer"));

        BlacklistVerdict verdict = policy.check(entries, LISTED_PLATE, LISTED_PHONE, TODAY);

        assertThat(verdict.level()).contains(BlacklistLevel.BLOCKED);
        assertThat(verdict.reasons()).containsExactlyInAnyOrder("Fraud", "Late payer");
    }

    @Test
    void expiredEntryIsIgnored() {
        BlacklistEntry expired = BlacklistEntry.create(LISTED_PLATE, null, BlacklistLevel.BLOCKED,
                "Old debt", TODAY.minusDays(30), TODAY.minusDays(1));

        assertThat(policy.check(List.of(expired), LISTED_PLATE, OTHER_PHONE, TODAY).level()).isEmpty();
    }
}
