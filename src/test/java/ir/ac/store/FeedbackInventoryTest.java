package ir.ac.store;

import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.shared.kernel.ShopException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeedbackInventoryTest {
    private Fixture f;
    @BeforeEach void setup() { f = new Fixture(); }

    @Test @DisplayName("US-28 US-29 DS-19 DS-20 DS-21 DS-36: audited inventory changes")
    void auditedInventoryAndNonnegativeStock() {
        assertThrows(ShopException.class, () -> f.shop.products.inventory(f.alice));
        assertThrows(ShopException.class, () -> f.shop.inventory.adjust(f.alice, f.product.id(), 1));
        f.shop.inventory.adjust(f.admin, f.product.id(), 2);
        f.shop.inventory.adjust(f.admin, f.product.id(), -7);
        assertEquals(0, f.stock(f.product.id()));
        assertEquals(2, f.shop.inventory.history(f.admin).size());
        assertThrows(ShopException.class, () -> f.shop.inventory.adjust(f.admin, f.product.id(), -1));
        assertThrows(ShopException.class, () -> f.shop.inventory.adjust(f.admin, f.product.id(), 0));
        assertEquals(2, f.shop.inventory.history(f.admin).size());
        assertEquals(0, f.stock(f.product.id()));
    }

    @Test @DisplayName("US-30 US-31 DS-22: reviews and ratings require paid purchases")
    void purchaseRequirementAndIndependentActions() {
        assertThrows(ShopException.class, () -> f.shop.feedback.review(f.alice, f.product.id(), "Good"));
        var order = f.order(1);
        assertThrows(ShopException.class, () -> f.shop.feedback.rate(f.alice, f.product.id(), new Score(5)));
        f.shop.payments.pay(f.alice, order.id());
        f.shop.feedback.rate(f.alice, f.product.id(), new Score(4));
        assertTrue(f.shop.browsing.details(f.product.id()).reviews().isEmpty());
        f.shop.feedback.review(f.alice, f.product.id(), "Good");
        assertEquals(4.0, f.shop.browsing.details(f.product.id()).averageRating());
        assertThrows(ShopException.class, () -> f.shop.feedback.review(f.bob, f.product.id(), "Not purchased"));
    }

    @Test @DisplayName("US-30 US-31: text boundaries and replacement of a user's rating")
    void feedbackBoundariesAndRatingUpdate() {
        f.paidOrder();
        assertThrows(ShopException.class, () -> f.shop.feedback.review(f.alice, f.product.id(), " "));
        assertThrows(ShopException.class, () -> f.shop.feedback.review(f.alice, f.product.id(), "x".repeat(1001)));
        f.shop.feedback.review(f.alice, f.product.id(), "x".repeat(1000));
        f.shop.feedback.rate(f.alice, f.product.id(), new Score(1));
        f.shop.feedback.rate(f.alice, f.product.id(), new Score(5));
        assertEquals(1, f.shop.browsing.details(f.product.id()).ratingCount());
        assertEquals(5.0, f.shop.browsing.details(f.product.id()).averageRating());
    }

    @Test @DisplayName("US-32 DS-09: public reviews contain no sensitive author details")
    void publicReviewsProtectPrivacy() {
        f.paidOrder();
        f.shop.feedback.review(f.alice, f.product.id(), "Useful product");
        var review = f.shop.browsing.details(f.product.id()).reviews().getFirst();
        assertEquals("Alice", review.authorName());
        assertFalse(review.toString().contains("alice@example.com"));
        assertFalse(review.toString().contains("alice-pass"));
        assertFalse(review.toString().contains("09111111111"));
        assertThrows(UnsupportedOperationException.class, () -> f.shop.browsing.details(f.product.id()).reviews().clear());
    }
}
