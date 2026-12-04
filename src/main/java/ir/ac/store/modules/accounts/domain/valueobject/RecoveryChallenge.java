package ir.ac.store.modules.accounts.domain.valueobject;

import ir.ac.store.shared.kernel.Rules;
import java.time.Instant;
import java.util.UUID;

public record RecoveryChallenge(String identity, UUID userId, String code, Instant expiresAt) {
    public RecoveryChallenge {
        identity = Rules.text(identity, "Identifier"); Rules.required(userId, "User");
        code = Rules.text(code, "Code"); Rules.required(expiresAt, "Expiration time");
    }
    public boolean accepts(String entered, Instant now) { return now.isBefore(expiresAt) && code.equals(entered); }
}
