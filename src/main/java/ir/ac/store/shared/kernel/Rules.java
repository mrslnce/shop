package ir.ac.store.shared.kernel;

import java.util.Objects;
import java.util.UUID;

/** Shared boundary checks; required validation never relies on assertions. */
public final class Rules {
    private Rules() { }

    public static String text(String value, String field) {
        check(value != null && !value.isBlank(), field + " must not be blank.");
        return value.strip();
    }

    public static <T> T required(T value, String field) {
        check(value != null, field + " is required.");
        return value;
    }

    public static void check(boolean condition, String message) {
        if (!condition) { throw new ShopException(ShopException.Code.INVALID_INPUT, message); }
    }

    public static void owns(UUID actual, UUID expected) {
        if (!Objects.equals(actual, expected)) {
            throw new ShopException(ShopException.Code.FORBIDDEN, "You cannot access another user's data.");
        }
    }
}
