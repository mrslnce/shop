package ir.ac.store.modules.cart.api;

import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import java.util.UUID;

public record PricedLine(UUID productId, String name, Money unitPrice, Quantity quantity,
                               int availableStock, boolean active) {
    public Money total() { return unitPrice.multiply(quantity); }
}
