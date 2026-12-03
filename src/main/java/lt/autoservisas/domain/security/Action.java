package lt.autoservisas.domain.security;

/** Things a user may try to do. Each action has its row in the permission matrix. */
public enum Action {
    VIEW_ORDER,
    MANAGE_ORDER,
    APPROVE_ESTIMATE,
    CREATE_BOOKING,
    VIEW_BLACKLIST,
    MANAGE_BLACKLIST,
    VIEW_REPORTS,
    MANAGE_SETTINGS,
    MANAGE_USERS
}
