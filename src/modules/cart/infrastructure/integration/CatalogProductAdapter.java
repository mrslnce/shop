package modules.cart.infrastructure.integration;

import modules.cart.application.port.out.ProductLookupPort;
import modules.catalog.api.CatalogApi;
import modules.catalog.api.ProductSnapshot;
import java.util.UUID;

public final class CatalogProductAdapter implements ProductLookupPort {
    private final CatalogApi catalog;
    public CatalogProductAdapter(CatalogApi catalog) { this.catalog = catalog; }
    @Override public ProductSnapshot detail(UUID id) { return catalog.detail(id); }
}
