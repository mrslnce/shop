package ir.ac.store.workflows.api;

import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import java.util.UUID;

public record ProductQuery(String text, UUID categoryId, Money minPrice, Money maxPrice,
                           String brand, Score minimumRating, boolean inStockOnly, Sort sort) {
    public enum Sort { CHEAPEST, MOST_EXPENSIVE, NEWEST, MOST_POPULAR, TOP_RATED }
    public ProductQuery {
        text = text == null ? "" : text.strip();
        brand = brand == null ? "" : brand.strip();
        Rules.check(text.codePointCount(0, text.length()) <= 100, "Search text must not exceed 100 characters.");
        Rules.check(minPrice == null || maxPrice == null || minPrice.compareTo(maxPrice) <= 0,
                "Minimum price must not exceed maximum price.");
        Rules.required(sort, "Sort order");
    }
    public static ProductQuery all() {
        return new ProductQuery("", null, null, null, "", null, false, Sort.NEWEST);
    }
}
