package ir.ac.store.modules.catalog.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.CatalogApi;
import ir.ac.store.modules.catalog.api.CategoryResult;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.catalog.api.ProductSnapshot;
import ir.ac.store.modules.catalog.application.port.out.AccessControlPort;
import ir.ac.store.modules.catalog.domain.entity.Category;
import ir.ac.store.modules.catalog.domain.entity.Product;
import ir.ac.store.modules.catalog.domain.repository.CategoryRepository;
import ir.ac.store.modules.catalog.domain.repository.ProductRepository;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class CatalogService implements CatalogApi {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final AccessControlPort access;
    private final Clock clock;
    public CatalogService(ProductRepository products, CategoryRepository categories, AccessControlPort access, Clock clock) {
        this.products = products; this.categories = categories; this.access = access; this.clock = clock;
    }
    @Override public CategoryResult addCategory(Session session, String name, boolean active) {
        access.authenticate(session, Role.ADMIN);
        Category category = new Category(UUID.randomUUID(), name, active);
        categories.save(category); return category(category);
    }
    @Override public List<CategoryResult> categories() {
        return categories.findAll().stream().filter(Category::active).map(this::category).toList();
    }
    @Override public void requireActiveCategory(UUID id) {
        if (categories.findById(id).filter(Category::active).isEmpty()) {
            throw new ShopException(ShopException.Code.NOT_FOUND, "Active category was not found.");
        }
    }
    @Override public ProductSnapshot create(Session session, ProductData data) {
        access.authenticate(session, Role.ADMIN); Rules.required(data, "Product details"); requireActiveCategory(data.categoryId());
        Product product = new Product(UUID.randomUUID(), data(data), clock.instant());
        products.save(product); return view(product);
    }
    @Override public ProductSnapshot edit(Session session, UUID id, ProductData data) {
        access.authenticate(session, Role.ADMIN); Product product = product(id);
        Rules.required(data, "Product details"); requireActiveCategory(data.categoryId());
        product.edit(data(data)); products.save(product); return view(product);
    }
    @Override public void deactivate(Session session, UUID id) {
        access.authenticate(session, Role.ADMIN); Product product = product(id); product.deactivate(); products.save(product);
    }
    @Override public ProductSnapshot detail(UUID id) { return view(product(id)); }
    @Override public List<ProductSnapshot> activeProducts() {
        return products.findAll().stream().filter(Product::active).map(this::view).toList();
    }
    @Override public List<ProductSnapshot> inventory(Session session) {
        access.authenticate(session, Role.ADMIN); return products.findAll().stream().map(this::view).toList();
    }
    private Product product(UUID id) {
        return products.findById(id).orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "Product was not found."));
    }
    private CategoryResult category(Category category) { return new CategoryResult(category.id(), category.name(), category.active()); }
    private ir.ac.store.modules.catalog.domain.valueobject.ProductData data(ProductData data) {
        return new ir.ac.store.modules.catalog.domain.valueobject.ProductData(data.name(), data.description(), data.price(), data.brand(), data.categoryId(), data.images());
    }
    private ProductSnapshot view(Product product) {
        var d = product.data();
        return new ProductSnapshot(product.id(), new ProductData(d.name(), d.description(), d.price(), d.brand(), d.categoryId(), d.images()),
                categories.findById(d.categoryId()).orElseThrow().name(), product.active(), product.createdAt());
    }
}
