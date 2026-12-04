package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.catalog.api.ProductData;
import modules.catalog.api.ProductSnapshot;
import java.util.List;

/** Consumer-specific workflow boundary: CatalogAdminPort. */
public interface CatalogAdminPort extends CatalogReadPort {
    List<ProductSnapshot> inventory(Session session);
    ProductSnapshot create(Session session, ProductData data);
}
