package ir.ac.store.modules.feedback.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.feedback.api.FeedbackApi;
import ir.ac.store.modules.feedback.api.RatingSummary;
import ir.ac.store.modules.feedback.api.ReviewView;
import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.modules.feedback.application.port.out.AccessControlPort;
import ir.ac.store.modules.feedback.application.port.out.AuthorLookupPort;
import ir.ac.store.modules.feedback.application.port.out.ProductLookupPort;
import ir.ac.store.modules.feedback.application.port.out.PurchaseHistoryPort;
import ir.ac.store.modules.feedback.domain.entity.Rating;
import ir.ac.store.modules.feedback.domain.entity.Review;
import ir.ac.store.modules.feedback.domain.policy.ReviewPolicy;
import ir.ac.store.modules.feedback.domain.repository.RatingRepository;
import ir.ac.store.modules.feedback.domain.repository.ReviewRepository;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class FeedbackService implements FeedbackApi {
    private final ReviewRepository reviews;
    private final RatingRepository ratings;
    private final AccessControlPort access;
    private final ProductLookupPort products;
    private final PurchaseHistoryPort purchases;
    private final AuthorLookupPort authors;
    private final Clock clock;
    private final ReviewPolicy policy;
    public FeedbackService(ReviewRepository reviews, RatingRepository ratings, AccessControlPort access,
            ProductLookupPort products, PurchaseHistoryPort purchases, AuthorLookupPort authors, Clock clock, int maximumLength) {
        this.reviews = reviews; this.ratings = ratings; this.access = access; this.products = products;
        this.purchases = purchases; this.authors = authors; this.clock = clock; this.policy = new ReviewPolicy(maximumLength);
    }
    @Override public ReviewView review(Session session, UUID productId, String text) {
        UUID customer = buyer(session, productId);
        Review review = new Review(UUID.randomUUID(), productId, customer, policy.validate(text), clock.instant());
        reviews.save(review); return view(review);
    }
    @Override public void rate(Session session, UUID productId, Score score) {
        UUID customer = buyer(session, productId); Rules.required(score, "Rating");
        ratings.save(new Rating(productId, customer, new ir.ac.store.modules.feedback.domain.valueobject.Score(score.value())));
    }
    @Override public List<ReviewView> reviews(UUID productId) {
        products.detail(productId);
        return reviews.findAll().stream().filter(r -> r.productId().equals(productId)).map(this::view).toList();
    }
    @Override public RatingSummary ratings(UUID productId) {
        products.detail(productId); var values = ratings.findByProductId(productId);
        return new RatingSummary(values.stream().mapToInt(r -> r.score().value()).average().orElse(0), values.size());
    }
    private UUID buyer(Session session, UUID productId) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id(); products.detail(productId);
        if (!purchases.purchased(customer, productId)) { throw new ShopException(ShopException.Code.FORBIDDEN, "Reviews and ratings require a paid purchase of the product."); }
        return customer;
    }
    private ReviewView view(Review review) { return new ReviewView(review.id(), authors.authorName(review.customerId()), review.text(), review.createdAt()); }
}
