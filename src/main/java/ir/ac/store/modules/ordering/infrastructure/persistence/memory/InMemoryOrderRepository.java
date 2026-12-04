package ir.ac.store.modules.ordering.infrastructure.persistence.memory;

import ir.ac.store.modules.ordering.domain.entity.Order;
import ir.ac.store.modules.ordering.domain.repository.OrderRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryOrderRepository extends MemoryStore<UUID, Order> implements OrderRepository {
    public InMemoryOrderRepository() { super(Order::copy); }
    @Override public Optional<Order> findById(UUID id) { return get(id); }
    @Override public List<Order> findAll() { return all(); }
    @Override public void save(Order value) { put(value.id(), value); }
}
