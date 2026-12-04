package ir.ac.store.modules.inventory.api;

import java.time.Instant;
import java.util.UUID;

public record StockMovementResult(UUID id, UUID productId, int delta,
    int resultingStock, UUID actorId, UUID orderId, Instant createdAt) { }
