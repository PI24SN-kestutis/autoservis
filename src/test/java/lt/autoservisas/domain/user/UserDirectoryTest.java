package lt.autoservisas.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.Set;
import lt.autoservisas.domain.security.Role;
import org.junit.jupiter.api.Test;

class UserDirectoryTest {

    private final UserDirectory directory = new UserDirectory();

    @Test
    void addedUserCanBeFoundIgnoringCase() {
        directory.add("Jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        assertThat(directory.find("  JONAS ")).isPresent();
        assertThat(directory.find("petras")).isEmpty();
        assertThat(directory.find(null)).isEmpty();
    }

    @Test
    void duplicateUsernameIsRejected() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        assertThatIllegalStateException()
                .isThrownBy(() -> directory.add("JONAS", Set.of(Role.AUTO_SAVININKAS)));
    }

    @Test
    void userCanReceiveAnotherRole() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        UserAccount updated = directory.assign("jonas", Role.AUTOSERVISO_VADOVAS);

        assertThat(updated.roles()).containsExactlyInAnyOrder(Role.AUTOSERVISO_MEISTRAS, Role.AUTOSERVISO_VADOVAS);
        assertThat(directory.find("jonas")).contains(updated);
    }

    @Test
    void assigningTheSameRoleTwiceChangesNothing() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        UserAccount updated = directory.assign("jonas", Role.AUTOSERVISO_MEISTRAS);

        assertThat(updated.roles()).containsExactly(Role.AUTOSERVISO_MEISTRAS);
    }

    @Test
    void roleCanBeRevokedWhenAnotherRoleRemains() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS, Role.AUTOSERVISO_VADOVAS));

        UserAccount updated = directory.revoke("jonas", Role.AUTOSERVISO_VADOVAS);

        assertThat(updated.roles()).containsExactly(Role.AUTOSERVISO_MEISTRAS);
    }

    @Test
    void onlyRoleCannotBeRevoked() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        assertThatIllegalStateException().isThrownBy(() -> directory.revoke("jonas", Role.AUTOSERVISO_MEISTRAS));
    }

    @Test
    void roleThatIsNotAssignedCannotBeRevoked() {
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS, Role.AUTOSERVISO_VADOVAS));

        assertThatIllegalStateException().isThrownBy(() -> directory.revoke("jonas", Role.AUTO_SAVININKAS));
    }

    @Test
    void oneOfTwoAdministratorsCanLoseTheRole() {
        directory.add("admin1", Set.of(Role.SISTEMOS_ADMINISTRATORIUS, Role.AUTOSERVISO_VADOVAS));
        directory.add("admin2", Set.of(Role.SISTEMOS_ADMINISTRATORIUS));

        UserAccount updated = directory.revoke("admin1", Role.SISTEMOS_ADMINISTRATORIUS);

        assertThat(updated.hasRole(Role.SISTEMOS_ADMINISTRATORIUS)).isFalse();
    }

    @Test
    void lastAdministratorCannotLoseTheRole() {
        directory.add("admin", Set.of(Role.SISTEMOS_ADMINISTRATORIUS, Role.AUTOSERVISO_VADOVAS));
        directory.add("jonas", Set.of(Role.AUTOSERVISO_MEISTRAS));

        assertThatIllegalStateException()
                .isThrownBy(() -> directory.revoke("admin", Role.SISTEMOS_ADMINISTRATORIUS))
                .withMessageContaining("last administrator");
    }

    @Test
    void unknownUserIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> directory.assign("nobody", Role.AUTO_SAVININKAS));
        assertThatIllegalArgumentException().isThrownBy(() -> directory.revoke("nobody", Role.AUTO_SAVININKAS));
    }
}
