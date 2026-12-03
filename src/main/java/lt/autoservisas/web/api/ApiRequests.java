package lt.autoservisas.web.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import lt.autoservisas.domain.blacklist.BlacklistLevel;
import lt.autoservisas.domain.estimate.LineType;

/** JSON bodies of the REST API. */
public final class ApiRequests {

    private ApiRequests() {
    }

    public record CreateOrder(String plate, String ownerPhone) {
    }

    public record AddLine(String description, LineType type, BigDecimal quantity, BigDecimal unitPrice) {
    }

    public record ChangeStatus(String action) {
    }

    public record AddBlacklistEntry(String plate, String ownerPhone, BlacklistLevel level, String reason,
            LocalDate validUntil) {
    }
}
