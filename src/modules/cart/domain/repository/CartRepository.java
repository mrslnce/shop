package modules.cart.domain.repository;

import modules.cart.domain.entity.Cart;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for Cart; no persistence technology crosses this boundary. */
public interface CartRepository {
    Optional<Cart> findById(UUID id);
    void save(Cart value);
}
