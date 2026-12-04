package ir.ac.store.modules.cart.domain.entity;

import ir.ac.store.modules.cart.domain.valueobject.CartLine;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AF: product ID -> positive quantity. RI: keys equal line IDs, no null lines. */
public final class Cart {
    private final UUID ownerId;
    private final Map<UUID, CartLine> lines = new LinkedHashMap<>();

    public Cart(UUID ownerId) { this.ownerId = Rules.required(ownerId, "Cart owner"); }
    public UUID ownerId() { return ownerId; }
    public List<CartLine> lines() { return List.copyOf(lines.values()); }
    public int quantityOf(UUID productId) {
        CartLine line = lines.get(productId);
        return line == null ? 0 : line.quantity().value();
    }

    public void setQuantity(UUID productId, Quantity quantity) {
        CartLine line = new CartLine(productId, quantity);
        lines.put(productId, line);
        checkRep();
    }

    public void remove(UUID productId) {
        if (!lines.containsKey(productId)) {
            throw new ShopException(ShopException.Code.NOT_FOUND, "Product is not in your cart.");
        }
        lines.remove(productId);
        checkRep();
    }

    public void clear() { lines.clear(); checkRep(); }

    public Cart copy() {
        Cart copy = new Cart(ownerId);
        lines.values().forEach(line -> copy.setQuantity(line.productId(), line.quantity()));
        return copy;
    }

    private void checkRep() {
        assert lines.entrySet().stream().allMatch(e -> e.getValue() != null
                && e.getKey().equals(e.getValue().productId()));
    }
}
