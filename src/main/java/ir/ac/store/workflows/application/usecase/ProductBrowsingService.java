package ir.ac.store.workflows.application.usecase;

import ir.ac.store.modules.catalog.api.ProductSnapshot;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.workflows.api.ProductBrowsingApi;
import ir.ac.store.workflows.api.ProductDetails;
import ir.ac.store.workflows.api.ProductQuery;
import ir.ac.store.workflows.api.ProductView;
import ir.ac.store.workflows.application.port.out.CatalogPort;
import ir.ac.store.workflows.application.port.out.FeedbackPort;
import ir.ac.store.workflows.application.port.out.InventoryPort;
import ir.ac.store.workflows.application.port.out.OrderingPort;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ProductBrowsingService implements ProductBrowsingApi {
    private final CatalogPort catalog;
    private final InventoryPort inventory;
    private final OrderingPort orders;
    private final FeedbackPort feedback;
    public ProductBrowsingService(CatalogPort catalog, InventoryPort inventory, OrderingPort orders, FeedbackPort feedback) {
        this.catalog = catalog; this.inventory = inventory; this.orders = orders; this.feedback = feedback;
    }
    @Override public List<ProductView> search(ProductQuery query) {
        Rules.required(query, "Search");
        if (query.categoryId() != null) { catalog.requireActiveCategory(query.categoryId()); }
        String needle = normalized(query.text()); String brand = normalized(query.brand());
        // Compose before filtering/sorting so rating, sales and stock filters apply to the whole result.
        List<Candidate> candidates = catalog.activeProducts().stream().map(p -> new Candidate(
                view(p), feedback.ratings(p.id()).average(), orders.unitsSold(p.id()))).toList();
        Comparator<Candidate> order = switch (query.sort()) {
            case CHEAPEST -> Comparator.comparing(c -> c.product().data().price());
            case MOST_EXPENSIVE -> Comparator.comparing((Candidate c) -> c.product().data().price()).reversed();
            case NEWEST -> Comparator.comparing((Candidate c) -> c.product().createdAt()).reversed();
            case MOST_POPULAR -> Comparator.comparingLong(Candidate::unitsSold).reversed();
            case TOP_RATED -> Comparator.comparingDouble(Candidate::rating).reversed();
        };
        return candidates.stream()
                .filter(c -> query.categoryId() == null || c.product().data().categoryId().equals(query.categoryId()))
                .filter(c -> normalized(c.product().data().name() + " " + c.product().data().description()).contains(needle))
                .filter(c -> brand.isEmpty() || normalized(c.product().data().brand()).equals(brand))
                .filter(c -> query.minPrice() == null || c.product().data().price().compareTo(query.minPrice()) >= 0)
                .filter(c -> query.maxPrice() == null || c.product().data().price().compareTo(query.maxPrice()) <= 0)
                .filter(c -> !query.inStockOnly() || c.product().stock() > 0)
                .filter(c -> query.minimumRating() == null || c.rating() >= query.minimumRating().value())
                .sorted(order.thenComparing(c -> c.product().id())).map(Candidate::product).toList();
    }
    @Override public ProductDetails details(UUID id) {
        ProductView product = view(catalog.detail(id)); var rating = feedback.ratings(id);
        return new ProductDetails(product, rating.average(), rating.count(), feedback.reviews(id));
    }
    private ProductView view(ProductSnapshot product) {
        return new ProductView(product.id(), product.data(), product.categoryName(), inventory.stock(product.id()).quantity(), product.active(), product.createdAt());
    }
    private String normalized(String text) { return text.toLowerCase(Locale.ROOT).replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' '); }
    private record Candidate(ProductView product, double rating, long unitsSold) { }
}
