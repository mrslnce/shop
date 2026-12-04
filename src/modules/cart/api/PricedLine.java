package modules.cart.api;

import shared.kernel.Money;
import shared.kernel.Quantity;
import java.util.UUID;

public record PricedLine(UUID productId, String name, Money unitPrice, Quantity quantity,
                               int availableStock, boolean active) {
    public Money total() { return unitPrice.multiply(quantity); }
}
