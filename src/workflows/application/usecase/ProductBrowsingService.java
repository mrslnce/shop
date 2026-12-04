package workflows.application.usecase;

import modules.catalog.api.ProductSnapshot;
import shared.kernel.Rules;
import workflows.api.ProductBrowsingApi;
import workflows.api.ProductDetails;
import workflows.api.ProductQuery;
import workflows.api.ProductView;
import workflows.application.port.out.CatalogBrowsePort;
import workflows.application.port.out.FeedbackPort;
import workflows.application.port.out.StockReadPort;
import workflows.application.port.out.SalesReadPort;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ProductBrowsingService implements ProductBrowsingApi {
    private final CatalogBrowsePort catalog;
    private final StockReadPort inventory;
    private final SalesReadPort orders;
    private final FeedbackPort feedback;
    public ProductBrowsingService(CatalogBrowsePort catalog, StockReadPort inventory, SalesReadPort orders, FeedbackPort feedback) {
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
