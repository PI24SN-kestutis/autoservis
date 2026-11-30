package lt.autoservisas.domain.order;

import java.util.List;

/** Thrown when an order is registered for a blocked vehicle or owner. */
public class BlacklistedException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public BlacklistedException(List<String> reasons) {
        super("Vehicle or owner is blacklisted: " + String.join("; ", reasons));
    }
}
