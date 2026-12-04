package modules.inventory.api;

import java.util.UUID;

public record StockSnapshot(UUID productId, int quantity) { }
