package lt.autoservisas.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.Set;
import lt.autoservisas.domain.security.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UserAccountTest {

    @Test
    void usernameIsTrimmedAndLowerCased() {
        UserAccount account = new UserAccount("  Jonas.Petraitis ", Set.of(Role.AUTO_SAVININKAS));

        assertThat(account.username()).isEqualTo("jonas.petraitis");
    }

    @Test
    void hasRoleReportsAssignedRolesOnly() {
        UserAccount account = new UserAccount("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        assertThat(account.hasRole(Role.AUTOSERVISO_MEISTRAS)).isTrue();
        assertThat(account.hasRole(Role.AUTOSERVISO_VADOVAS)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void blankUsernameIsRejected(String username) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new UserAccount(username, Set.of(Role.AUTO_SAVININKAS)));
    }

    @Test
    void userWithoutRoleIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> new UserAccount("jonas", Set.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new UserAccount("jonas", null));
    }

    @Test
    void rolesCannotBeChangedFromOutside() {
        Set<Role> source = EnumSet.of(Role.AUTO_SAVININKAS);
        UserAccount account = new UserAccount("jonas", source);

        source.add(Role.SISTEMOS_ADMINISTRATORIUS);

        assertThat(account.roles()).containsExactly(Role.AUTO_SAVININKAS);
        assertThatThrownBy(() -> account.roles().add(Role.AUTOSERVISO_VADOVAS))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
