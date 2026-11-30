package lt.autoservisas.domain.blacklist;

import java.time.LocalDate;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.vehicle.PlateNumber;

/**
 * An unwanted vehicle and/or owner. A reason is mandatory. Entries are never deleted:
 * removal only sets a date, so the history stays available.
 *
 * @param validUntil last day the entry applies, or {@code null} for no expiry
 * @param removedOn  first day the entry no longer applies because it was removed, or {@code null}
 */
public record BlacklistEntry(
        PlateNumber plate,
        PhoneNumber ownerPhone,
        BlacklistLevel level,
        String reason,
        LocalDate createdOn,
        LocalDate validUntil,
        LocalDate removedOn) {

    public BlacklistEntry {
        if (plate == null && ownerPhone == null) {
            throw new IllegalArgumentException("Plate number or owner phone is required");
        }
        if (level == null) {
            throw new IllegalArgumentException("Level is required");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Reason is required");
        }
        if (createdOn == null) {
            throw new IllegalArgumentException("Creation date is required");
        }
        if (validUntil != null && validUntil.isBefore(createdOn)) {
            throw new IllegalArgumentException("Expiry date must not be before the creation date");
        }
        if (removedOn != null && removedOn.isBefore(createdOn)) {
            throw new IllegalArgumentException("Removal date must not be before the creation date");
        }
    }

    public static BlacklistEntry create(PlateNumber plate, PhoneNumber ownerPhone, BlacklistLevel level,
            String reason, LocalDate createdOn, LocalDate validUntil) {
        return new BlacklistEntry(plate, ownerPhone, level, reason, createdOn, validUntil, null);
    }

    public BlacklistEntry remove(LocalDate date) {
        if (removedOn != null) {
            throw new IllegalStateException("Entry is already removed");
        }
        if (date == null) {
            throw new IllegalArgumentException("Removal date is required");
        }
        return new BlacklistEntry(plate, ownerPhone, level, reason, createdOn, validUntil, date);
    }

    public boolean isActiveOn(LocalDate date) {
        boolean started = !date.isBefore(createdOn);
        boolean notExpired = validUntil == null || !date.isAfter(validUntil);
        boolean notRemoved = removedOn == null || date.isBefore(removedOn);
        return started && notExpired && notRemoved;
    }

    /** True if either the vehicle or the owner is the listed one. */
    public boolean matches(PlateNumber otherPlate, PhoneNumber otherPhone) {
        boolean samePlate = plate != null && plate.equals(otherPlate);
        boolean sameOwner = ownerPhone != null && ownerPhone.equals(otherPhone);
        return samePlate || sameOwner;
    }
}
