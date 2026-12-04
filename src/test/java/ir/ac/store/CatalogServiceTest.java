package ir.ac.store;

import ir.ac.store.modules.catalog.api.CategoryResult;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.ShopException;
import ir.ac.store.workflows.api.ProductQuery;
import ir.ac.store.workflows.api.ProductView;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CatalogServiceTest {
    private Fixture f;
    @BeforeEach void setup() { f = new Fixture(); }

    @Test @DisplayName("US-08 US-09 DS-09: active catalog and full details")
    void listingAndDetails() {
        assertEquals(2, f.shop.browsing.search(ProductQuery.all()).size());
        var details = f.shop.browsing.details(f.product.id());
        assertEquals("Laptop", details.product().data().name());
        assertEquals("Computers", details.product().categoryName());
        assertEquals(List.of("image.png"), details.product().data().images());
        f.shop.catalog.deactivate(f.admin, f.product.id());
        assertEquals(1, f.shop.browsing.search(ProductQuery.all()).size());
        assertFalse(f.shop.browsing.details(f.product.id()).product().active());
        assertThrows(ShopException.class, () -> f.shop.products.detail(UUID.randomUUID()));
    }

    @Test @DisplayName("US-10 US-11 DS-10 DS-28: search, filters and empty results")
    void combinedFilters() {
        var query = new ProductQuery("lap", f.category.id(), Money.of("100"), Money.of("101"),
                "brand", null, true, ProductQuery.Sort.CHEAPEST);
        assertEquals(List.of(f.product.id()), f.shop.browsing.search(query).stream().map(ProductView::id).toList());
        var empty = new ProductQuery("absent", null, null, null, "", null, false, ProductQuery.Sort.NEWEST);
        assertTrue(f.shop.browsing.search(empty).isEmpty());
        assertDoesNotThrow(() -> new ProductQuery("x".repeat(100), null, null, null, "", null, false, ProductQuery.Sort.NEWEST));
        assertThrows(ShopException.class, () -> new ProductQuery("x".repeat(101), null, null, null, "", null, false, ProductQuery.Sort.NEWEST));
        assertThrows(ShopException.class, () -> new ProductQuery("", null, Money.of("2"), Money.of("1"), "", null, false, ProductQuery.Sort.NEWEST));
        assertThrows(ShopException.class, () -> f.shop.browsing.search(new ProductQuery("", UUID.randomUUID(), null, null, "", null, false, ProductQuery.Sort.NEWEST)));
    }

    @Test @DisplayName("US-12 DS-10: all five sorting options")
    void sortingChoices() {
        assertEquals(f.second.id(), sorted(ProductQuery.Sort.CHEAPEST).getFirst().id());
        assertEquals(f.product.id(), sorted(ProductQuery.Sort.MOST_EXPENSIVE).getFirst().id());
        assertEquals(f.second.id(), sorted(ProductQuery.Sort.NEWEST).getFirst().id());
        f.paidOrder();
        f.shop.feedback.rate(f.alice, f.product.id(), new Score(4));
        assertEquals(f.product.id(), sorted(ProductQuery.Sort.MOST_POPULAR).getFirst().id());
        assertEquals(f.product.id(), sorted(ProductQuery.Sort.TOP_RATED).getFirst().id());
        assertThrows(ShopException.class, () -> new ProductQuery("", null, null, null, "", null, false, null));
    }

    @Test @DisplayName("US-11: minimum rating and available-stock filters")
    void ratingAndStockFilters() {
        f.paidOrder();
        f.shop.feedback.rate(f.alice, f.product.id(), new Score(4));
        var query = new ProductQuery("", null, null, null, "", new Score(4), false, ProductQuery.Sort.TOP_RATED);
        assertEquals(1, f.shop.browsing.search(query).size());
        f.shop.inventory.adjust(f.admin, f.second.id(), -8);
        var stock = new ProductQuery("", null, null, null, "", null, true, ProductQuery.Sort.NEWEST);
        assertEquals(1, f.shop.browsing.search(stock).size());
    }

    @Test @DisplayName("US-13 US-14 DS-11 DS-29: active and empty categories")
    void categoriesAndEmptyCategory() {
        CategoryResult empty = f.shop.catalog.addCategory(f.admin, "Empty", true);
        f.shop.catalog.addCategory(f.admin, "Hidden", false);
        assertEquals(2, f.shop.catalog.categories().size());
        assertTrue(f.shop.browsing.search(new ProductQuery("", empty.id(), null, null, "", null, false, ProductQuery.Sort.NEWEST)).isEmpty());
        assertEquals(2, f.shop.browsing.search(new ProductQuery("", f.category.id(), null, null, "", null, false, ProductQuery.Sort.NEWEST)).size());
    }

    @Test @DisplayName("US-33 US-34 US-35 DS-23 DS-24 DS-25: product administration")
    void adminProductOperations() {
        assertThrows(ShopException.class, () -> f.shop.products.create(f.alice, f.data("New", "1"), 1));
        assertThrows(ShopException.class, () -> f.shop.products.create(f.admin, f.data("New", "1"), -1));
        assertThrows(ShopException.class, () -> f.shop.catalog.edit(f.bob, f.product.id(), f.data("Hack", "1")));
        assertThrows(ShopException.class, () -> f.shop.catalog.deactivate(f.alice, f.product.id()));
        assertThrows(ShopException.class, () -> f.shop.products.create(f.admin,
                new ProductData("No category", "", Money.ZERO, "", UUID.randomUUID(), List.of()), 0));
        var created = f.shop.products.create(f.admin, f.data("New", "0"), 0);
        assertTrue(created.active());
        f.shop.catalog.edit(f.admin, created.id(), f.data("Renamed", "1"));
        assertEquals("Renamed", f.shop.products.detail(created.id()).data().name());
        f.shop.catalog.deactivate(f.admin, created.id());
        assertThrows(ShopException.class, () -> f.shop.carts.add(f.alice, created.id(), new Quantity(1)));
    }

    private List<ProductView> sorted(ProductQuery.Sort sort) {
        return f.shop.browsing.search(new ProductQuery("", null, null, null, "", null, false, sort));
    }
}
