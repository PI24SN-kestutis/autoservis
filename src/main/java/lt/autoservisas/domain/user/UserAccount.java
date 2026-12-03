package lt.autoservisas.domain.user;

import java.util.Locale;
import java.util.Set;
import lt.autoservisas.domain.security.Role;

/** A user and the roles they have. A user always has at least one role. */
public record UserAccount(String username, Set<Role> roles) {

    public UserAccount {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException("A user must have at least one role");
        }
        username = username.trim().toLowerCase(Locale.ROOT);
        roles = Set.copyOf(roles);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }
}
