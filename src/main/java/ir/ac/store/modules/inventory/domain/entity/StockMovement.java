package ir.ac.store.modules.inventory.domain.entity;

import ir.ac.store.shared.kernel.Rules;
import java.time.Instant;
import java.util.UUID;

public record StockMovement(UUID id, UUID productId, int delta, int resultingStock,
                            UUID actorId, UUID orderId, Instant createdAt) {
    public StockMovement {
        Rules.required(id, "Movement ID"); Rules.required(productId, "Product");
        Rules.required(actorId, "Actor ID"); Rules.required(createdAt, "Time");
        Rules.check(delta != 0 && resultingStock >= 0, "Stock movement is invalid.");
    }
}
