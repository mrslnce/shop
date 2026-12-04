package ir.ac.store.modules.catalog.api;

import ir.ac.store.modules.accounts.api.Session;
import java.util.List;
import java.util.UUID;

public interface CatalogApi {
    CategoryResult addCategory(Session session, String name, boolean active);
    List<CategoryResult> categories();
    void requireActiveCategory(UUID id);
    ProductSnapshot create(Session session, ProductData data);
    ProductSnapshot edit(Session session, UUID id, ProductData data);
    void deactivate(Session session, UUID id);
    ProductSnapshot detail(UUID id);
    List<ProductSnapshot> activeProducts();
    List<ProductSnapshot> inventory(Session session);
}
