package lt.autoservisas.domain.vehicle;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Vehicle registration number in a normalised form, so that "abc 123" and "ABC-123" are equal.
 * Foreign and personalised plates are allowed, therefore only length and characters are checked.
 */
public record PlateNumber(String value) {

    private static final Pattern SEPARATORS = Pattern.compile("[\\s-]");
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9]{2,8}");

    public PlateNumber {
        if (value == null) {
            throw new IllegalArgumentException("Plate number is required");
        }
        value = SEPARATORS.matcher(value).replaceAll("").toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Plate number must contain 2-8 letters or digits: " + value);
        }
    }
}
