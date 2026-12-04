package ir.ac.store.workflows.application.usecase;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.catalog.api.ProductSnapshot;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.workflows.api.ProductManagementApi;
import ir.ac.store.workflows.api.ProductView;
import ir.ac.store.workflows.application.port.out.CatalogPort;
import ir.ac.store.workflows.application.port.out.InventoryPort;
import ir.ac.store.workflows.application.port.out.UnitOfWork;
import java.util.List;
import java.util.UUID;

public final class ProductManagementService implements ProductManagementApi {
    private final CatalogPort catalog;
    private final InventoryPort inventory;
    private final UnitOfWork unitOfWork;
    public ProductManagementService(CatalogPort catalog, InventoryPort inventory, UnitOfWork unitOfWork) {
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
