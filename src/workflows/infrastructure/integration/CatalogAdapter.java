package workflows.infrastructure.integration;

import modules.accounts.api.Session;
import modules.catalog.api.CatalogApi;
import modules.catalog.api.ProductData;
import modules.catalog.api.ProductSnapshot;
import workflows.application.port.out.CatalogPort;
import java.util.List;
import java.util.UUID;

public final class CatalogAdapter implements CatalogPort {
    private final CatalogApi provider;
    public CatalogAdapter(CatalogApi provider) { this.provider = provider; }
    @Override public ProductSnapshot detail(UUID id) { return provider.detail(id); }
    @Override public List<ProductSnapshot> activeProducts() { return provider.activeProducts(); }
    @Override public List<ProductSnapshot> inventory(Session session) { return provider.inventory(session); }
    @Override public ProductSnapshot create(Session session, ProductData data) { return provider.create(session, data); }
    @Override public void requireActiveCategory(UUID id) { provider.requireActiveCategory(id); }
}
