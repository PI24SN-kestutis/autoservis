package lt.autoservisas.domain.order;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lt.autoservisas.domain.blacklist.BlacklistVerdict;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.estimate.RepairLine;
import lt.autoservisas.domain.vehicle.PlateNumber;

/** A repair order and the rules of its life cycle. */
public class RepairOrder {

    private final PlateNumber plate;
    private final PhoneNumber ownerPhone;
    private final List<String> warnings;
    private final List<RepairLine> lines = new ArrayList<>();
    private OrderStatus status = OrderStatus.REGISTERED;

    private RepairOrder(PlateNumber plate, PhoneNumber ownerPhone, List<String> warnings) {
        this.plate = plate;
        this.ownerPhone = ownerPhone;
        this.warnings = warnings;
    }

    /**
     * Registers a new order.
     *
     * @throws BlacklistedException if the blacklist check blocks the vehicle or its owner
     */
    public static RepairOrder register(PlateNumber plate, PhoneNumber ownerPhone, BlacklistVerdict verdict) {
        Objects.requireNonNull(plate, "plate");
        Objects.requireNonNull(ownerPhone, "ownerPhone");
        Objects.requireNonNull(verdict, "verdict");
        if (verdict.isBlocked()) {
            throw new BlacklistedException(verdict.reasons());
        }
        return new RepairOrder(plate, ownerPhone, verdict.reasons());
    }

    public void addLine(RepairLine line) {
        Objects.requireNonNull(line, "line");
        if (!status.allowsLineChanges()) {
            throw new IllegalStateException("Lines cannot be changed when the order is " + status);
        }
        lines.add(line);
    }

    public void start() {
        changeStatus(OrderStatus.IN_PROGRESS);
    }

    public void complete() {
        if (lines.isEmpty()) {
            throw new IllegalStateException("An order without lines cannot be completed");
        }
        changeStatus(OrderStatus.COMPLETED);
    }

    public void deliver() {
        changeStatus(OrderStatus.DELIVERED);
    }

    public void cancel() {
        changeStatus(OrderStatus.CANCELLED);
    }

    public PlateNumber plate() {
        return plate;
    }

    public PhoneNumber ownerPhone() {
        return ownerPhone;
    }

    /** Reasons of non-blocking blacklist matches that staff should see. */
    public List<String> warnings() {
        return warnings;
    }

    public List<RepairLine> lines() {
        return List.copyOf(lines);
    }

    public OrderStatus status() {
        return status;
    }

    private void changeStatus(OrderStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Cannot change status from " + status + " to " + target);
        }
        status = target;
    }
}
