package ir.ac.store.modules.inventory.api;

import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

public record StockRequest(UUID productId, Quantity quantity) {
    public StockRequest { Rules.required(productId, "Product"); Rules.required(quantity, "Quantity"); }
}
