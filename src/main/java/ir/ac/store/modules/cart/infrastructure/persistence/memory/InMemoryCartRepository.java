package ir.ac.store.modules.cart.infrastructure.persistence.memory;

import ir.ac.store.modules.cart.domain.entity.Cart;
import ir.ac.store.modules.cart.domain.repository.CartRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCartRepository extends MemoryStore<UUID, Cart> implements CartRepository {
    public InMemoryCartRepository() { super(Cart::copy); }
    @Override public Optional<Cart> findById(UUID id) { return get(id); }
    @Override public void save(Cart value) { put(value.ownerId(), value); }
}
