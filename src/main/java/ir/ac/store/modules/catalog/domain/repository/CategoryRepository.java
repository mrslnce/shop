package ir.ac.store.modules.catalog.domain.repository;

import ir.ac.store.modules.catalog.domain.entity.Category;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for Category; no persistence technology crosses this boundary. */
public interface CategoryRepository {
    Optional<Category> findById(UUID id);
    List<Category> findAll();
    void save(Category value);
}
