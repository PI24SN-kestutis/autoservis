package lt.autoservisas.domain.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class AccessPolicyTest {

    private final AccessPolicy policy = new AccessPolicy();

    /** This table is the permission matrix of docs/business-plan.md. */
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        // action,           mechanic,  owner,     manager, administrator
        "VIEW_ORDER,         OWN_ONLY,  OWN_ONLY,  ALL,     ALL",
        "MANAGE_ORDER,       OWN_ONLY,  DENIED,    ALL,     DENIED",
        "APPROVE_ESTIMATE,   DENIED,    OWN_ONLY,  DENIED,  DENIED",
        "CREATE_BOOKING,     DENIED,    OWN_ONLY,  ALL,     DENIED",
        "VIEW_BLACKLIST,     ALL,       DENIED,    ALL,     ALL",
        "MANAGE_BLACKLIST,   DENIED,    DENIED,    ALL,     DENIED",
        "VIEW_REPORTS,       DENIED,    DENIED,    ALL,     DENIED",
        "MANAGE_SETTINGS,    DENIED,    DENIED,    ALL,     DENIED",
        "MANAGE_USERS,       DENIED,    DENIED,    DENIED,  ALL"
    })
    void matrixMatchesTheBusinessPlan(Action action, Grant mechanic, Grant owner, Grant manager,
            Grant administrator) {
        assertThat(policy.grantFor(Role.AUTOSERVISO_MEISTRAS, action)).isEqualTo(mechanic);
        assertThat(policy.grantFor(Role.AUTO_SAVININKAS, action)).isEqualTo(owner);
        assertThat(policy.grantFor(Role.AUTOSERVISO_VADOVAS, action)).isEqualTo(manager);
        assertThat(policy.grantFor(Role.SISTEMOS_ADMINISTRATORIUS, action)).isEqualTo(administrator);
    }

    @ParameterizedTest
    @EnumSource(Action.class)
    void everyActionIsDefinedForEveryRole(Action action) {
        for (Role role : Role.values()) {
            assertThat(policy.grantFor(role, action)).isNotNull();
        }
    }

    @Test
    void ownOnlyGrantRequiresOwnership() {
        assertThat(policy.isAllowed(Role.AUTO_SAVININKAS, Action.VIEW_ORDER, true)).isTrue();
        assertThat(policy.isAllowed(Role.AUTO_SAVININKAS, Action.VIEW_ORDER, false)).isFalse();
        assertThat(policy.isAllowed(Role.AUTOSERVISO_MEISTRAS, Action.MANAGE_ORDER, false)).isFalse();
    }

    @Test
    void fullGrantIgnoresOwnership() {
        assertThat(policy.isAllowed(Role.AUTOSERVISO_VADOVAS, Action.VIEW_ORDER, false)).isTrue();
        assertThat(policy.isAllowed(Role.AUTOSERVISO_VADOVAS, Action.VIEW_ORDER, true)).isTrue();
    }

    @Test
    void deniedGrantIsNeverOverriddenByOwnership() {
        assertThat(policy.isAllowed(Role.AUTO_SAVININKAS, Action.MANAGE_ORDER, true)).isFalse();
        assertThat(policy.isAllowed(Role.SISTEMOS_ADMINISTRATORIUS, Action.APPROVE_ESTIMATE, true)).isFalse();
    }

    @Test
    void administratorCannotMakeBusinessDecisions() {
        Role administrator = Role.SISTEMOS_ADMINISTRATORIUS;

        assertThat(policy.isAllowed(administrator, Action.MANAGE_BLACKLIST, false)).isFalse();
        assertThat(policy.isAllowed(administrator, Action.MANAGE_ORDER, false)).isFalse();
        assertThat(policy.isAllowed(administrator, Action.MANAGE_SETTINGS, false)).isFalse();
    }

    @Test
    void onlyAdministratorManagesUsers() {
        for (Role role : Role.values()) {
            boolean expected = role == Role.SISTEMOS_ADMINISTRATORIUS;
            assertThat(policy.isAllowed(role, Action.MANAGE_USERS, true)).isEqualTo(expected);
        }
    }

    @Test
    void requirePassesWhenAllowed() {
        assertThatCode(() -> policy.require(Role.AUTOSERVISO_VADOVAS, Action.MANAGE_BLACKLIST, false))
                .doesNotThrowAnyException();
    }

    @Test
    void requireThrowsWhenNotAllowed() {
        assertThatThrownBy(() -> policy.require(Role.AUTO_SAVININKAS, Action.MANAGE_BLACKLIST, true))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("auto.savininkas")
                .hasMessageContaining("MANAGE_BLACKLIST");
    }

    @Test
    void missingRoleOrActionIsRejected() {
        assertThatNullPointerException().isThrownBy(() -> policy.grantFor(null, Action.VIEW_ORDER));
        assertThatNullPointerException().isThrownBy(() -> policy.grantFor(Role.AUTO_SAVININKAS, null));
    }
}
