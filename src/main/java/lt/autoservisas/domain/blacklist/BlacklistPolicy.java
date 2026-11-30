package lt.autoservisas.domain.blacklist;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.vehicle.PlateNumber;

/** Checks a vehicle and its owner against the blacklist on a given day. */
public class BlacklistPolicy {

    public BlacklistVerdict check(Collection<BlacklistEntry> entries, PlateNumber plate,
            PhoneNumber ownerPhone, LocalDate date) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(plate, "plate");
        Objects.requireNonNull(ownerPhone, "ownerPhone");
        Objects.requireNonNull(date, "date");
        return new BlacklistVerdict(entries.stream()
                .filter(entry -> entry.isActiveOn(date))
                .filter(entry -> entry.matches(plate, ownerPhone))
                .toList());
    }
}
