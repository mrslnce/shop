package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.catalog.api.ProductSnapshot;
import java.util.List;
import java.util.UUID;

public interface CatalogPort {
    ProductSnapshot detail(UUID id);
    List<ProductSnapshot> activeProducts();
    List<ProductSnapshot> inventory(Session session);
    ProductSnapshot create(Session session, ProductData data);
    void requireActiveCategory(UUID id);
}
