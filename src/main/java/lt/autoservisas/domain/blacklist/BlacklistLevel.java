package lt.autoservisas.domain.blacklist;

/** Declared from the mildest to the strictest, the order is used to pick the strictest match. */
public enum BlacklistLevel {
    /** The order may be registered, but staff must be warned. */
    WARNING,
    /** New orders must be rejected. */
    BLOCKED
}
