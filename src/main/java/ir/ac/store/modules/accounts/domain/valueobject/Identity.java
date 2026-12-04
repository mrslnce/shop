package ir.ac.store.modules.accounts.domain.valueobject;

import ir.ac.store.shared.kernel.Rules;
import java.util.Locale;

/** Canonical login identifier: an email address or a mobile number. */
public record Identity(String value) {
    public Identity {
        value = Rules.text(value, "Email or mobile number");
        if (value.contains("@")) {
            value = value.toLowerCase(Locale.ROOT);
            Rules.check(value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"), "Email format is invalid.");
        } else {
            Rules.check(value.matches("\\+?[0-9]{8,15}"), "Mobile number format is invalid.");
        }
    }
}
