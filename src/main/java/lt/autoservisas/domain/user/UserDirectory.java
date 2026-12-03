package lt.autoservisas.domain.user;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lt.autoservisas.domain.security.Role;

/** Keeps users in memory and protects the rules about their roles. */
public class UserDirectory {

    private final Map<String, UserAccount> users = new HashMap<>();

    public UserAccount add(String username, Set<Role> roles) {
        UserAccount account = new UserAccount(username, roles);
        if (users.containsKey(account.username())) {
            throw new IllegalStateException("User already exists: " + account.username());
        }
        users.put(account.username(), account);
        return account;
    }

    public Optional<UserAccount> find(String username) {
        return Optional.ofNullable(username)
                .map(name -> users.get(name.trim().toLowerCase(Locale.ROOT)));
    }

    public UserAccount assign(String username, Role role) {
        UserAccount account = get(username);
        Set<Role> roles = EnumSet.copyOf(account.roles());
        roles.add(role);
        return save(new UserAccount(account.username(), roles));
    }

    /**
     * @throws IllegalStateException if the user does not have the role, it is their only role,
     *                               or they are the last administrator
     */
    public UserAccount revoke(String username, Role role) {
        UserAccount account = get(username);
        if (!account.hasRole(role)) {
            throw new IllegalStateException("User " + account.username() + " does not have role " + role.id());
        }
        if (account.roles().size() == 1) {
            throw new IllegalStateException("A user must keep at least one role");
        }
        if (role == Role.SISTEMOS_ADMINISTRATORIUS && administratorCount() == 1) {
            throw new IllegalStateException("The last administrator cannot lose the administrator role");
        }
        Set<Role> roles = EnumSet.copyOf(account.roles());
        roles.remove(role);
        return save(new UserAccount(account.username(), roles));
    }

    private long administratorCount() {
        return users.values().stream().filter(user -> user.hasRole(Role.SISTEMOS_ADMINISTRATORIUS)).count();
    }

    private UserAccount get(String username) {
        return find(username).orElseThrow(() -> new IllegalArgumentException("Unknown user: " + username));
    }

    private UserAccount save(UserAccount account) {
        users.put(account.username(), account);
        return account;
    }
}
