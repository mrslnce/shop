package ir.ac.store.modules.ordering.api;

import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

/** Historical product name, unit price and quantity; no mutable product reference. */
public record OrderLineSnapshot(UUID productId, String productName, Money unitPrice, Quantity quantity) {
    public OrderLineSnapshot {
        Rules.required(productId, "Product");
        productName = Rules.text(productName, "Product name");
        Rules.required(unitPrice, "Price");
        Rules.required(quantity, "Quantity");
    }
    public Money total() { return unitPrice.multiply(quantity); }
}
