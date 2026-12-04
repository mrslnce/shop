package modules.feedback.domain.entity;

import modules.feedback.domain.valueobject.Score;
import shared.kernel.Rules;
import java.util.UUID;

public record Rating(UUID productId, UUID customerId, Score score) {
    public Rating {
        Rules.required(productId, "Product"); Rules.required(customerId, "Customer");
        Rules.required(score, "Rating");
    }
}
