package workflows.api;

import modules.feedback.api.ReviewView;
import java.util.List;

public record ProductDetails(ProductView product, double averageRating, int ratingCount, List<ReviewView> reviews) {
    public ProductDetails { reviews = List.copyOf(reviews); }
}
