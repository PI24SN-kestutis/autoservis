package lt.autoservisas.domain.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RoleTest {

    @ParameterizedTest
    @CsvSource({
        "AUTOSERVISO_MEISTRAS,       autoserviso.meistras",
        "AUTO_SAVININKAS,            auto.savininkas",
        "AUTOSERVISO_VADOVAS,        autoserviso.vadovas",
        "SISTEMOS_ADMINISTRATORIUS,  sistemos.administratorius"
    })
    void identifiersMatchTheBusinessPlan(Role role, String id) {
        assertThat(role.id()).isEqualTo(id);
        assertThat(Role.fromId(id)).isEqualTo(role);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void everyRoleCanBeFoundByItsId(Role role) {
        assertThat(Role.fromId(role.id())).isEqualTo(role);
    }

    @Test
    void surroundingSpacesAreIgnored() {
        assertThat(Role.fromId("  auto.savininkas ")).isEqualTo(Role.AUTO_SAVININKAS);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"admin", "AUTO.SAVININKAS", "auto_savininkas"})
    void unknownIdIsRejected(String id) {
        assertThatIllegalArgumentException().isThrownBy(() -> Role.fromId(id));
    }
}
