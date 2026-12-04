package ir.ac.store.modules.catalog.infrastructure.persistence.memory;

import ir.ac.store.modules.catalog.domain.entity.Product;
import ir.ac.store.modules.catalog.domain.repository.ProductRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryProductRepository extends MemoryStore<UUID, Product> implements ProductRepository {
    public InMemoryProductRepository() { super(Product::copy); }
    @Override public Optional<Product> findById(UUID id) { return get(id); }
    @Override public List<Product> findAll() { return all(); }
    @Override public void save(Product value) { put(value.id(), value); }
}
