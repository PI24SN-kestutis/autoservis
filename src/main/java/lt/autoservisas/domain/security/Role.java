package lt.autoservisas.domain.security;

/** Roles of the system. The identifier is the value used outside the code (headers, users). */
public enum Role {
    AUTOSERVISO_MEISTRAS("autoserviso.meistras"),
    AUTO_SAVININKAS("auto.savininkas"),
    AUTOSERVISO_VADOVAS("autoserviso.vadovas"),
    SISTEMOS_ADMINISTRATORIUS("sistemos.administratorius");

    private final String id;

    Role(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Role fromId(String id) {
        if (id != null) {
            String normalised = id.trim();
            for (Role role : values()) {
                if (role.id.equals(normalised)) {
                    return role;
                }
            }
        }
        throw new IllegalArgumentException("Unknown role: " + id);
    }
}
