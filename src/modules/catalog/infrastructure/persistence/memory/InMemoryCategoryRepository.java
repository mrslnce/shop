package modules.catalog.infrastructure.persistence.memory;

import modules.catalog.domain.entity.Category;
import modules.catalog.domain.repository.CategoryRepository;
import shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCategoryRepository extends MemoryStore<UUID, Category> implements CategoryRepository {
    public InMemoryCategoryRepository() { super(v -> v); }
    @Override public Optional<Category> findById(UUID id) { return get(id); }
    @Override public List<Category> findAll() { return all(); }
    @Override public void save(Category value) { put(value.id(), value); }
}
