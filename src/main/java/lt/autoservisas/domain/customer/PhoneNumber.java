package lt.autoservisas.domain.customer;

import java.util.regex.Pattern;

/**
 * Phone number in international format. Local Lithuanian numbers (prefix 8 or 0) are converted
 * to +370, so the same person is recognised however the number was typed.
 */
public record PhoneNumber(String value) {

    private static final Pattern SEPARATORS = Pattern.compile("[\\s()-]");
    private static final Pattern INTERNATIONAL = Pattern.compile("\\+[1-9]\\d{7,14}");
    private static final Pattern LOCAL_LITHUANIAN = Pattern.compile("[80]\\d{8}");
    private static final String LITHUANIAN_CODE = "+370";
    private static final int LITHUANIAN_LENGTH = 12;

    public PhoneNumber {
        if (value == null) {
            throw new IllegalArgumentException("Phone number is required");
        }
        String digits = SEPARATORS.matcher(value).replaceAll("");
        if (LOCAL_LITHUANIAN.matcher(digits).matches()) {
            digits = LITHUANIAN_CODE + digits.substring(1);
        }
        boolean wrongLithuanianLength =
                digits.startsWith(LITHUANIAN_CODE) && digits.length() != LITHUANIAN_LENGTH;
        if (!INTERNATIONAL.matcher(digits).matches() || wrongLithuanianLength) {
            throw new IllegalArgumentException("Invalid phone number: " + value);
        }
        value = digits;
    }
}
