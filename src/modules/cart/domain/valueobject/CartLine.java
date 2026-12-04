package modules.cart.domain.valueobject;

import shared.kernel.Quantity;
import shared.kernel.Rules;
import java.util.UUID;

/** The cart stores quantities only; current trusted prices come from the catalog. */
public record CartLine(UUID productId, Quantity quantity) {
    public CartLine { Rules.required(productId, "Product"); Rules.required(quantity, "Quantity"); }
}
