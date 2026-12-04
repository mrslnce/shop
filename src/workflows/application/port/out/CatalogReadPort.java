package workflows.application.port.out;

import modules.catalog.api.ProductSnapshot;
import java.util.UUID;

/** Consumer-specific workflow boundary: CatalogReadPort. */
public interface CatalogReadPort {
    ProductSnapshot detail(UUID id);
}
