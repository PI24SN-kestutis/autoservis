package lt.autoservisas.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lt.autoservisas.domain.blacklist.BlacklistLevel;
import lt.autoservisas.domain.estimate.Estimate;
import lt.autoservisas.domain.estimate.LineType;
import lt.autoservisas.domain.order.BlacklistedException;
import lt.autoservisas.domain.order.OrderStatus;
import lt.autoservisas.domain.security.AccessDeniedException;
import lt.autoservisas.domain.security.Role;
import org.junit.jupiter.api.Test;

class AutoservisServiceTest {

    private static final Role MECHANIC = Role.AUTOSERVISO_MEISTRAS;
    private static final Role OWNER = Role.AUTO_SAVININKAS;
    private static final Role MANAGER = Role.AUTOSERVISO_VADOVAS;
    private static final Role ADMIN = Role.SISTEMOS_ADMINISTRATORIUS;
    private static final String PHONE = "+37060000001";

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
    private final AutoservisService service = new AutoservisService(clock);

    private StoredOrder registerAs(Role role, String user) {
        return service.registerOrder(role, user, "ABC 123", PHONE);
    }

    // ---- orders ----

    @Test
    void managerRegistersOrderWithNormalisedPlate() {
        StoredOrder stored = registerAs(MANAGER, "vadovas");

        assertThat(stored.id()).isEqualTo(1);
        assertThat(stored.order().plate().value()).isEqualTo("ABC123");
        assertThat(stored.order().status()).isEqualTo(OrderStatus.REGISTERED);
    }

    @Test
    void orderIdsGrow() {
        assertThat(registerAs(MANAGER, "v").id()).isEqualTo(1);
        assertThat(registerAs(MANAGER, "v").id()).isEqualTo(2);
    }

    @Test
    void ownerAndAdministratorCannotRegisterOrders() {
        assertThatThrownBy(() -> registerAs(OWNER, PHONE)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> registerAs(ADMIN, "admin")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void invalidPlateOrPhoneIsRejected() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.registerOrder(MANAGER, "v", "!", PHONE));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.registerOrder(MANAGER, "v", "ABC123", "123"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.registerOrder(MANAGER, "v", null, PHONE));
    }

    @Test
    void unknownOrderIsNotFound() {
        assertThatThrownBy(() -> service.getOrder(MANAGER, "v", 99)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void mechanicSeesOnlyOwnOrders() {
        StoredOrder stored = registerAs(MECHANIC, "jonas");

        assertThat(service.getOrder(MECHANIC, "jonas", stored.id())).isSameAs(stored);
        assertThatThrownBy(() -> service.getOrder(MECHANIC, "petras", stored.id()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.getOrder(MECHANIC, null, stored.id()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.getOrder(MECHANIC, " ", stored.id()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void carOwnerSeesOnlyOrdersOfHisPhoneNumber() {
        StoredOrder stored = registerAs(MANAGER, "v");

        assertThat(service.getOrder(OWNER, "8 600 00001", stored.id())).isSameAs(stored);
        assertThatThrownBy(() -> service.getOrder(OWNER, "+37060000002", stored.id()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.getOrder(OWNER, "not a phone", stored.id()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void managerAndAdministratorSeeAllOrders() {
        StoredOrder stored = registerAs(MECHANIC, "jonas");

        assertThat(service.getOrder(MANAGER, null, stored.id())).isSameAs(stored);
        assertThat(service.getOrder(ADMIN, null, stored.id())).isSameAs(stored);
    }

    @Test
    void linesAndEstimate() {
        StoredOrder stored = registerAs(MANAGER, "v");
        service.addLine(MANAGER, "v", stored.id(), "Diagnostics", LineType.LABOR,
                new BigDecimal("2"), new BigDecimal("40.00"));
        service.addLine(MANAGER, "v", stored.id(), "Oil filter", LineType.PART,
                new BigDecimal("1"), new BigDecimal("20.00"));

        Estimate estimate = service.estimate(MANAGER, "v", stored.id(), 0);

        assertThat(estimate.netTotal()).isEqualByComparingTo("100.00");
        assertThat(estimate.vat()).isEqualByComparingTo("21.00");
        assertThat(estimate.total()).isEqualByComparingTo("121.00");
    }

    @Test
    void estimateAppliesLoyaltyDiscountToLaborOnly() {
        StoredOrder stored = registerAs(MANAGER, "v");
        service.addLine(MANAGER, "v", stored.id(), "Work", LineType.LABOR,
                new BigDecimal("1"), new BigDecimal("100.00"));

        Estimate estimate = service.estimate(MANAGER, "v", stored.id(), 3);

        assertThat(estimate.discount()).isEqualByComparingTo("5.00");
    }

    @Test
    void ownerCannotChangeOrderEvenOwnOne() {
        StoredOrder stored = registerAs(MANAGER, "v");

        assertThatThrownBy(() -> service.addLine(OWNER, PHONE, stored.id(), "x", LineType.PART,
                BigDecimal.ONE, BigDecimal.ONE)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.changeStatus(OWNER, PHONE, stored.id(), "cancel"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void invalidLineIsRejected() {
        StoredOrder stored = registerAs(MANAGER, "v");

        assertThatIllegalArgumentException().isThrownBy(() -> service.addLine(MANAGER, "v", stored.id(),
                "x", LineType.PART, BigDecimal.ZERO, BigDecimal.ONE));
    }

    @Test
    void statusFlow() {
        StoredOrder stored = registerAs(MANAGER, "v");
        service.addLine(MANAGER, "v", stored.id(), "x", LineType.PART, BigDecimal.ONE, BigDecimal.ONE);

        service.changeStatus(MANAGER, "v", stored.id(), "start");
        service.changeStatus(MANAGER, "v", stored.id(), " COMPLETE ");
        service.changeStatus(MANAGER, "v", stored.id(), "deliver");

        assertThat(stored.order().status()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void orderCanBeCancelledWhileRegistered() {
        StoredOrder stored = registerAs(MANAGER, "v");

        service.changeStatus(MANAGER, "v", stored.id(), "cancel");

        assertThat(stored.order().status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void illegalTransitionIsConflict() {
        StoredOrder stored = registerAs(MANAGER, "v");

        assertThatIllegalStateException()
                .isThrownBy(() -> service.changeStatus(MANAGER, "v", stored.id(), "deliver"));
    }

    @Test
    void unknownOrMissingActionIsRejected() {
        StoredOrder stored = registerAs(MANAGER, "v");

        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.changeStatus(MANAGER, "v", stored.id(), "explode"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.changeStatus(MANAGER, "v", stored.id(), null));
    }

    @Test
    void listShowsOrdersByRole() {
        registerAs(MECHANIC, "jonas");
        registerAs(MECHANIC, "petras");
        service.registerOrder(MANAGER, "v", "XYZ 999", "+37060000002");

        assertThat(service.listOrders(MANAGER, null)).hasSize(3);
        assertThat(service.listOrders(ADMIN, null)).hasSize(3);
        assertThat(service.listOrders(MECHANIC, "jonas")).hasSize(1);
        assertThat(service.listOrders(MECHANIC, null)).isEmpty();
        assertThat(service.listOrders(OWNER, "+37060000002")).hasSize(1);
    }

    @Test
    void permittedActionsAreKnownForTheMenu() {
        assertThat(service.isPermitted(MANAGER, lt.autoservisas.domain.security.Action.MANAGE_BLACKLIST)).isTrue();
        assertThat(service.isPermitted(MECHANIC, lt.autoservisas.domain.security.Action.VIEW_BLACKLIST)).isTrue();
        assertThat(service.isPermitted(OWNER, lt.autoservisas.domain.security.Action.VIEW_BLACKLIST)).isFalse();
    }

    // ---- blacklist ----

    @Test
    void blockedPlateCannotRegisterOrder() {
        service.addToBlacklist(MANAGER, "ABC-123", null, BlacklistLevel.BLOCKED, "Did not pay", null);

        assertThatThrownBy(() -> registerAs(MANAGER, "v")).isInstanceOf(BlacklistedException.class);
    }

    @Test
    void blockedOwnerPhoneCannotRegisterOrder() {
        service.addToBlacklist(MANAGER, null, "860000001", BlacklistLevel.BLOCKED, "Abusive", null);

        assertThatThrownBy(() -> service.registerOrder(MANAGER, "v", "XYZ999", PHONE))
                .isInstanceOf(BlacklistedException.class);
    }

    @Test
    void warningDoesNotBlockButIsShown() {
        service.addToBlacklist(MANAGER, "ABC123", "", BlacklistLevel.WARNING, "Late payer", null);

        StoredOrder stored = registerAs(MANAGER, "v");

        assertThat(stored.order().warnings()).containsExactly("Late payer");
    }

    @Test
    void removedEntryNoLongerBlocks() {
        StoredBlacklistEntry entry =
                service.addToBlacklist(MANAGER, "ABC123", null, BlacklistLevel.BLOCKED, "Reason", null);

        StoredBlacklistEntry removed = service.removeFromBlacklist(MANAGER, entry.id());

        assertThat(removed.entry().removedOn()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(registerAs(MANAGER, "v").order().warnings()).isEmpty();
        assertThat(service.listBlacklist(MANAGER)).hasSize(1);
    }

    @Test
    void removingTwiceIsConflict() {
        StoredBlacklistEntry entry =
                service.addToBlacklist(MANAGER, "ABC123", null, BlacklistLevel.WARNING, "Reason", null);
        service.removeFromBlacklist(MANAGER, entry.id());

        assertThatIllegalStateException().isThrownBy(() -> service.removeFromBlacklist(MANAGER, entry.id()));
    }

    @Test
    void removingUnknownEntryIsNotFound() {
        assertThatThrownBy(() -> service.removeFromBlacklist(MANAGER, 0)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.removeFromBlacklist(MANAGER, -1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void entryNeedsReasonAndPlateOrPhone() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> service.addToBlacklist(MANAGER, "ABC123", null, BlacklistLevel.WARNING, " ", null));
        assertThatIllegalArgumentException().isThrownBy(
                () -> service.addToBlacklist(MANAGER, null, null, BlacklistLevel.WARNING, "Reason", null));
    }

    @Test
    void blacklistRulesFollowTheRoles() {
        assertThat(service.listBlacklist(MECHANIC)).isEmpty();
        assertThat(service.listBlacklist(ADMIN)).isEmpty();
        assertThatThrownBy(() -> service.listBlacklist(OWNER)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.addToBlacklist(MECHANIC, "ABC123", null,
                BlacklistLevel.WARNING, "Reason", null)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.removeFromBlacklist(ADMIN, 0))
                .isInstanceOf(AccessDeniedException.class);
    }
}
