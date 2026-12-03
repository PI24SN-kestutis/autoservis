package lt.autoservisas.domain.security;

/** How far a role may use an action. */
public enum Grant {
    /** Not allowed. */
    DENIED,
    /** Allowed only for things that belong to the user (own orders, own car). */
    OWN_ONLY,
    /** Allowed for everything. */
    ALL
}
