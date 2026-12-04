package ir.ac.store.modules.inventory.domain.entity;

import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.util.UUID;

/** Aggregate for a product's nonnegative stock balance. */
public final class StockItem {
    private final UUID productId;
    private int quantity;
    public StockItem(UUID productId, int quantity) {
        this.productId = Rules.required(productId, "Product");
        Rules.check(quantity >= 0, "Stock must not be negative.");
        this.quantity = quantity;
    }
    public UUID productId() { return productId; }
    public int quantity() { return quantity; }
    public void requireAvailable(Quantity requested) {
        if (requested.value() > quantity) {
            throw new ShopException(ShopException.Code.OUT_OF_STOCK, "Insufficient stock.");
        }
    }
    public void adjust(int delta) {
        long next = (long) quantity + delta;
        if (next < 0) { throw new ShopException(ShopException.Code.OUT_OF_STOCK, "Insufficient stock."); }
        Rules.check(next <= Integer.MAX_VALUE, "Stock exceeds the supported limit.");
        quantity = (int) next;
    }
    public StockItem copy() { return new StockItem(productId, quantity); }
}
