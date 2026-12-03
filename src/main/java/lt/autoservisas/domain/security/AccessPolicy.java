package lt.autoservisas.domain.security;

import static lt.autoservisas.domain.security.Action.APPROVE_ESTIMATE;
import static lt.autoservisas.domain.security.Action.CREATE_BOOKING;
import static lt.autoservisas.domain.security.Action.MANAGE_BLACKLIST;
import static lt.autoservisas.domain.security.Action.MANAGE_ORDER;
import static lt.autoservisas.domain.security.Action.MANAGE_SETTINGS;
import static lt.autoservisas.domain.security.Action.MANAGE_USERS;
import static lt.autoservisas.domain.security.Action.VIEW_BLACKLIST;
import static lt.autoservisas.domain.security.Action.VIEW_ORDER;
import static lt.autoservisas.domain.security.Action.VIEW_REPORTS;
import static lt.autoservisas.domain.security.Grant.ALL;
import static lt.autoservisas.domain.security.Grant.DENIED;
import static lt.autoservisas.domain.security.Grant.OWN_ONLY;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** The permission matrix of docs/business-plan.md, in one place. */
public class AccessPolicy {

    /** Grants are listed in the order of {@link Role#values()}: mechanic, owner, manager, administrator. */
    private static final Map<Action, Grant[]> MATRIX = new EnumMap<>(Action.class);

    static {
        //   action             mechanic   owner      manager  administrator
        rule(VIEW_ORDER,       OWN_ONLY,  OWN_ONLY,  ALL,     ALL);
        rule(MANAGE_ORDER,     OWN_ONLY,  DENIED,    ALL,     DENIED);
        rule(APPROVE_ESTIMATE, DENIED,    OWN_ONLY,  DENIED,  DENIED);
        rule(CREATE_BOOKING,   DENIED,    OWN_ONLY,  ALL,     DENIED);
        rule(VIEW_BLACKLIST,   ALL,       DENIED,    ALL,     ALL);
        rule(MANAGE_BLACKLIST, DENIED,    DENIED,    ALL,     DENIED);
        rule(VIEW_REPORTS,     DENIED,    DENIED,    ALL,     DENIED);
        rule(MANAGE_SETTINGS,  DENIED,    DENIED,    ALL,     DENIED);
        rule(MANAGE_USERS,     DENIED,    DENIED,    DENIED,  ALL);
    }

    private static void rule(Action action, Grant... grants) {
        MATRIX.put(action, grants);
    }

    public Grant grantFor(Role role, Action action) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(action, "action");
        return MATRIX.get(action)[role.ordinal()];
    }

    /**
     * @param isOwner whether the thing being accessed belongs to the user
     *                (the mechanic's own order, the owner's own car)
     */
    public boolean isAllowed(Role role, Action action, boolean isOwner) {
        return switch (grantFor(role, action)) {
            case ALL -> true;
            case OWN_ONLY -> isOwner;
            case DENIED -> false;
        };
    }

    /** @throws AccessDeniedException if the action is not allowed */
    public void require(Role role, Action action, boolean isOwner) {
        if (!isAllowed(role, action, isOwner)) {
            throw new AccessDeniedException(role, action);
        }
    }
}
