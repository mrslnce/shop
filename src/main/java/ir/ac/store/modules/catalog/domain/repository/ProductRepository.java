package ir.ac.store.modules.catalog.domain.repository;

import ir.ac.store.modules.catalog.domain.entity.Product;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for Product; no persistence technology crosses this boundary. */
public interface ProductRepository {
    Optional<Product> findById(UUID id);
    List<Product> findAll();
    void save(Product value);
}
