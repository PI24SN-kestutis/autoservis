package lt.autoservisas.domain.security;

public class AccessDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(Role role, Action action) {
        super("Role " + role.id() + " is not allowed to " + action);
    }
}
