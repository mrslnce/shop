package workflows.application.usecase;

import modules.accounts.api.Session;
import modules.catalog.api.ProductData;
import modules.catalog.api.ProductSnapshot;
import shared.kernel.Rules;
import workflows.api.ProductManagementApi;
import workflows.api.ProductView;
import workflows.application.port.out.CatalogAdminPort;
import workflows.application.port.out.StockManagementPort;
import workflows.application.port.out.UnitOfWork;
import java.util.List;
import java.util.UUID;

public final class ProductManagementService implements ProductManagementApi {
    private final CatalogAdminPort catalog;
    private final StockManagementPort inventory;
    private final UnitOfWork unitOfWork;
    public ProductManagementService(CatalogAdminPort catalog, StockManagementPort inventory, UnitOfWork unitOfWork) {
        this.catalog = catalog; this.inventory = inventory; this.unitOfWork = unitOfWork;
    }
    @Override public ProductView create(Session session, ProductData data, int stock) {
        return unitOfWork.execute(() -> {
            Rules.check(stock >= 0, "Stock must not be negative.");
            var product = catalog.create(session, data);
            inventory.initialize(session, product.id(), stock);
            return view(product);
        });
    }
    @Override public ProductView detail(UUID id) { return view(catalog.detail(id)); }
    @Override public List<ProductView> inventory(Session session) { return catalog.inventory(session).stream().map(this::view).toList(); }
    private ProductView view(ProductSnapshot product) {
        return new ProductView(product.id(), product.data(), product.categoryName(), inventory.stock(product.id()).quantity(), product.active(), product.createdAt());
    }
}
