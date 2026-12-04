package ir.ac.store.modules.feedback.domain.entity;

import ir.ac.store.modules.feedback.domain.valueobject.Score;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

public record Rating(UUID productId, UUID customerId, Score score) {
    public Rating {
        Rules.required(productId, "Product"); Rules.required(customerId, "Customer");
        Rules.required(score, "Rating");
    }
}
