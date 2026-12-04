package ir.ac.store.modules.feedback.infrastructure.integration;

import ir.ac.store.modules.catalog.api.CatalogApi;
import ir.ac.store.modules.catalog.api.ProductSnapshot;
import ir.ac.store.modules.feedback.application.port.out.ProductLookupPort;
import java.util.UUID;

public final class CatalogProductAdapter implements ProductLookupPort {
    private final CatalogApi catalog;
    public CatalogProductAdapter(CatalogApi catalog) { this.catalog = catalog; }
    @Override public ProductSnapshot detail(UUID id) { return catalog.detail(id); }
}
