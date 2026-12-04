package modules.accounts.domain.valueobject;

import shared.kernel.Rules;
import java.util.UUID;

public record SessionRecord(UUID token, UUID userId) {
    public SessionRecord { Rules.required(token, "Session"); Rules.required(userId, "User"); }
}
