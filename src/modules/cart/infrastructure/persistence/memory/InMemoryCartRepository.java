package modules.cart.infrastructure.persistence.memory;

import modules.cart.domain.entity.Cart;
import modules.cart.domain.repository.CartRepository;
import shared.infrastructure.memory.MemoryStore;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCartRepository extends MemoryStore<UUID, Cart> implements CartRepository {
    public InMemoryCartRepository() { super(Cart::copy); }
    @Override public Optional<Cart> findById(UUID id) { return get(id); }
    @Override public void save(Cart value) { put(value.ownerId(), value); }
}
