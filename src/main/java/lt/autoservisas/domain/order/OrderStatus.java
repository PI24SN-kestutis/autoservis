package lt.autoservisas.domain.order;

public enum OrderStatus {
    REGISTERED,
    IN_PROGRESS,
    COMPLETED,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus target) {
        return switch (this) {
            case REGISTERED -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == COMPLETED;
            case COMPLETED -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public boolean allowsLineChanges() {
        return this == REGISTERED || this == IN_PROGRESS;
    }
}
