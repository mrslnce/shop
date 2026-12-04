package ir.ac.store.modules.cart.api;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.shared.kernel.Quantity;
import java.util.UUID;

public interface CartApi {
    CartView add(Session session, UUID productId, Quantity quantity);
    CartView changeQuantity(Session session, UUID productId, Quantity quantity);
    void remove(Session session, UUID productId);
    void clear(Session session);
    CartSnapshot snapshot(Session session);
    CartView view(Session session);
}
