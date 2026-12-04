package modules.feedback.api;

import modules.accounts.api.Session;
import java.util.List;
import java.util.UUID;

public interface FeedbackApi {
    ReviewView review(Session session, UUID productId, String text);
    void rate(Session session, UUID productId, Score score);
    List<ReviewView> reviews(UUID productId);
    RatingSummary ratings(UUID productId);
}
