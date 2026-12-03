package lt.autoservisas.app;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import lt.autoservisas.domain.blacklist.BlacklistEntry;
import lt.autoservisas.domain.blacklist.BlacklistLevel;
import lt.autoservisas.domain.blacklist.BlacklistPolicy;
import lt.autoservisas.domain.blacklist.BlacklistVerdict;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.estimate.Estimate;
import lt.autoservisas.domain.estimate.EstimateCalculator;
import lt.autoservisas.domain.estimate.LineType;
import lt.autoservisas.domain.estimate.RepairLine;
import lt.autoservisas.domain.order.RepairOrder;
import lt.autoservisas.domain.security.AccessPolicy;
import lt.autoservisas.domain.security.Action;
import lt.autoservisas.domain.security.Grant;
import lt.autoservisas.domain.security.Role;
import lt.autoservisas.domain.vehicle.PlateNumber;

/**
 * Use cases of the application. Checks permissions, then calls the domain.
 * Data is kept in memory (it is lost when the application stops).
 */
public class AutoservisService {

    private final Clock clock;
    private final AccessPolicy accessPolicy = new AccessPolicy();
    private final BlacklistPolicy blacklistPolicy = new BlacklistPolicy();
    private final EstimateCalculator calculator = new EstimateCalculator();
    private final Map<Long, StoredOrder> orders = new TreeMap<>();
    private final List<BlacklistEntry> blacklist = new ArrayList<>();
    private long nextOrderId = 1;

    public AutoservisService(Clock clock) {
        this.clock = clock;
    }

    // ---- orders ----

    public synchronized StoredOrder registerOrder(Role role, String user, String plate, String ownerPhone) {
        accessPolicy.require(role, Action.MANAGE_ORDER, true);
        PlateNumber plateNumber = new PlateNumber(plate);
        PhoneNumber phone = new PhoneNumber(ownerPhone);
        BlacklistVerdict verdict = blacklistPolicy.check(blacklist, plateNumber, phone, today());
        RepairOrder order = RepairOrder.register(plateNumber, phone, verdict);
        StoredOrder stored = new StoredOrder(nextOrderId++, order, user == null ? "" : user.trim());
        orders.put(stored.id(), stored);
        return stored;
    }

    public synchronized StoredOrder getOrder(Role role, String user, long id) {
        StoredOrder stored = find(id);
        accessPolicy.require(role, Action.VIEW_ORDER, isOwner(role, user, stored));
        return stored;
    }

    /** Orders the role may see: all for manager and administrator, only own ones for the others. */
    public synchronized List<StoredOrder> listOrders(Role role, String user) {
        return orders.values().stream()
                .filter(stored -> accessPolicy.isAllowed(role, Action.VIEW_ORDER, isOwner(role, user, stored)))
                .toList();
    }

    /** True if the role may ever do the action (for showing or hiding buttons). */
    public boolean isPermitted(Role role, Action action) {
        return accessPolicy.grantFor(role, action) != Grant.DENIED;
    }

    public synchronized StoredOrder addLine(Role role, String user, long id, String description,
            LineType type, BigDecimal quantity, BigDecimal unitPrice) {
        StoredOrder stored = find(id);
        accessPolicy.require(role, Action.MANAGE_ORDER, isOwner(role, user, stored));
        stored.order().addLine(new RepairLine(description, type, quantity, unitPrice));
        return stored;
    }

    /** @param action one of start, complete, deliver, cancel */
    public synchronized StoredOrder changeStatus(Role role, String user, long id, String action) {
        StoredOrder stored = find(id);
        accessPolicy.require(role, Action.MANAGE_ORDER, isOwner(role, user, stored));
        String name = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
        switch (name) {
            case "start" -> stored.order().start();
            case "complete" -> stored.order().complete();
            case "deliver" -> stored.order().deliver();
            case "cancel" -> stored.order().cancel();
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        }
        return stored;
    }

    public synchronized Estimate estimate(Role role, String user, long id, int completedVisits) {
        StoredOrder stored = getOrder(role, user, id);
        return calculator.calculate(stored.order().lines(), completedVisits);
    }

    // ---- blacklist ----

    public synchronized List<StoredBlacklistEntry> listBlacklist(Role role) {
        accessPolicy.require(role, Action.VIEW_BLACKLIST, false);
        List<StoredBlacklistEntry> result = new ArrayList<>();
        for (int i = 0; i < blacklist.size(); i++) {
            result.add(new StoredBlacklistEntry(i, blacklist.get(i)));
        }
        return result;
    }

    public synchronized StoredBlacklistEntry addToBlacklist(Role role, String plate, String ownerPhone,
            BlacklistLevel level, String reason, LocalDate validUntil) {
        accessPolicy.require(role, Action.MANAGE_BLACKLIST, false);
        BlacklistEntry entry = BlacklistEntry.create(
                isBlank(plate) ? null : new PlateNumber(plate),
                isBlank(ownerPhone) ? null : new PhoneNumber(ownerPhone),
                level, reason, today(), validUntil);
        blacklist.add(entry);
        return new StoredBlacklistEntry(blacklist.size() - 1, entry);
    }

    public synchronized StoredBlacklistEntry removeFromBlacklist(Role role, int id) {
        accessPolicy.require(role, Action.MANAGE_BLACKLIST, false);
        if (id < 0 || id >= blacklist.size()) {
            throw new NotFoundException("Blacklist entry not found: " + id);
        }
        BlacklistEntry removed = blacklist.get(id).remove(today());
        blacklist.set(id, removed);
        return new StoredBlacklistEntry(id, removed);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    // ---- helpers ----

    private StoredOrder find(long id) {
        StoredOrder stored = orders.get(id);
        if (stored == null) {
            throw new NotFoundException("Order not found: " + id);
        }
        return stored;
    }

    /** Mechanic owns the orders he registered, car owner owns orders of his own phone number. */
    private boolean isOwner(Role role, String user, StoredOrder stored) {
        if (user == null || user.isBlank()) {
            return false;
        }
        return switch (role) {
            case AUTOSERVISO_MEISTRAS -> user.trim().equals(stored.createdBy());
            case AUTO_SAVININKAS -> sameOwner(user, stored.order().ownerPhone());
            case AUTOSERVISO_VADOVAS, SISTEMOS_ADMINISTRATORIUS -> false;
        };
    }

    private static boolean sameOwner(String user, PhoneNumber ownerPhone) {
        try {
            return new PhoneNumber(user).equals(ownerPhone);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
