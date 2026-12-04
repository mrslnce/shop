package ir.ac.store.modules.feedback.domain.entity;

import ir.ac.store.shared.kernel.Rules;
import java.time.Instant;
import java.util.UUID;

public record Review(UUID id, UUID productId, UUID customerId, String text, Instant createdAt) {
    public Review {
        Rules.required(id, "Review ID"); Rules.required(productId, "Product");
        Rules.required(customerId, "Customer"); Rules.required(createdAt, "Time");
        text = Rules.text(text, "Review text");
    }
}
