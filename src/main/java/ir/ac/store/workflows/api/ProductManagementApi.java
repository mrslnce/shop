package ir.ac.store.workflows.api;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.ProductData;
import java.util.List;
import java.util.UUID;

public interface ProductManagementApi {
    ProductView create(Session session, ProductData data, int stock);
    ProductView detail(UUID id);
    List<ProductView> inventory(Session session);
}
