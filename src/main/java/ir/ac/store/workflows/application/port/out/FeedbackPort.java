package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.feedback.api.RatingSummary;
import ir.ac.store.modules.feedback.api.ReviewView;
import java.util.List;
import java.util.UUID;

public interface FeedbackPort {
    List<ReviewView> reviews(UUID id);
    RatingSummary ratings(UUID id);
}
