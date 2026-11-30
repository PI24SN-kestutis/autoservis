package lt.autoservisas.domain.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lt.autoservisas.domain.blacklist.BlacklistEntry;
import lt.autoservisas.domain.blacklist.BlacklistLevel;
import lt.autoservisas.domain.blacklist.BlacklistVerdict;
import lt.autoservisas.domain.customer.PhoneNumber;
import lt.autoservisas.domain.estimate.LineType;
import lt.autoservisas.domain.estimate.RepairLine;
import lt.autoservisas.domain.vehicle.PlateNumber;
import org.junit.jupiter.api.Test;

class RepairOrderTest {

    private static final PlateNumber PLATE = new PlateNumber("ABC123");
    private static final PhoneNumber PHONE = new PhoneNumber("+37060000001");
    private static final RepairLine LINE =
            new RepairLine("Diagnostics", LineType.LABOR, BigDecimal.ONE, BigDecimal.TEN);

    private static RepairOrder newOrder() {
        return RepairOrder.register(PLATE, PHONE, BlacklistVerdict.clear());
    }

    private static BlacklistVerdict verdict(BlacklistLevel level) {
        return new BlacklistVerdict(List.of(BlacklistEntry.create(
                PLATE, null, level, "Unpaid invoice", LocalDate.of(2026, 1, 1), null)));
    }

    @Test
    void newOrderIsRegisteredAndEmpty() {
        RepairOrder order = newOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.REGISTERED);
        assertThat(order.lines()).isEmpty();
        assertThat(order.warnings()).isEmpty();
        assertThat(order.plate()).isEqualTo(PLATE);
        assertThat(order.ownerPhone()).isEqualTo(PHONE);
    }

    @Test
    void blockedVehicleCannotBeRegistered() {
        assertThatThrownBy(() -> RepairOrder.register(PLATE, PHONE, verdict(BlacklistLevel.BLOCKED)))
                .isInstanceOf(BlacklistedException.class)
                .hasMessageContaining("Unpaid invoice");
    }

    @Test
    void warnedVehicleIsRegisteredWithAWarning() {
        RepairOrder order = RepairOrder.register(PLATE, PHONE, verdict(BlacklistLevel.WARNING));

        assertThat(order.warnings()).containsExactly("Unpaid invoice");
    }

    @Test
    void orderGoesThroughTheWholeLifeCycle() {
        RepairOrder order = newOrder();

        order.start();
        order.addLine(LINE);
        order.complete();
        order.deliver();

        assertThat(order.status()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.lines()).containsExactly(LINE);
    }

    @Test
    void registeredOrderCanBeCancelled() {
        RepairOrder order = newOrder();

        order.cancel();

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void orderWithoutLinesCannotBeCompleted() {
        RepairOrder order = newOrder();
        order.start();

        assertThatIllegalStateException().isThrownBy(order::complete);
        assertThat(order.status()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    void carCannotBeDeliveredBeforeTheWorkIsCompleted() {
        RepairOrder order = newOrder();
        order.start();

        assertThatIllegalStateException().isThrownBy(order::deliver);
    }

    @Test
    void linesCannotBeAddedAfterCompletion() {
        RepairOrder order = newOrder();
        order.addLine(LINE);
        order.start();
        order.complete();

        assertThatIllegalStateException().isThrownBy(() -> order.addLine(LINE));
    }

    @Test
    void returnedLinesCannotBeModifiedFromOutside() {
        RepairOrder order = newOrder();

        assertThatThrownBy(() -> order.lines().add(LINE)).isInstanceOf(UnsupportedOperationException.class);
    }
}
