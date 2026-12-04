package ir.ac.store.modules.cart.domain.repository;

import ir.ac.store.modules.cart.domain.entity.Cart;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for Cart; no persistence technology crosses this boundary. */
public interface CartRepository {
    Optional<Cart> findById(UUID id);
    void save(Cart value);
}
