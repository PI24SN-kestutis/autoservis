package lt.autoservisas.web.api;

import lt.autoservisas.domain.security.Role;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** There is no real login yet: the caller says who he is with the X-Role (and X-User) headers. */
public final class ApiHeaders {

    public static final String ROLE = "X-Role";
    public static final String USER = "X-User";

    private ApiHeaders() {
    }

    /** @throws ResponseStatusException 401 if the header is missing or the role is unknown */
    public static Role role(String header) {
        if (header == null || header.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Header " + ROLE + " is required");
        }
        try {
            return Role.fromId(header);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown role: " + header);
        }
    }
}
