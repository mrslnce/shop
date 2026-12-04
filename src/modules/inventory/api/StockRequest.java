package modules.inventory.api;

import shared.kernel.Quantity;
import shared.kernel.Rules;
import java.util.UUID;

public record StockRequest(UUID productId, Quantity quantity) {
    public StockRequest { Rules.required(productId, "Product"); Rules.required(quantity, "Quantity"); }
}
