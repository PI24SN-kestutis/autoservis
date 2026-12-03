package lt.autoservisas.app;

import lt.autoservisas.domain.order.RepairOrder;

/** An order together with its identifier and the user who registered it. */
public record StoredOrder(long id, RepairOrder order, String createdBy) {
}
