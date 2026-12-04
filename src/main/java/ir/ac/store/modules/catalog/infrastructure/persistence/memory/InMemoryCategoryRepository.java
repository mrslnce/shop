package ir.ac.store.modules.catalog.infrastructure.persistence.memory;

import ir.ac.store.modules.catalog.domain.entity.Category;
import ir.ac.store.modules.catalog.domain.repository.CategoryRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCategoryRepository extends MemoryStore<UUID, Category> implements CategoryRepository {
    public InMemoryCategoryRepository() { super(v -> v); }
    @Override public Optional<Category> findById(UUID id) { return get(id); }
    @Override public List<Category> findAll() { return all(); }
    @Override public void save(Category value) { put(value.id(), value); }
}
