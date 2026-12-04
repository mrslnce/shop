package ir.ac.store.modules.accounts.domain.valueobject;

import ir.ac.store.shared.kernel.Rules;

/** Immutable encoded PBKDF2 material. Never included in presentation views. */
public record PasswordHash(String salt, String digest, int iterations) {
    public PasswordHash {
        salt = Rules.text(salt, "Password salt");
        digest = Rules.text(digest, "Password hash");
        Rules.check(iterations > 0, "Hashing parameter is invalid.");
    }
    @Override public String toString() { return "[protected]"; }
}
