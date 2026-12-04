package workflows.application.port.out;

import modules.feedback.api.RatingSummary;
import modules.feedback.api.ReviewView;
import java.util.List;
import java.util.UUID;

public interface FeedbackPort {
    List<ReviewView> reviews(UUID id);
    RatingSummary ratings(UUID id);
}
