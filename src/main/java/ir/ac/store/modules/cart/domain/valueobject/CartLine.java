package ir.ac.store.modules.cart.domain.valueobject;

import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

/** The cart stores quantities only; current trusted prices come from the catalog. */
public record CartLine(UUID productId, Quantity quantity) {
    public CartLine { Rules.required(productId, "Product"); Rules.required(quantity, "Quantity"); }
}
