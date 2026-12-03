package lt.autoservisas.web.api;

import java.time.LocalDate;
import java.util.List;
import lt.autoservisas.app.StoredBlacklistEntry;
import lt.autoservisas.app.StoredOrder;
import lt.autoservisas.domain.blacklist.BlacklistEntry;
import lt.autoservisas.domain.estimate.RepairLine;

/** JSON answers of the REST API. */
public final class ApiViews {

    private ApiViews() {
    }

    public record OrderView(long id, String plate, String ownerPhone, String status, List<String> warnings,
            List<RepairLine> lines) {

        public static OrderView of(StoredOrder stored) {
            return new OrderView(stored.id(), stored.order().plate().value(),
                    stored.order().ownerPhone().value(), stored.order().status().name(),
                    stored.order().warnings(), stored.order().lines());
        }
    }

    public record BlacklistView(int id, String plate, String ownerPhone, String level, String reason,
            LocalDate createdOn, LocalDate validUntil, LocalDate removedOn, boolean active) {

        public static BlacklistView of(StoredBlacklistEntry stored, LocalDate today) {
            BlacklistEntry entry = stored.entry();
            return new BlacklistView(stored.id(),
                    entry.plate() == null ? null : entry.plate().value(),
                    entry.ownerPhone() == null ? null : entry.ownerPhone().value(),
                    entry.level().name(), entry.reason(), entry.createdOn(), entry.validUntil(),
                    entry.removedOn(), entry.isActiveOn(today));
        }
    }

    public record ErrorView(String message) {
    }
}
