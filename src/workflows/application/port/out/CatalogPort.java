package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.catalog.api.ProductData;
import modules.catalog.api.ProductSnapshot;
import java.util.List;
import java.util.UUID;

public interface CatalogPort {
    ProductSnapshot detail(UUID id);
    List<ProductSnapshot> activeProducts();
    List<ProductSnapshot> inventory(Session session);
    ProductSnapshot create(Session session, ProductData data);
    void requireActiveCategory(UUID id);
}
