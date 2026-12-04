package modules.ordering.domain.valueobject;

import shared.kernel.Money;
import shared.kernel.Quantity;
import shared.kernel.Rules;
import java.util.UUID;

/** Historical product name, unit price and quantity; no mutable product reference. */
public record OrderLine(UUID productId, String productName, Money unitPrice, Quantity quantity) {
    public OrderLine {
        Rules.required(productId, "Product");
        productName = Rules.text(productName, "Product name");
        Rules.required(unitPrice, "Price");
        Rules.required(quantity, "Quantity");
    }
    public Money total() { return unitPrice.multiply(quantity); }
}
