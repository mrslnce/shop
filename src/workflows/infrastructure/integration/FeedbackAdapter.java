package workflows.infrastructure.integration;

import modules.feedback.api.FeedbackApi;
import modules.feedback.api.RatingSummary;
import modules.feedback.api.ReviewView;
import workflows.application.port.out.FeedbackPort;
import java.util.List;
import java.util.UUID;

public final class FeedbackAdapter implements FeedbackPort {
    private final FeedbackApi provider;
    public FeedbackAdapter(FeedbackApi provider) { this.provider = provider; }
    @Override public List<ReviewView> reviews(UUID id) { return provider.reviews(id); }
    @Override public RatingSummary ratings(UUID id) { return provider.ratings(id); }
}
