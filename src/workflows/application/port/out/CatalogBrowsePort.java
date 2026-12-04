package workflows.application.port.out;

import modules.catalog.api.ProductSnapshot;
import java.util.List;
import java.util.UUID;

/** Consumer-specific workflow boundary: CatalogBrowsePort. */
public interface CatalogBrowsePort extends CatalogReadPort {
    List<ProductSnapshot> activeProducts();
    void requireActiveCategory(UUID id);
}
