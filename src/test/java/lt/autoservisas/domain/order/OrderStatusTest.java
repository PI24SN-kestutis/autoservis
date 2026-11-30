package lt.autoservisas.domain.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** State transition testing: every allowed transition and every terminal state. */
class OrderStatusTest {

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
        "REGISTERED,  IN_PROGRESS, true",
        "REGISTERED,  CANCELLED,   true",
        "REGISTERED,  COMPLETED,   false",
        "IN_PROGRESS, COMPLETED,   true",
        "IN_PROGRESS, CANCELLED,   false",
        "IN_PROGRESS, REGISTERED,  false",
        "COMPLETED,   DELIVERED,   true",
        "COMPLETED,   IN_PROGRESS, false"
    })
    void transitionsFollowTheLifeCycle(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void nothingFollowsATerminalState(OrderStatus target) {
        assertThat(OrderStatus.DELIVERED.canTransitionTo(target)).isFalse();
        assertThat(OrderStatus.CANCELLED.canTransitionTo(target)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "REGISTERED,  true",
        "IN_PROGRESS, true",
        "COMPLETED,   false",
        "DELIVERED,   false",
        "CANCELLED,   false"
    })
    void linesCanChangeOnlyBeforeCompletion(OrderStatus status, boolean allowed) {
        assertThat(status.allowsLineChanges()).isEqualTo(allowed);
    }
}
